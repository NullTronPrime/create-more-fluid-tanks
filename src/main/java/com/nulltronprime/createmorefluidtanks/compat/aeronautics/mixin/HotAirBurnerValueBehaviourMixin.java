package com.nulltronprime.createmorefluidtanks.compat.aeronautics.mixin;

import com.nulltronprime.createmorefluidtanks.compat.aeronautics.AeronauticsCompatUtil;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(targets = "dev.eriksonn.aeronautics.content.blocks.hot_air.hot_air_burner.HotAirBurnerValueBehaviour", remap = false)
public abstract class HotAirBurnerValueBehaviourMixin {

    @Shadow(remap = false)
    private int interval;

    @Shadow(remap = false)
    private Supplier<Integer> maxSupplier;

    @Inject(method = "updateInterval", at = @At("TAIL"), remap = false)
    private void cmft$makeMaxReachable(CallbackInfo ci) {
        BlockEntity be = ((BlockEntityBehaviour) (Object) this).blockEntity;
        if (!AeronauticsCompatUtil.isSteamVent(be))
            return;
        if (AeronauticsCompatUtil.liftMultiplier(be) == 1.0)
            return;

        int max = maxSupplier.get();
        if (interval <= 0 || max <= 0 || max % interval == 0)
            return;

        int divisor = interval;
        while (divisor > 1 && max % divisor != 0)
            divisor--;
        interval = divisor;
    }
}
