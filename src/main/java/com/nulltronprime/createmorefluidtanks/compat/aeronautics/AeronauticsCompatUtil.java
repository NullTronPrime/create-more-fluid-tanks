package com.nulltronprime.createmorefluidtanks.compat.aeronautics;

import com.nulltronprime.createmorefluidtanks.blockEntity.ModBoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class AeronauticsCompatUtil {

    private static final String STEAM_VENT_BLOCK_ENTITY =
            "dev.eriksonn.aeronautics.content.blocks.hot_air.steam_vent.SteamVentBlockEntity";

    private AeronauticsCompatUtil() {}

    public static boolean isSteamVent(BlockEntity be) {
        return be != null && be.getClass().getName().equals(STEAM_VENT_BLOCK_ENTITY);
    }

    public static double liftMultiplier(BlockEntity vent) {
        Level level = vent.getLevel();
        if (level == null)
            return 1.0;

        BlockEntity below = level.getBlockEntity(vent.getBlockPos().below());
        if (!(below instanceof FluidTankBlockEntity tank))
            return 1.0;

        FluidTankBlockEntity controller = tank.getControllerBE();
        if (controller == null || !(controller.boiler instanceof ModBoilerData boiler))
            return 1.0;

        if (boiler.isPassive(controller.getTotalTankSize()))
            return 1.0;

        return boiler.getHeatMultiplier();
    }
}
