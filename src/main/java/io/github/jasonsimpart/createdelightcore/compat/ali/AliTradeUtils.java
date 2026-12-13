package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;
import com.yanny.aci.api.RangeValue;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.language.Lang;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.SubTradesNode;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import org.apache.commons.lang3.function.TriFunction;
import org.apache.commons.lang3.reflect.FieldUtils;
import oshi.util.tuples.Pair;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;

final class AliTradeUtils {
    private AliTradeUtils() {
    }

    record Terms(int maxUses, int xp, float priceMultiplier) {
    }

    static void registerListing(IServerRegistry registry, String className,
            TriFunction<IServerUtils, ItemListing, TooltipNode, IDataNode> node,
            BiFunction<IServerUtils, ItemListing, Pair<List<Item>, List<Item>>> collector) {
        try {
            Class<? extends ItemListing> type = Class.forName(className, false, AliTradeUtils.class.getClassLoader())
                    .asSubclass(ItemListing.class);
            registry.registerItemListing(type, (utils, trade, tooltip) -> node.apply(utils, trade, tooltip));
            registry.registerItemListingCollector(type, (utils, trade) -> collector.apply(utils, trade));
        } catch (ClassNotFoundException e) {
            LogUtils.getLogger().warn("ALI could not find the trade class {}", className);
        }
    }

    static ItemsToItemsNode itemsTrade(IServerUtils utils, ItemStack costA, ItemStack costB, ItemStack result,
            Terms terms, TooltipNode tooltip) {
        return itemsTrade(utils, costA, new RangeValue(costA.getCount()), costB, Either.left(result),
                new RangeValue(result.getCount()), TooltipNode.empty(), terms, tooltip);
    }

    static ItemsToItemsNode itemsTrade(IServerUtils utils, ItemStack costA, RangeValue costACount, ItemStack costB,
            Either<ItemStack, TagKey<? extends ItemLike>> result, RangeValue resultCount, TooltipNode resultTooltip,
            Terms terms, TooltipNode tooltip) {
        return itemsTrade(utils, costA, costACount, costB, new RangeValue(costB.getCount()), result, resultCount,
                resultTooltip, terms, tooltip);
    }

    static ItemsToItemsNode itemsTrade(IServerUtils utils, ItemStack costA, RangeValue costACount, ItemStack costB,
            RangeValue costBCount, ItemStack result, RangeValue resultCount, Terms terms, TooltipNode tooltip) {
        return itemsTrade(utils, costA, costACount, costB, costBCount, Either.left(result), resultCount,
                TooltipNode.empty(), terms, tooltip);
    }

    private static ItemsToItemsNode itemsTrade(IServerUtils utils, ItemStack costA, RangeValue costACount, ItemStack costB,
            RangeValue costBCount, Either<ItemStack, TagKey<? extends ItemLike>> result, RangeValue resultCount,
            TooltipNode resultTooltip, Terms terms, TooltipNode tooltip) {
        return new ItemsToItemsNode(utils, Either.left(costA), costACount, TooltipNode.empty(),
                Either.left(costB), costBCount, TooltipNode.empty(),
                result, resultCount, resultTooltip, terms.maxUses(), terms.xp(), terms.priceMultiplier(), tooltip);
    }

    static SubTradesNode<List<IDataNode>> subTrades(IServerUtils utils, List<IDataNode> trades, TooltipNode tooltip) {
        return new SubTradesNode<>(utils, trades, tooltip) {
            @Override
            public List<IDataNode> getSubTrades(IServerUtils utils, List<IDataNode> trades) {
                return trades;
            }
        };
    }

    static ItemsToItemsNode mapTrade(IServerUtils utils, ItemStack costA, ItemStack costB, String displayName,
            Object destination, MapDecoration.Type decoration, Terms terms, TooltipNode tooltip) {
        ItemStack map = new ItemStack(Items.MAP).setHoverName(Component.translatable(displayName));
        TooltipNode mapTooltip = TooltipBuilder.array(builder -> builder
                .add(utils.getValueTooltip(utils, destination).build(Lang.Value.DESTINATION))
                .add(utils.getValueTooltip(utils, decoration).build(Lang.Value.MAP_DECORATION))).build();
        return itemsTrade(utils, costA, new RangeValue(costA.getCount()), costB, Either.left(map),
                new RangeValue(1), mapTooltip, terms, tooltip);
    }

    static Pair<List<Item>, List<Item>> mapItems() {
        return new Pair<>(List.of(Items.EMERALD, Items.COMPASS), List.of(Items.MAP));
    }

    static List<Item> items(ItemStack... stacks) {
        return Arrays.stream(stacks).filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).distinct().toList();
    }

    @SuppressWarnings("unchecked")
    static <T> T readField(Object target, String name) {
        try {
            return (T) FieldUtils.readField(target, name, true);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read " + target.getClass().getName() + "." + name, e);
        }
    }

    @SuppressWarnings("unchecked")
    static <T> T readStaticField(Class<?> owner, String name) {
        try {
            return (T) FieldUtils.readStaticField(owner, name, true);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read " + owner.getName() + "." + name, e);
        }
    }
}
