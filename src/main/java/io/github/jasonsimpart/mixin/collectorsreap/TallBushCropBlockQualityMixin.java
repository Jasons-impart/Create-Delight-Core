package io.github.jasonsimpart.mixin.collectorsreap;

import de.cadentem.quality_food.core.attachments.LevelData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.brdle.collectorsreap.common.block.TallBushCropBlock", remap = false)
public abstract class TallBushCropBlockQualityMixin {
    @Inject(method = "grow", at = @At("RETURN"), remap = false)
    private void createdelightcore$syncFruitBushQuality(
            ServerLevel level,
            BlockState state,
            BlockPos pos,
            int increase,
            CallbackInfo ci
    ) {
        if (createdelightcore$isFruitBushBlock(this)) {
            createdelightcore$syncUpperQuality(level, state, pos);
        }
    }

    @Unique
    private static boolean createdelightcore$isFruitBushBlock(Object block) {
        for (Class<?> type = block.getClass(); type != null; type = type.getSuperclass()) {
            if ("net.brdle.collectorsreap.common.block.FruitBushBlock".equals(type.getName())) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private void createdelightcore$syncUpperQuality(ServerLevel level, BlockState state, BlockPos pos) {
        BlockPos lowerPos = state.hasProperty(DoublePlantBlock.HALF)
                && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                ? pos.below()
                : pos;
        BlockPos upperPos = lowerPos.above();
        Block block = state.getBlock();
        BlockState lowerState = level.getBlockState(lowerPos);
        BlockState upperState = level.getBlockState(upperPos);
        if (lowerState.is(block)
                && upperState.is(block)
                && lowerState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER
                && upperState.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            LevelData.set(level, upperPos, LevelData.get(level, lowerPos));
        }
    }
}
