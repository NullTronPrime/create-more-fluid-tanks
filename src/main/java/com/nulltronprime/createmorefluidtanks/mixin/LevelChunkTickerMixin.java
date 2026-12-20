package com.nulltronprime.createmorefluidtanks.mixin;

import java.util.function.Consumer;

import com.nulltronprime.createmorefluidtanks.tick.TankTicking;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LevelChunk.class, remap = false)
public abstract class LevelChunkTickerMixin {

    @Inject(method = "updateBlockEntityTicker", at = @At("HEAD"), cancellable = true, remap = false)
    private void cmft$skipPartTicker(BlockEntity be, CallbackInfo ci) {
        if (be instanceof FluidTankBlockEntity tank && TankTicking.isOurTank(tank) && !tank.isController()) {
            ((LevelChunkTickerAccessor) (Object) this).cmft$removeBlockEntityTicker(be.getBlockPos());
            ci.cancel();
        }
    }

    @Inject(method = "replaceWithPacketData", at = @At("TAIL"), remap = false)
    private void cmft$refreshTickersAfterChunkLoad(FriendlyByteBuf buffer, CompoundTag tag,
                                                   Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> consumer,
                                                   CallbackInfo ci) {
        for (BlockEntity be : ((LevelChunk) (Object) this).getBlockEntities().values()) {
            if (be instanceof FluidTankBlockEntity tank && TankTicking.isOurTank(tank) && !tank.isController())
                ((LevelChunkTickerAccessor) (Object) this).cmft$updateBlockEntityTicker(be);
        }
    }
}
