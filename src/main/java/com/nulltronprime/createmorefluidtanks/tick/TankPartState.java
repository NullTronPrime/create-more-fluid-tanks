package com.nulltronprime.createmorefluidtanks.tick;

public interface TankPartState {

    boolean needsPartTick();

    void afterPartTick();

    void invalidatePartList();

    void addActivePart(com.simibubi.create.content.fluids.tank.FluidTankBlockEntity part);
}
