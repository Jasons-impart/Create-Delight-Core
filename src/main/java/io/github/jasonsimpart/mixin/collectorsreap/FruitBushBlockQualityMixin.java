package io.github.jasonsimpart.mixin.collectorsreap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.util.DropData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.brdle.collectorsreap.common.block.FruitBushBlock", remap = false)
public class FruitBushBlockQualityMixin {
    @WrapOperation(
            method = "useBush",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/brdle/collectorsreap/common/block/FruitBushBlock;"
                            + "dropFruit(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
                    remap = false
            ),
            remap = false,
            require = 1
    )
    private void createdelightcore$withHarvestQuality(
            @Coerce Object instance,
            Level level,
            BlockPos pos,
            Operation<Void> original,
            @Local(argsOnly = true) BlockState state,
            @Local(argsOnly = true) Player player
    ) {
        BlockPos lowerPos = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                ? pos.below()
                : pos;
        BlockState lowerState = level.getBlockState(lowerPos);
        DropData previous = DropData.push(DropData.create(
                LevelData.get(level, lowerPos), lowerState, player,
                level.getBlockState(lowerPos.below()), level, lowerPos));
        try {
            original.call(instance, level, pos);
        } finally {
            DropData.pop(previous);
        }
    }
}
