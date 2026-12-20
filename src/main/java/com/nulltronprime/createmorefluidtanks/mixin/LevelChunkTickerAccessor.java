package com.nulltronprime.createmorefluidtanks.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = LevelChunk.class, remap = false)
public interface LevelChunkTickerAccessor {

    @Invoker(value = "updateBlockEntityTicker", remap = false)
    void cmft$updateBlockEntityTicker(BlockEntity be);

    @Invoker(value = "removeBlockEntityTicker", remap = false)
    void cmft$removeBlockEntityTicker(net.minecraft.core.BlockPos pos);
}
