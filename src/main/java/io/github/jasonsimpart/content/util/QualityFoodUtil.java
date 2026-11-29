package io.github.jasonsimpart.content.util;

import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 按权重/数量换算的品质抽样。
 * <p>
 * 1.21.1 取消了枚举式 {@code Quality} 与 {@code QualityConfig}，等级改为数据包注册表，
 * 概率/权重改从 {@code QualityType} 读取，这里统一走 {@link QualityBridge}。
 */
public final class QualityFoodUtil {
    private static final RandomSource RANDOM = RandomSource.create();

    private QualityFoodUtil() {
    }

    public static void applyQuality(ItemStack stack, int count, double weight, @Nullable Player player) {
        if (count == 0) {
            QualityBridge.apply(stack, QualityBridge.get(stack));
            return;
        }

        Quality selected = Quality.NONE;
        double averageWeight = weight / (double) count;
        for (Quality quality : QualityBridge.all()) {
            if (quality.level() == 0) {
                continue;
            }
            double chance = QualityBridge.calculateChance(quality, averageWeight);
            chance = Modification.luck(player).apply(chance);
            if (chance > 0.0D && chance >= RANDOM.nextDouble()) {
                selected = quality;
            }
        }

        QualityUtils.applyQuality(stack, selected);
    }
}
