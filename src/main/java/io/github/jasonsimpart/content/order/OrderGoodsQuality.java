package io.github.jasonsimpart.content.order;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class OrderGoodsQuality {
    public static final String ORDER_TAG_PREFIX = "order/";

    private OrderGoodsQuality() {
    }

    public static ResourceLocation orderTagId(String orderType) {
        return ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, ORDER_TAG_PREFIX + orderType);
    }

    public static TagKey<Item> orderTag(String orderType) {
        return TagKey.create(Registries.ITEM, orderTagId(orderType));
    }

    public static boolean matchesOrderType(ItemStack stack, String orderType) {
        return !stack.isEmpty() && OrderTypeProperties.contains(orderType) && stack.is(orderTag(orderType));
    }

    public static boolean satisfies(ItemStack stack, String orderType, int minQuality) {
        int quality = getQuality(stack, orderType);
        return quality > 0 && quality >= minQuality;
    }

    public static int getQuality(ItemStack stack, String orderType) {
        if (!matchesOrderType(stack, orderType)) {
            return 0;
        }

        if ("western_wine".equals(orderType)) {
            return qualityLevelOf(stack) > 0 ? 3 : 2;
        }

        Optional<OrderTypeProperties.Properties> properties = OrderTypeProperties.get(orderType);
        if (properties.isEmpty()) {
            return 0;
        }

        int qualityLevel = qualityLevelOf(stack);
        int complexityLevel = getComplexityLevel(stack, properties.get().diversity());
        return clampQuality(qualityLevel + complexityLevel);
    }

    public static int getComplexityLevel(ItemStack stack, String orderType) {
        return OrderTypeProperties.get(orderType)
                .map(properties -> getComplexityLevel(stack, properties.diversity()))
                .orElse(0);
    }

    public static double getComplexity(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }

        // solapplepie（solsweetpotato）未移植到 1.21.1，复杂度恒为 0：订单品质只由 quality_food 等级决定。
        return 0;
    }

    /**
     * 取物品的 quality_food 等级。
     * <p>
     * quality_food 在 1.20.1 是必需依赖，1.21.1 改为可选；缺失时按无品质处理，
     * 订单仍可正常生成与结算。
     */
    private static int qualityLevelOf(ItemStack stack) {
        return OptionalMods.isLoaded(ModIds.QUALITY_FOOD)
                ? Math.max(0, QualityBridge.get(stack).level())
                : 0;
    }

    private static int getComplexityLevel(ItemStack stack, double[] diversity) {
        double complexity = getComplexity(stack);
        int level = 0;
        for (double threshold : diversity) {
            if (complexity <= threshold) {
                break;
            }
            level++;
        }
        return level;
    }

    private static int clampQuality(int value) {
        return Math.max(1, Math.min(3, value));
    }
}
