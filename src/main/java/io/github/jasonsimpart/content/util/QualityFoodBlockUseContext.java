package io.github.jasonsimpart.content.util;

import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 方块交互期间的品质上下文。
 * <p>
 * 1.21.1 的 quality_food 把方块品质从 capability 迁到 attachment（{@code LevelData}），
 * 因此取值入口随之改变，其余逻辑不变。
 */
public final class QualityFoodBlockUseContext {
    private static final TagKey<Block> QUALITY_BLOCKS = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("quality_food", "quality_blocks"));
    private static final ThreadLocal<Quality> CURRENT_QUALITY = new ThreadLocal<>();

    private QualityFoodBlockUseContext() {
    }

    public static @Nullable Quality push(Level level, BlockPos pos, BlockState state) {
        Quality previous = CURRENT_QUALITY.get();
        Quality quality = state.is(QUALITY_BLOCKS) ? LevelData.get(level, pos) : Quality.NONE;
        if (QualityUtils.isValidQuality(quality)) {
            CURRENT_QUALITY.set(quality);
        } else {
            CURRENT_QUALITY.remove();
        }
        return previous;
    }

    public static void pop(@Nullable Quality previous) {
        if (previous == null) {
            CURRENT_QUALITY.remove();
            return;
        }
        CURRENT_QUALITY.set(previous);
    }

    public static @Nullable Quality getQuality() {
        return CURRENT_QUALITY.get();
    }
}
