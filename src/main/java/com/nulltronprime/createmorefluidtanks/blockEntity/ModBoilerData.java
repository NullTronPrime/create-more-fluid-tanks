package com.nulltronprime.createmorefluidtanks.blockEntity;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ModBoilerData extends BoilerData {

    private final float heatMultiplier;
    private final float suPenalty;

    public ModBoilerData(float heatMultiplier, float suPenalty) {
        this.heatMultiplier = heatMultiplier;
        this.suPenalty = suPenalty;
    }

    public float getHeatMultiplier() {
        return heatMultiplier;
    }

    @Override
    public boolean updateTemperature(FluidTankBlockEntity controller) {
        BlockPos controllerPos = controller.getBlockPos();
        Level level = controller.getLevel();
        needsHeatLevelUpdate = false;

        boolean prevPassive = passiveHeat;
        int prevActive = activeHeat;
        passiveHeat = false;
        activeHeat = 0;
        float totalHeat = 0;

        for (int xOffset = 0; xOffset < controller.getWidth(); xOffset++) {
            for (int zOffset = 0; zOffset < controller.getWidth(); zOffset++) {
                BlockPos pos = controllerPos.offset(xOffset, -1, zOffset);
                BlockState blockState = level.getBlockState(pos);
                float heat = BoilerHeater.findHeat(level, pos, blockState);
                if (heat == 0) {
                    passiveHeat = true;
                } else if (heat > 0) {
                    totalHeat += heat;
                }
            }
        }

        activeHeat = Math.round(totalHeat * heatMultiplier);
        passiveHeat &= activeHeat == 0;

        return prevActive != activeHeat || prevPassive != passiveHeat;
    }

    @Override
    public float getEngineEfficiency(int boilerSize) {
        if (isPassive(boilerSize))
            return super.getEngineEfficiency(boilerSize);
        if (activeHeat == 0)
            return 0;
        if (attachedEngines <= 0)
            return super.getEngineEfficiency(boilerSize);
        int boilerLevel = Math.min(activeHeat,
                Math.min(getMaxHeatLevelForWaterSupply(), getMaxHeatLevelForBoilerSize(boilerSize)));
        double baseSu;
        if (boilerLevel <= 20) {
            baseSu = boilerLevel * 16384.0;
        } else {
            baseSu = 327680.0 + 327680.0 * Math.log(boilerLevel / 20.0);
            baseSu = 327680.0 + suPenalty * (baseSu - 327680.0);
        }
        return Math.min(heatMultiplier, (float) (baseSu / 16384.0 / attachedEngines));
    }
}
