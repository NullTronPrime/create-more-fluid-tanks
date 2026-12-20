package com.nulltronprime.createmorefluidtanks.tick;

import com.nulltronprime.createmorefluidtanks.blockEntity.AmethystFluidTankBlockEntity;
import com.nulltronprime.createmorefluidtanks.blockEntity.BrassFluidTankBlockEntity;
import com.nulltronprime.createmorefluidtanks.blockEntity.RoseGoldFluidTankBlockEntity;
import com.nulltronprime.createmorefluidtanks.blockEntity.SilverFluidTankBlockEntity;
import com.nulltronprime.createmorefluidtanks.blockEntity.SturdyFluidTankBlockEntity;
import com.nulltronprime.createmorefluidtanks.mixin.LevelChunkTickerAccessor;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public final class TankTicking {

    private static final SmartBlockEntityTicker<FluidTankBlockEntity> TICKER = new SmartBlockEntityTicker<>();
    private static final String CLIENT_LEVEL_CLASS = "net.minecraft.client.multiplayer.ClientLevel";
    private static final String MINECRAFT_CLASS = "net.minecraft.client.Minecraft";

    private TankTicking() {}

    public static boolean isOurTank(BlockEntity be) {
        return be instanceof BrassFluidTankBlockEntity || be instanceof SturdyFluidTankBlockEntity
                || be instanceof RoseGoldFluidTankBlockEntity || be instanceof SilverFluidTankBlockEntity
                || be instanceof AmethystFluidTankBlockEntity;
    }

    public static void tickPart(Level level, FluidTankBlockEntity part) {
        TICKER.tick(level, part.getBlockPos(), part.getBlockState(), part);
    }

    public static void refreshTicker(BlockEntity be) {
        if (!isOurTank(be))
            return;
        Level level = be.getLevel();
        if (!(level instanceof ServerLevel) && !CLIENT_LEVEL_CLASS.equals(level.getClass().getName()))
            return;
        BlockPos pos = be.getBlockPos();
        if (!level.isLoaded(pos))
            return;
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getBlockEntities().get(pos) != be)
            return;
        ((LevelChunkTickerAccessor) (Object) chunk).cmft$updateBlockEntityTicker(be);
    }

    public static void invalidateControllerPartList(FluidTankBlockEntity part) {
        Level level = part.getLevel();
        if (!(level instanceof ServerLevel))
            return;
        BlockPos controller = part.getController();
        BlockPos selfPos = part.getBlockPos();
        if (controller == null || controller.equals(selfPos))
            return;
        if (!level.isLoaded(controller))
            return;
        BlockEntity controllerBe = level.getChunkAt(controller).getBlockEntities().get(controller);
        if (controllerBe instanceof FluidTankBlockEntity controllerTank && isOurTank(controllerTank)
                && controllerTank != part && controllerTank.isController())
            ((TankPartState) (Object) controllerTank).invalidatePartList();
    }

    public static void markPartActive(FluidTankBlockEntity part) {
        Level level = part.getLevel();
        if (!(level instanceof ServerLevel))
            return;
        BlockPos controller = part.getController();
        BlockPos selfPos = part.getBlockPos();
        if (controller == null || controller.equals(selfPos))
            return;
        if (!level.isLoaded(controller))
            return;
        BlockEntity controllerBe = level.getChunkAt(controller).getBlockEntities().get(controller);
        if (controllerBe instanceof FluidTankBlockEntity controllerTank && isOurTank(controllerTank)
                && controllerTank != part && controllerTank.isController())
            ((TankPartState) (Object) controllerTank).addActivePart(part);
    }

    public static void markTankSectionDirty(FluidTankBlockEntity be) {
        Level level = be.getLevel();
        if (level == null || !CLIENT_LEVEL_CLASS.equals(level.getClass().getName()))
            return;
        BlockPos pos = be.getBlockPos();
        try {
            Class<?> mcClass = Class.forName(MINECRAFT_CLASS);
            Object mc = mcClass.getMethod("getInstance").invoke(null);
            Object levelRenderer = mcClass.getField("levelRenderer").get(mc);
            levelRenderer.getClass()
                .getMethod("setSectionDirty", int.class, int.class, int.class)
                .invoke(levelRenderer, pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
        } catch (Exception ignored) {}
    }
}
