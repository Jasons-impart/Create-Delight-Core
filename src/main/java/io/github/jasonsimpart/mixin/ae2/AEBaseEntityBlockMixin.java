package io.github.jasonsimpart.mixin.ae2;

import appeng.block.AEBaseEntityBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * AE2's {@code getBlockEntity(BlockGetter, BlockPos)} calls
 * {@code BlockGetter.getBlockEntity}, which on {@link ServerLevel} can
 * {@code managedBlock} and deadlock with C2ME {@code ReadFromDisk.downgradeFromThis}.
 * Non-server getters keep the original call. Server lookups use
 * {@code ServerChunkCache.getChunkNow} (already null off-thread / unloading) and
 * {@link LevelChunk.EntityCreationType#IMMEDIATE} so pending entities still promote.
 */
@Mixin(value = AEBaseEntityBlock.class, remap = false)
public abstract class AEBaseEntityBlockMixin {
    @WrapOperation(
            method = "getBlockEntity(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lappeng/blockentity/AEBaseBlockEntity;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/BlockGetter;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"
            )
    )
    @Nullable
    private BlockEntity createdelightcore$getBlockEntityNonBlocking(
            BlockGetter level, BlockPos pos, Operation<BlockEntity> original) {
        if (level instanceof ServerLevel serverLevel) {
            if (serverLevel.isOutsideBuildHeight(pos)) {
                return null;
            }
            LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        }
        return original.call(level, pos);
    }
}
