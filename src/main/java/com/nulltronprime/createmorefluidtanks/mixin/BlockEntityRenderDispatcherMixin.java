package com.nulltronprime.createmorefluidtanks.mixin;

import com.nulltronprime.createmorefluidtanks.tick.TankTicking;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockEntityRenderDispatcher.class, remap = false)
public class BlockEntityRenderDispatcherMixin {

    @Inject(method = "getRenderer", at = @At("HEAD"), cancellable = true, remap = false)
    private void cmft$skipNonControllerTankRenderer(BlockEntity be,
                                                    CallbackInfoReturnable<BlockEntityRenderer<?>> cir) {
        if (be instanceof FluidTankBlockEntity tank && TankTicking.isOurTank(tank) && !tank.isController())
            cir.setReturnValue(null);
    }
}
