package io.github.jasonsimpart.compat.qualityfood;

import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.codecs.QualityType;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21.1 的品质等级访问入口。
 * <p>
 * 1.20.1 的 {@code Quality} 是枚举，直接写 {@code Quality.DIAMOND}；1.21.1 改成
 * {@code Quality(type, level, effects)} 的 record，类型由数据包注册表 {@code quality_food:quality_types} 提供。
 * 这里按 {@code level} 反查类型，让移植过来的代码仍能按等级表达品质。
 */
public final class QualityBridge {
    /** 1.21.1 内置等级：iron=1、gold=2、diamond=3。 */
    public static final int LEVEL_IRON = 1;
    public static final int LEVEL_GOLD = 2;
    public static final int LEVEL_DIAMOND = 3;
    public static final int MAX_LEVEL = LEVEL_DIAMOND;

    public static final Quality NONE = Quality.NONE;
    public static final Quality PLAYER_PLACED = Quality.PLAYER_PLACED;

    /** 品质作物方块标签（quality_food 自己声明的）。 */
    public static final TagKey<Block> QUALITY_CROPS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("quality_food", "quality_crops"));

    private QualityBridge() {
    }

    /** 取指定等级的品质实例；找不到对应等级时返回 {@link Quality#NONE}。 */
    public static Quality ofLevel(int level) {
        if (level <= 0) {
            return Quality.NONE;
        }
        return Quality.getRandom(ItemStack.EMPTY, level);
    }

    /** 1..3 的全部等级，用于替代枚举的 {@code values()}。 */
    public static List<Quality> all() {
        List<Quality> out = new ArrayList<>(MAX_LEVEL);
        for (int level = 1; level <= MAX_LEVEL; level++) {
            Quality quality = ofLevel(level);
            if (quality != Quality.NONE) {
                out.add(quality);
            }
        }
        return out;
    }

    public static boolean isValid(Quality quality) {
        return QualityUtils.isValidQuality(quality);
    }

    public static int levelOf(Quality quality) {
        return quality == null ? 0 : Math.max(quality.level(), 0);
    }

    public static Holder<QualityType> typeOf(Quality quality) {
        try {
            return quality == null || quality == Quality.NONE ? null : quality.getType();
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /** 该等级的基础出现概率。 */
    public static double chance(Quality quality) {
        Holder<QualityType> type = typeOf(quality);
        return type == null ? 0.0D : type.value().chance();
    }

    public static double weight(Quality quality) {
        Holder<QualityType> type = typeOf(quality);
        return type == null ? 0.0D : type.value().weight();
    }

    public static double minWeight(Quality quality) {
        Holder<QualityType> type = typeOf(quality);
        return type == null ? 0.0D : type.value().minWeight();
    }

    public static double calculateChance(Quality quality, double weight) {
        Holder<QualityType> type = typeOf(quality);
        return type == null ? 0.0D : QualityUtils.calculateChance(type.value(), weight);
    }

    public static Quality get(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Quality.NONE : QualityUtils.getQuality(stack);
    }

    public static boolean has(ItemStack stack) {
        return stack != null && !stack.isEmpty() && QualityUtils.hasQuality(stack);
    }

    public static void apply(ItemStack stack, Quality quality) {
        if (stack == null || stack.isEmpty() || !isValid(quality)) {
            return;
        }
        QualityUtils.applyQuality(stack, quality);
    }

    /** 按玩家上下文决定品质（依当前难度/配置）。 */
    public static void apply(ItemStack stack, Player player) {
        if (stack == null || stack.isEmpty() || player == null) {
            return;
        }
        QualityUtils.applyQuality(stack, player, player.level().registryAccess());
    }

    public static void clear(ItemStack stack) {
        QualityFoodCompat.clearQuality(stack);
    }

    public static boolean isRelevantCrop(BlockState state) {
        return state != null && state.is(QUALITY_CROPS);
    }
}
