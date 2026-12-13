package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.datafixers.util.Either;
import com.yanny.aci.api.IWidget;
import com.yanny.aci.api.RangeValue;
import com.yanny.aci.api.RelativeRect;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.aci.tooltip.TooltipNodePalette;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IWidgetUtils;
import com.yanny.ali.plugin.client.ClientUtils;
import com.yanny.ali.plugin.common.nodes.ItemNode;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.SubTradesNode;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Per-layout view of ALI's read-only trade tree. The original nodes and JEI search inputs/outputs stay intact. */
public final class AliTradeWidgets extends ClientUtils {
    private final IWidgetUtils delegate;
    private final Map<IDataNode, ItemNode> slots = new IdentityHashMap<>();

    public AliTradeWidgets(IWidgetUtils delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<IWidget> createWidgets(IWidgetUtils utils, List<IDataNode> nodes, RelativeRect bounds, int width) {
        List<IDataNode> rows = compact(nodes);
        return delegate.createWidgets(this, rows, bounds, width);
    }

    @Override
    public void addSlotWidget(Either<ItemStack, TagKey<? extends ItemLike>> item, IDataNode node, RelativeRect bounds) {
        ItemNode replacement = slots.get(node);
        // ALI draws the count (including ranges) over the JEI ingredient.
        var displayed = replacement == null ? item : replacement.getModifiedItem();
        delegate.addSlotWidget(displayed.mapLeft(AliTradeWidgets::icon), replacement == null ? node : replacement, bounds);
    }

    static ItemStack icon(ItemStack stack) {
        return stack.getCount() > 1 ? stack.copyWithCount(1) : stack;
    }

    @Override
    public String getTranslationKey(int id) {
        return delegate.getTranslationKey(id);
    }

    @Override
    public TooltipNodePalette getTooltipCache() {
        return delegate.getTooltipCache();
    }

    List<IDataNode> compact(List<IDataNode> nodes) {
        if (nodes.stream().noneMatch(SubTradesNode.class::isInstance)) {
            return nodes;
        }
        // Mods can register the same random listing repeatedly for weighting. Never deduplicate across levels.
        Set<Group> seen = new HashSet<>();
        List<IDataNode> rows = new ArrayList<>();
        for (IDataNode node : nodes) {
            if (!(node instanceof SubTradesNode<?> variants) || !variants.getTooltip().isEmpty(true)) {
                rows.add(node);
                continue;
            }
            Group group = Group.read(variants.nodes());
            if (group == null) {
                rows.add(node);
            } else if (seen.add(group)) {
                addGroup(rows, variants, group);
            }
        }
        return rows;
    }

    private void addGroup(List<IDataNode> rows, SubTradesNode<?> variants, Group group) {
        List<IDataNode> trades = variants.nodes();
        ItemsToItemsNode row = (ItemsToItemsNode) trades.get(0);
        ItemNode cost = (ItemNode) row.nodes().get(0);
        ItemNode result = (ItemNode) row.nodes().get(2);
        RangeValue prices = group.priceRange();
        slots.put(cost, new ItemNode(cost.getChance(), prices, cost.getModifiedItem(), cost.getTooltip(),
                cost.getFunctions(), cost.getConditions()));
        slots.put(result, new Choices(result, variants.getTooltip(), group.options(), group.terms(), prices));
        rows.add(row);
    }

    // ItemStack itself compares by identity. Keep the original stack (including capabilities) for JEI.
    private record StackKey(ItemStack stack) {
        @Override
        public boolean equals(Object other) {
            return other instanceof StackKey key && ItemStack.isSameItemSameTags(stack, key.stack);
        }

        @Override
        public int hashCode() {
            return Objects.hash(stack.getItem(), stack.getTag());
        }
    }

    private record Option(float min, float max, TooltipNode tooltip) {
    }

    // ALI interns tooltips in a palette, including uses, villager XP and the price modifier.
    private record Terms(StackKey currency, TooltipNode costTip, StackKey second, float secondMin, float secondMax,
            TooltipNode secondTip, float countMin, float countMax, TooltipNode tradeTip) {
    }

    private record Group(Terms terms, Map<StackKey, Option> options) {
        static Group read(List<IDataNode> trades) {
            Terms terms = null;
            Map<StackKey, Option> options = new LinkedHashMap<>();
            for (IDataNode trade : trades) {
                if (!(trade instanceof ItemsToItemsNode row) || row.nodes().size() != 3
                        || !(row.nodes().get(0) instanceof ItemNode cost) || !plain(cost)
                        || !(row.nodes().get(1) instanceof ItemNode second) || !plain(second)
                        || !(row.nodes().get(2) instanceof ItemNode result) || !plain(result)) {
                    return null;
                }
                ItemStack currency = cost.getModifiedItem().left().orElseThrow();
                ItemStack output = result.getModifiedItem().left().orElseThrow();
                if (currency.isEmpty() || output.isEmpty()) {
                    return null;
                }
                Terms next = new Terms(new StackKey(currency), cost.getTooltip(),
                        new StackKey(second.getModifiedItem().left().orElseThrow()), second.getCount().min(),
                        second.getCount().max(), second.getTooltip(), result.getCount().min(), result.getCount().max(),
                        row.getTooltip());
                if (terms != null && !terms.equals(next)) {
                    return null;
                }
                terms = next;
                Option option = new Option(cost.getCount().min(), cost.getCount().max(), result.getTooltip());
                Option old = options.putIfAbsent(new StackKey(output), option);
                if (old != null && !old.equals(option)) {
                    return null;
                }
            }
            return terms == null ? null : new Group(terms, options);
        }

        private static boolean plain(ItemNode slot) {
            return slot.getModifiedItem().left().isPresent() && slot.getChance() == 1 && !slot.getCount().isUnknown()
                    && slot.getConditions().isEmpty() && slot.getFunctions().isEmpty();
        }

        RangeValue priceRange() {
            float min = Float.POSITIVE_INFINITY;
            float max = Float.NEGATIVE_INFINITY;
            for (Option option : options.values()) {
                min = Math.min(min, option.min());
                max = Math.max(max, option.max());
            }
            return new RangeValue(min, max);
        }
    }

    public static final class Choices extends ItemNode {
        private final Map<StackKey, Option> options;
        private final Terms terms;
        private final RangeValue prices;

        private Choices(ItemNode result, TooltipNode empty, Map<StackKey, Option> options, Terms terms,
                RangeValue prices) {
            super(result.getChance(), result.getCount(), result.getModifiedItem(), empty, List.of(), List.of());
            this.options = options;
            this.terms = terms;
            this.prices = prices;
        }

        public void fill(IRecipeSlotBuilder builder, IFocusGroup focuses) {
            List<ItemStack> focus = focuses.getItemStackFocuses(RecipeIngredientRole.OUTPUT)
                    .map(f -> f.getTypedValue().getIngredient()).toList();
            builder.addItemStacks(candidates(focus).stream().map(AliTradeWidgets::icon).toList());
            builder.addRichTooltipCallback((view, tooltip) ->
                    view.getDisplayedItemStack().ifPresent(stack -> addDetails(stack, tooltip)));
        }

        List<ItemStack> candidates(List<ItemStack> focus) {
            List<ItemStack> all = options.keySet().stream().map(StackKey::stack).toList();
            if (!focus.isEmpty()) {
                List<ItemStack> matches = all.stream()
                        .filter(stack -> focus.stream().anyMatch(item -> ItemStack.isSameItemSameTags(item, stack))).toList();
                if (!matches.isEmpty()) {
                    return matches;
                }
            }
            return all;
        }

        private void addDetails(ItemStack stack, ITooltipBuilder tooltip) {
            Option option = options.get(new StackKey(stack));
            if (option == null) {
                return;
            }
            if (option.min() != prices.min() || option.max() != prices.max()) {
                String count = new RangeValue(option.min(), option.max()).toIntString();
                tooltip.add(Component.literal(count + " × ").append(terms.currency().stack().getHoverName()));
            }
            if (!option.tooltip().isEmpty(true)) {
                tooltip.addAll(option.tooltip().getComponents(0, Minecraft.getInstance().options.advancedItemTooltips));
            }
        }
    }
}
