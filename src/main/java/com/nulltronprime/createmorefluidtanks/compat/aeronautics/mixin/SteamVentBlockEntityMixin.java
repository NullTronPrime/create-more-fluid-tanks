package com.nulltronprime.createmorefluidtanks.compat.aeronautics.mixin;

import com.nulltronprime.createmorefluidtanks.compat.aeronautics.AeronauticsCompatUtil;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.Supplier;

@Mixin(targets = "dev.eriksonn.aeronautics.content.blocks.hot_air.steam_vent.SteamVentBlockEntity", remap = false)
public abstract class SteamVentBlockEntityMixin {

    @Unique
    private boolean cmft$needsDefaultOutput = true;

    @Unique
    private double cmft$aeronauticsLiftMultiplier() {
        return AeronauticsCompatUtil.liftMultiplier((BlockEntity) (Object) this);
    }

    @Redirect(
        method = "addBehaviours",
        at = @At(
            value = "INVOKE",
            target = "Ldev/eriksonn/aeronautics/content/blocks/hot_air/steam_vent/SteamVentBlockEntity$SteamVentValueBehaviour;between(Ljava/util/function/Supplier;Ljava/util/function/Supplier;)Lcom/simibubi/create/foundation/blockEntity/behaviour/scrollValue/ScrollValueBehaviour;"
        ),
        remap = false
    )
    private ScrollValueBehaviour cmft$scaleSteamVentSlider(
                                                           dev.eriksonn.aeronautics.content.blocks.hot_air.steam_vent.SteamVentBlockEntity.SteamVentValueBehaviour behaviour,
                                                           Supplier<Integer> min,
                                                           Supplier<Integer> max) {
        Supplier<Integer> scaledMin = () -> (int) Math.round(min.get() * cmft$aeronauticsLiftMultiplier());
        Supplier<Integer> scaledMax = () -> (int) Math.round(max.get() * cmft$aeronauticsLiftMultiplier());
        Object target = behaviour;
        try {
            Method between = target.getClass().getMethod("between", Supplier.class, Supplier.class);
            return (ScrollValueBehaviour) between.invoke(target, scaledMin, scaledMax);
        } catch (ReflectiveOperationException e) {
            if (target instanceof ScrollValueBehaviour scrollValue)
                return scrollValue.between(scaledMin.get(), scaledMax.get());
            throw new IllegalStateException("Unexpected steam vent value behaviour", e);
        }
    }

    @Inject(method = "read", at = @At("TAIL"), remap = false)
    private void cmft$markLoaded(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        cmft$needsDefaultOutput = false;
    }

    @Inject(method = "getAndCacheTank", at = @At("TAIL"), remap = false)
    private void cmft$applyDefaultOutput(CallbackInfo ci) {
        if (!cmft$needsDefaultOutput)
            return;
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide)
            return;

        double multiplier = cmft$aeronauticsLiftMultiplier();
        if (multiplier == 1.0)
            return;

        try {
            Field behaviourField = self.getClass().getDeclaredField("steamAmountBehaviour");
            behaviourField.setAccessible(true);
            Object behaviour = behaviourField.get(self);
            Field maxCapacityField = self.getClass().getDeclaredField("maxCapacity");
            maxCapacityField.setAccessible(true);
            int scaledMax = (int) Math.round(maxCapacityField.getInt(self) * multiplier);
            if (behaviour instanceof ScrollValueBehaviour scrollValue) {
                scrollValue.setValue(scaledMax);
                cmft$needsDefaultOutput = false;
            }
        } catch (ReflectiveOperationException e) {
            cmft$needsDefaultOutput = false;
        }
    }
}
