package com.nulltronprime.createmorefluidtanks.mixin;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.nulltronprime.createmorefluidtanks.blockEntity.MaterialPipeFluidTransportBehaviour;
import com.simibubi.create.content.fluids.FluidNetwork;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pump.PumpBlock;

import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(value = FluidNetwork.class, remap = false)
public class FluidNetworkMixin {

    @Shadow
    private Level world;

    @Shadow
    private BlockFace start;

    @Shadow
    private int pauseBeforePropagation;

    @Unique
    private int cmft_scanCooldown = 0;
    @Unique
    private float cmft_cachedFactor = 1.0f;

    @Unique
    private void cmft_scanNetworkForFactor() {
        if (world == null || start == null)
            return;
        float minFactor = Float.MAX_VALUE;
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new LinkedList<>();
        BlockPos startPos = start.getPos();
        queue.add(startPos);

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos))
                continue;
            if (!world.isLoaded(pos))
                continue;

            FluidTransportBehaviour pipe = FluidPropagator.getPipe(world, pos);
            if (pipe instanceof MaterialPipeFluidTransportBehaviour matPipe) {
                if (matPipe.flowMultiplier < minFactor)
                    minFactor = matPipe.flowMultiplier;
            }

            BlockState state = world.getBlockState(pos);
            List<Direction> faces;
            if (state.getBlock() instanceof PumpBlock pump) {
                Direction facing = state.getValue(PumpBlock.FACING);
                faces = new ArrayList<>(2);
                faces.add(facing);
                faces.add(facing.getOpposite());
            } else if (pipe != null) {
                faces = FluidPropagator.getPipeConnections(state, pipe);
            } else {
                continue;
            }
            for (Direction face : faces) {
                BlockPos next = pos.relative(face);
                if (!visited.contains(next) && world.isLoaded(next)) {
                    queue.add(next);
                }
            }
        }

        cmft_cachedFactor = minFactor < Float.MAX_VALUE ? minFactor : 1.0f;
    }

    @ModifyArg(
        method = "tick",
        at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"),
        index = 1,
        remap = false
    )
    private float cmft_correctTransferSpeed(float b) {
        if (cmft_scanCooldown <= 0) {
            cmft_scanCooldown = 20;
            cmft_scanNetworkForFactor();
        } else {
            cmft_scanCooldown--;
        }
        return b * cmft_cachedFactor;
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void onResetTail(CallbackInfo ci) {
        pauseBeforePropagation = 0;
    }

}
