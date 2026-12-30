package io.github.jasonsimpart.mixin.culturaldelights;

import de.cadentem.quality_food.core.attachments.LevelData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.baisylia.culturaldelights.block.custom.CornBlock", remap = false)
public class CornBlockQualityMixin {
    @Unique
    private static final ResourceLocation createdelightcore$CORN_UPPER =
            ResourceLocation.fromNamespaceAndPath("culturaldelights", "corn_upper");

    @Inject(method = "randomTick", at = @At("RETURN"), remap = false)
    private void createdelightcore$syncQualityAfterNaturalGrowth(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        createdelightcore$syncUpperQuality(level, pos);
    }

    @Inject(method = "performBonemeal", at = @At("RETURN"), remap = false)
    private void createdelightcore$syncQualityAfterBonemeal(
            ServerLevel level,
            RandomSource random,
            BlockPos pos,
            BlockState state,
            CallbackInfo ci
    ) {
        createdelightcore$syncUpperQuality(level, pos);
    }

    @Unique
    private static void createdelightcore$syncUpperQuality(ServerLevel level, BlockPos lowerPos) {
        BlockPos upperPos = lowerPos.above();
        if (createdelightcore$CORN_UPPER.equals(
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(upperPos).getBlock()))) {
            LevelData.set(level, upperPos, LevelData.get(level, lowerPos));
        }
    }
}
