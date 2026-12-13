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
import io.github.jasonsimpart.createdelightcore.compat.ali.AliCoinRange.Payment;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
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

    private final IRecipeLayoutBuilder builder;
    private final TradeCoins coins;
    private final Set<Item> extraInputs = new HashSet<>();
    private final Set<Item> extraOutputs = new HashSet<>();

    public AliTradeWidgets(IWidgetUtils delegate, IRecipeLayoutBuilder builder, TradeCoins coins) {
        this.delegate = delegate;
        this.builder = builder;
        this.coins = coins;
    }

    @Override
    public List<IWidget> createWidgets(IWidgetUtils utils, List<IDataNode> nodes, RelativeRect bounds, int width) {
        List<IDataNode> rows = compact(nodes);
        if (coins != null) {
            for (IDataNode row : rows) {
                if (row instanceof ItemsToItemsNode trade && trade.nodes().size() == 3) {
                    displayPrices(trade.nodes());
                }
            }
        }
        return delegate.createWidgets(this, rows, bounds, width);
    }

    @Override
    public void addSlotWidget(Either<ItemStack, TagKey<? extends ItemLike>> item, IDataNode node, RelativeRect bounds) {
        ItemNode replacement = slots.get(node);
        // ALI draws the count (including ranges) over the JEI ingredient.
        var displayed = replacement == null ? item : replacement.getModifiedItem();
        delegate.addSlotWidget(displayed.mapLeft(AliTradeWidgets::icon), replacement == null ? node : replacement, bounds);
    }

    // JEI can quote a decimal in one slot even when the actual merchant requires two stacks.
    private void displayPrices(List<IDataNode> row) {
        if (row.get(0) instanceof ItemNode first && row.get(1) instanceof ItemNode second) {
            combineCosts(first, second);
        }
        for (int i = 0; i < 3; i++) {
            if (!(row.get(i) instanceof ItemNode original)) {
                continue;
            }
            ItemNode node = slots.getOrDefault(original, original);
            if (node instanceof Choices || !Group.plain(node)) {
                continue;
            }
            ItemNode preview = AliCoinRange.promote(node, coins);
            if (preview != null) {
                slots.put(original, preview);
                index(preview.getModifiedItem().left().orElseThrow(),
                        i == 2 ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT);
            }
        }
    }

    private void combineCosts(ItemNode first, ItemNode second) {
        ItemNode cost = slots.getOrDefault(first, first);
        if (slots.containsKey(second) || !Group.plain(cost) || !Group.plain(second)) {
            return;
        }
        ItemStack other = second.getModifiedItem().left().orElseThrow();
        if (other.isEmpty()) {
            return;
        }
        Payment total = new Payment(cost.getModifiedItem().left().orElseThrow(), cost.getCount())
                .combine(coins, other, second.getCount());
        if (total != null) {
            slots.put(first, new ItemNode(cost.getChance(), total.count(), total.currency(),
                    cost.getTooltip(), cost.getFunctions(), cost.getConditions()));
            slots.put(second, new ItemNode(1, new RangeValue(0), ItemStack.EMPTY,
                    TooltipNode.empty(), List.of(), List.of()));
        }
    }

    private void index(ItemStack after, RecipeIngredientRole role) {
        // ALI's own collector runs before price conversion. Include the promoted denomination in JEI searches.
        Set<Item> indexed = role == RecipeIngredientRole.INPUT ? extraInputs : extraOutputs;
        if (indexed.add(after.getItem())) {
            builder.addInvisibleIngredients(role).addItemStack(icon(after));
        }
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
        // A JEI carousel has only one count overlay. Give promoted payouts their own price,
        // keeping all other variants in the carousel even if some outcomes are coins.
        if (coins != null && group.terms().countMax() >= 2) {
            Set<StackKey> payouts = new HashSet<>();
            for (StackKey output : group.options().keySet()) {
                if (coins.denominations(output.stack(), (int) group.terms().countMax()).size() > 1) {
                    payouts.add(output);
                }
            }
            if (!payouts.isEmpty()) {
                List<IDataNode> remaining = new ArrayList<>();
                Set<StackKey> added = new HashSet<>();
                for (IDataNode trade : trades) {
                    ItemNode item = (ItemNode) ((ItemsToItemsNode) trade).nodes().get(2);
                    StackKey key = new StackKey(item.getModifiedItem().left().orElseThrow());
                    if (!payouts.contains(key)) {
                        remaining.add(trade);
                    } else if (added.add(key)) {
                        rows.add(trade);
                    }
                }
                if (remaining.isEmpty()) {
                    return;
                }
                trades = remaining;
                group = Group.read(remaining);
            }
        }
        ItemsToItemsNode row = (ItemsToItemsNode) trades.get(0);
        ItemNode cost = (ItemNode) row.nodes().get(0);
        ItemNode result = (ItemNode) row.nodes().get(2);
        RangeValue prices = group.priceRange();
        slots.put(cost, new ItemNode(cost.getChance(), prices, cost.getModifiedItem(), cost.getTooltip(),
                cost.getFunctions(), cost.getConditions()));
        slots.put(result, new Choices(result, variants.getTooltip(), group.options(), group.terms(), prices, coins));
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
        private final TradeCoins coins;

        private Choices(ItemNode result, TooltipNode empty, Map<StackKey, Option> options, Terms terms,
                RangeValue prices, TradeCoins coins) {
            super(result.getChance(), result.getCount(), result.getModifiedItem(), empty, List.of(), List.of());
            this.options = options;
            this.terms = terms;
            this.prices = prices;
            this.coins = coins;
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
                Payment price = new Payment(terms.currency().stack(), new RangeValue(option.min(), option.max()));
                if (coins != null && !terms.second().stack().isEmpty()) {
                    Payment total = price.combine(coins, terms.second().stack(),
                            new RangeValue(terms.secondMin(), terms.secondMax()));
                    if (total != null) {
                        price = total;
                    }
                }
                tooltip.add(AliCoinRange.choicePrice(coins, price.currency(), price.count().min(), price.count().max()));
            }
            if (!option.tooltip().isEmpty(true)) {
                tooltip.addAll(option.tooltip().getComponents(0, Minecraft.getInstance().options.advancedItemTooltips));
            }
        }
    }
}
