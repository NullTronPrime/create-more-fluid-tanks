package com.nulltronprime.createmorefluidtanks.mixin;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import com.nulltronprime.createmorefluidtanks.tick.TankPartState;
import com.nulltronprime.createmorefluidtanks.tick.TankTicking;
import com.nulltronprime.createmorefluidtanks.blockEntity.TankFlowTracker;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.advancement.AdvancementBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FluidTankBlockEntity.class)
@Implements(@Interface(iface = TankPartState.class, prefix = "cmftPart$"))
public abstract class TankTickMixin {

    @Shadow(remap = false)
    protected BlockPos controller;

    @Shadow(remap = false)
    protected int syncCooldown;

    @Shadow(remap = false)
    protected boolean queuedSync;

    @Shadow(remap = false)
    protected boolean updateCapability;

    @Shadow(remap = false)
    protected boolean updateConnectivity;

    @Shadow(remap = false)
    private LerpedFloat fluidLevel;

    @Unique
    private Set<FluidTankBlockEntity> cmft$activeParts = new LinkedHashSet<>();

    @Unique
    private boolean cmft$partsDirty = true;

    @Unique
    private boolean cmft$alwaysTick;

    @Unique
    private boolean cmft$behavioursChecked;

    @Unique
    private BlockPos cmft$controllerBeforeRead;

    @Unique
    public boolean cmftPart$needsPartTick() {
        if (!((SmartBlockEntityAccessor) (Object) this).cmft$isInitialized())
            return true;
        if (updateCapability || updateConnectivity)
            return true;
        if (syncCooldown > 0 || queuedSync)
            return true;
        if (fluidLevel != null && !fluidLevel.settled())
            return true;
        return cmft$alwaysTick;
    }

    @Unique
    public void cmftPart$afterPartTick() {
        if (cmft$behavioursChecked)
            return;
        cmft$behavioursChecked = true;
        for (BlockEntityBehaviour behaviour : ((SmartBlockEntity) (Object) this).getAllBehaviours()) {
            if (!(behaviour instanceof AdvancementBehaviour)) {
                cmft$alwaysTick = true;
                break;
            }
        }
    }

    @Unique
    public void cmftPart$invalidatePartList() {
        cmft$partsDirty = true;
        cmft$activeParts.clear();
    }

    @Unique
    public void cmftPart$addActivePart(FluidTankBlockEntity part) {
        if (!cmft$partsDirty)
            cmft$activeParts.add(part);
    }

    @Unique
    private void cmft$rebuildParts(FluidTankBlockEntity self) {
        cmft$activeParts.clear();
        cmft$partsDirty = false;
        Level level = self.getLevel();
        BlockPos origin = self.getBlockPos();
        int width = self.getWidth();
        int height = self.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (int z = 0; z < width; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (pos.equals(origin) || !level.isLoaded(pos))
                        continue;
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof FluidTankBlockEntity tank && tank != self
                            && TankTicking.isOurTank(tank) && !tank.isController()
                            && tank.getController().equals(origin)) {
                        TankPartState state = (TankPartState) (Object) tank;
                        if (state.needsPartTick())
                            cmft$activeParts.add(tank);
                    }
                }
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void cmft$tickTankParts(CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (!TankTicking.isOurTank(self))
            return;
        Level level = self.getLevel();
        if (level == null || level.isClientSide || !self.isController())
            return;
        TankFlowTracker.serverTick(self);
        if (cmft$partsDirty)
            cmft$rebuildParts(self);
        if (cmft$activeParts.isEmpty())
            return;
        Set<FluidTankBlockEntity> previous = cmft$activeParts;
        cmft$activeParts = new LinkedHashSet<>();
        BlockPos controllerPos = self.getBlockPos();
        for (FluidTankBlockEntity part : previous) {
            if (part == null || part == self || part.isRemoved() || part.getLevel() != level
                    || part.isController() || !part.getController().equals(controllerPos))
                continue;
            TankPartState state = (TankPartState) (Object) part;
            if (!state.needsPartTick())
                continue;
            if (!level.shouldTickBlocksAt(part.getBlockPos())) {
                cmft$activeParts.add(part);
                continue;
            }
            TankTicking.tickPart(level, part);
            state.afterPartTick();
            if (state.needsPartTick())
                cmft$activeParts.add(part);
        }
    }

    @Inject(method = "notifyMultiUpdated", at = @At("TAIL"), remap = false)
    private void cmft$invalidateOnMultiUpdate(CallbackInfo ci) {
        if (TankTicking.isOurTank((BlockEntity) (Object) this)) {
            cmft$partsDirty = true;
            cmft$activeParts.clear();
        }
    }

    @Inject(method = "setController", at = @At("RETURN"), remap = false)
    private void cmft$afterSetController(BlockPos newController, CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (!TankTicking.isOurTank(self))
            return;
        cmft$partsDirty = true;
        cmft$activeParts.clear();
        if (self.getLevel() instanceof ServerLevel)
            TankTicking.refreshTicker(self);
    }

    @Inject(method = "removeController", at = @At("RETURN"), remap = false)
    private void cmft$afterRemoveController(boolean keepFluids, CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (!TankTicking.isOurTank(self))
            return;
        cmft$partsDirty = true;
        cmft$activeParts.clear();
        if (self.getLevel() instanceof ServerLevel)
            TankTicking.refreshTicker(self);
    }

    @Inject(method = "sendData", at = @At("RETURN"), remap = false)
    private void cmft$afterSendData(CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (!TankTicking.isOurTank(self) || self.isController())
            return;
        if (!(self.getLevel() instanceof ServerLevel))
            return;
        if (syncCooldown > 0 || queuedSync)
            TankTicking.markPartActive(self);
    }

    @Inject(method = "read", at = @At("HEAD"), remap = false)
    private void cmft$storeReadController(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket,
                                         CallbackInfo ci) {
        cmft$controllerBeforeRead = controller;
    }

    @Inject(method = "read", at = @At("TAIL"), remap = false)
    private void cmft$afterRead(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket,
                               CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (!TankTicking.isOurTank(self))
            return;
        Level level = self.getLevel();
        if (level == null)
            return;
        if (!(level instanceof ServerLevel)) {
            if (!Objects.equals(cmft$controllerBeforeRead, controller)) {
                TankTicking.refreshTicker(self);
                if (self.isController())
                    TankTicking.markTankSectionDirty(self);
            }
            return;
        }
        if (!self.isController())
            TankTicking.invalidateControllerPartList(self);
    }

    @Inject(method = "read", at = @At("TAIL"), remap = false)
    private void cmft$readFlowStats(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket,
                                   CallbackInfo ci) {
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (TankTicking.isOurTank(self))
            TankFlowTracker.readSynced(self, tag);
    }

    @Inject(method = "write", at = @At("TAIL"), remap = false)
    private void cmft$writeFlowStats(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket,
                                    CallbackInfo ci) {
        if (!clientPacket)
            return;
        FluidTankBlockEntity self = (FluidTankBlockEntity) (Object) this;
        if (TankTicking.isOurTank(self))
            TankFlowTracker.writeSynced(self, tag);
    }
}
