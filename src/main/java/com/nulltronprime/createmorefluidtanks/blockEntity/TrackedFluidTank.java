package com.nulltronprime.createmorefluidtanks.blockEntity;

import java.util.function.Consumer;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public class TrackedFluidTank extends SmartFluidTank {

    private final FluidTankBlockEntity owner;

    public TrackedFluidTank(int capacity, Consumer<FluidStack> updateCallback, FluidTankBlockEntity owner) {
        super(capacity, updateCallback);
        this.owner = owner;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        int filled = super.fill(resource, action);
        if (!action.simulate() && filled > 0)
            TankFlowTracker.recordFill(owner, filled);
        return filled;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack drained = super.drain(maxDrain, action);
        if (!action.simulate() && !drained.isEmpty())
            TankFlowTracker.recordDrain(owner, drained.getAmount());
        return drained;
    }
}
