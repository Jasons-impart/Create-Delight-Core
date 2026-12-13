package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.datafixers.util.Either;
import com.yanny.aci.api.IWidget;
import com.yanny.aci.api.RangeValue;
import com.yanny.aci.api.RelativeRect;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.aci.tooltip.TooltipNodePalette;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.api.IWidgetUtils;
import com.yanny.ali.plugin.client.ClientUtils;
import com.yanny.ali.plugin.client.widget.ItemWidget;
import com.yanny.ali.plugin.common.nodes.ItemNode;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.TradeLevelNode;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import io.github.lightman314.lightmanscurrency.api.events.BuildDefaultMoneyDataEvent;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotRichTooltipCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

final class AliTradeWidgetsRegressionTest {
    private static final AliTradeUtils.Terms TERMS = new AliTradeUtils.Terms(1, 5, 0.05F);

    static void run(IServerUtils utils) {
        tradePageSizes();
        coinPrices(utils);
        TestLayout layout = new TestLayout();
        AliTradeWidgets widgets = new AliTradeWidgets(layout, null, null);
        TradeLevelNode common = new TradeLevelNode(utils, 1, new ItemListing[0]);
        TradeLevelNode rare = new TradeLevelNode(utils, 2, new ItemListing[0]);
        for (int repeat = 0; repeat < 3; repeat++) {
            List<IDataNode> spells = IntStream.range(0, 256).mapToObj(i -> {
                ItemStack scroll = new ItemStack(Items.PAPER);
                scroll.getOrCreateTag().putInt("spell", i);
                return (IDataNode) AliTradeUtils.itemsTrade(utils, new ItemStack(Items.GOLD_NUGGET),
                        new RangeValue(5 + i % 10, 10 + i % 10), ItemStack.EMPTY, Either.left(scroll),
                        new RangeValue(1), TooltipNode.empty(), TERMS, TooltipNode.empty());
            }).toList();
            common.addChildren(AliTradeUtils.subTrades(utils, spells, TooltipNode.empty()));
        }
        common.addChildren(foods(utils, 2));
        common.addChildren(foods(utils, 2));
        common.addChildren(foods(utils, 1));
        rare.addChildren(foods(utils, 2));
        widgets.createWidgets(widgets, common.nodes(), new RelativeRect(162, 0), 162);
        widgets.createWidgets(widgets, rare.nodes(), new RelativeRect(162, 0), 162);
        equal(12, layout.slots.size(), "Three common rows and one rare row");
        equal(6, common.nodes().size(), "The source tree still contains all weighted listings");
        equal(5F, layout.slots.get(0).getCount().min(), "Minimum across all spells");
        equal(19F, layout.slots.get(0).getCount().max(), "Maximum across all spells");
        var spells = (AliTradeWidgets.Choices) layout.slots.get(2);
        List<ItemStack> options = spells.candidates(List.of());
        equal(256, options.size(), "Same-item NBT variants all cycle in one slot");
        equal(List.of(options.get(219)), spells.candidates(List.of(options.get(219).copy())), "Focus by spell NBT");
        var foods = (AliTradeWidgets.Choices) layout.slots.get(5);
        equal(2, foods.candidates(List.of()).size(), "Two distinct foods after deduplication");
        equal(Items.APPLE, foods.candidates(List.of(new ItemStack(Items.APPLE))).get(0).getItem(), "Focus by food");
        equal(2, foods.candidates(List.of(new ItemStack(Items.CARROT))).size(), "Unrelated focus keeps all foods");

        IDataNode simple = food(utils, 2, ItemStack.EMPTY, Items.APPLE.getDefaultInstance());
        IDataNode second = food(utils, 2, new ItemStack(Items.BOOK), Items.BREAD.getDefaultInstance());
        IDataNode differentPrice = food(utils, 4, ItemStack.EMPTY, Items.APPLE.getDefaultInstance());
        IDataNode mixed = AliTradeUtils.subTrades(utils, List.of(simple, second), TooltipNode.empty());
        IDataNode ambiguous = AliTradeUtils.subTrades(utils, List.of(simple, differentPrice), TooltipNode.empty());
        List<IDataNode> unchanged = List.of(simple, mixed, ambiguous);
        equal(unchanged, widgets.compact(unchanged), "Keep ordinary trades, distinct second costs and ambiguous prices");
        System.out.println("ALI JEI layout: 780 candidate rows -> 4 rows (12 slots), 256 spell variants retained");
    }

    private static void tradePageSizes() {
        equal(126, AliTradePage.height(126), "Outside the recipe screen, ALI keeps its default");
        for (int height : List.of(110, 196, 364, 712, 126)) {
            int visible = AliTradePage.layout(height, () -> AliTradePage.height(126));
            equal(height, visible + 8, "One bordered layout fills the recipe area");
        }
        try {
            AliTradePage.layout(288, () -> { throw new IllegalStateException("failed layout"); });
        } catch (IllegalStateException expected) {
            equal(126, AliTradePage.height(126), "A failed layout never leaks the height into other categories");
        }
    }

    private static void coinPrices(IServerUtils utils) {
        TradeCoins coins = new TradeCoins(item -> item == Items.IRON_INGOT
                ? new TradeCoins.Exchange(Items.COPPER_INGOT, 10) : item == Items.COPPER_INGOT
                ? new TradeCoins.Exchange(Items.GOLD_INGOT, 10) : null);
        for (int i = 1; i < 1000; i++) {
            var price = coins.payment(new ItemStack(Items.IRON_INGOT, i), ItemStack.EMPTY);
            equal(i, value(price.first()) + value(price.second()), "Payment keeps value at " + i);
        }
        ItemStack tagged = new ItemStack(Items.IRON_INGOT, 20);
        tagged.getOrCreateTag().putInt("custom", 1);
        equal(tagged, coins.single(tagged), "Do not convert custom tagged stacks");
        equal(Items.GOLD_INGOT, coins.single(new ItemStack(Items.IRON_INGOT, 100)).getItem(), "Multiple tiers");
        equal(12, coins.single(new ItemStack(Items.IRON_INGOT, 12)).getCount(), "One result slot keeps change");

        var icons = new ArrayList<ItemStack>();
        var slot = Proxy.newProxyInstance(IRecipeSlotBuilder.class.getClassLoader(), new Class<?>[]{IRecipeSlotBuilder.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("addItemStack")) icons.add((ItemStack) args[0]);
                    return proxy;
                });
        var builder = (IRecipeLayoutBuilder) Proxy.newProxyInstance(IRecipeLayoutBuilder.class.getClassLoader(),
                new Class<?>[]{IRecipeLayoutBuilder.class}, (proxy, method, args) -> slot);
        TestLayout layout = new TestLayout();
        var widgets = new AliTradeWidgets(layout, builder, coins);
        var split = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT, 12), ItemStack.EMPTY,
                new ItemStack(Items.IRON_INGOT, 20), TERMS, TooltipNode.empty());
        var occupied = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT, 12), new ItemStack(Items.BOOK),
                new ItemStack(Items.BREAD, 3), TERMS, TooltipNode.empty());
        var affix = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.COPPER_INGOT, 30),
                new ItemStack(Items.DIAMOND_BOOTS), TERMS, TooltipNode.empty());
        var range = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT, 10), new RangeValue(10, 25),
                ItemStack.EMPTY, Either.left(new ItemStack(Items.PAPER)), new RangeValue(1), TooltipNode.empty(), TERMS,
                TooltipNode.empty());
        widgets.createWidgets(widgets, List.of(split, occupied, affix, range), new RelativeRect(162, 0), 162);
        equal(Items.GOLD_INGOT, layout.icons.get(0).getItem(), "12 copper quoted in gold");
        equal("1.2", ((AliCoinRange) layout.slots.get(0)).label(), "Fixed quotes keep change as a decimal");
        equal(true, layout.icons.get(1).isEmpty(), "No separate change in JEI");
        equal(Items.COPPER_INGOT, layout.icons.get(2).getItem(), "Payout promotes too");
        equal(2F, layout.slots.get(2).getCount().min(), "Promoted payout count");
        equal("1.2", ((AliCoinRange) layout.slots.get(3)).label(), "A book does not block a decimal price");
        equal(Items.BOOK, layout.icons.get(4).getItem(), "Keep the required book");
        equal(3F, layout.slots.get(5).getCount().min(), "ALI keeps multi-item result count");
        equal(Items.GOLD_INGOT, layout.icons.get(7).getItem(), "5 diamonds plus 3 gold");
        equal(3F, layout.slots.get(7).getCount().min(), "Exact second price promotes");
        equal("1-2.5", ((AliCoinRange) layout.slots.get(9)).label(), "Exact fractional endpoints");
        equal(Items.GOLD_INGOT, layout.icons.get(9).getItem(), "Promote both endpoints to one unit");
        equal(25F, ((ItemNode) range.nodes().get(0)).getCount().max(), "Source range remains intact");
        coinRanges(utils, coins, builder);
        singleSlotPrices(utils, coins, builder);
        cashierPrices(utils, coins, builder);
        equal(true, layout.icons.stream().allMatch(stack -> stack.getCount() <= 1), "No second stack overlay");
        equal(12F, ((ItemNode) split.nodes().get(0)).getCount().min(), "Source price remains intact");
        equal(true, icons.stream().anyMatch(stack -> stack.is(Items.GOLD_INGOT)), "Promoted coin indexed in JEI");
        System.out.println("Trade prices: 999 totals, single-slot quotes, payouts, occupied slots, JEI icons and page sizes passed");
    }

    private static void singleSlotPrices(IServerUtils utils, TradeCoins coins, IRecipeLayoutBuilder builder) {
        TestLayout layout = new TestLayout();
        var widgets = new AliTradeWidgets(layout, builder, coins);
        var soup = new ItemStack(Items.MUSHROOM_STEW);
        var split = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.GOLD_INGOT),
                new ItemStack(Items.COPPER_INGOT, 4), soup, TERMS, TooltipNode.empty());
        var mixedRange = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT), new RangeValue(1, 4),
                new ItemStack(Items.GOLD_INGOT), new RangeValue(1), soup, new RangeValue(1), TERMS, TooltipNode.empty());
        var same = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT, 7),
                new ItemStack(Items.COPPER_INGOT, 3), soup, TERMS, TooltipNode.empty());
        var secondary = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.BOOK), new RangeValue(1),
                new ItemStack(Items.IRON_INGOT), new RangeValue(5, 15), new ItemStack(Items.IRON_INGOT, 105),
                new RangeValue(105), TERMS, TooltipNode.empty());
        var iron = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.IRON_INGOT), new RangeValue(11, 15),
                ItemStack.EMPTY, Either.left(new ItemStack(Items.CROSSBOW)), new RangeValue(1), TooltipNode.empty(),
                TERMS, TooltipNode.empty());
        var unrelated = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.BOOK, 10), new ItemStack(Items.BOOK, 4),
                soup, TERMS, TooltipNode.empty());
        widgets.createWidgets(widgets, List.of(copperRange(utils, 14, 14), split, mixedRange, same,
                secondary, iron, copperRange(utils, 9, 10), unrelated), new RelativeRect(162, 0), 162);
        for (int i : List.of(0, 3, 6, 9)) {
            equal(Items.GOLD_INGOT, layout.icons.get(i).getItem(), "Combined price uses gold");
            equal(true, layout.icons.get(i + 1).isEmpty(), "Only one money slot in JEI");
        }
        equal("1.4", ((AliCoinRange) layout.slots.get(0)).label(), "14 copper");
        equal("1.4", ((AliCoinRange) layout.slots.get(3)).label(), "1 gold + 4 copper");
        equal(4F, ((ItemNode) split.nodes().get(1)).getCount().min(), "Do not mutate the source payment");
        equal("1.1-1.4", ((AliCoinRange) layout.slots.get(6)).label(), "Reversed denominations, ranged change");
        equal(1F, layout.slots.get(9).getCount().min(), "The combined amount reaches exactly one gold");
        equal(Items.BOOK, layout.icons.get(12).getItem(), "Keep the first material");
        equal("0.5-1.5", ((AliCoinRange) layout.slots.get(13)).label(), "Second cost crosses a tier");
        equal("1.05", ((AliCoinRange) layout.slots.get(14)).label(), "Fixed payout crosses two tiers");
        equal("1.1-1.5", ((AliCoinRange) layout.slots.get(15)).label(), "11-15 iron");
        equal(Items.COPPER_INGOT, layout.icons.get(15).getItem(), "Iron to copper");
        equal("0.9-1", ((AliCoinRange) layout.slots.get(18)).label(), "Promote when only the upper bound reaches 10");
        equal(10F, layout.slots.get(21).getCount().min(), "Same material is not currency");
        equal(4F, layout.slots.get(22).getCount().min(), "Keep both material inputs");

        var group = AliTradeUtils.subTrades(utils, List.of(
                food(utils, 2, ItemStack.EMPTY, new ItemStack(Items.COPPER_INGOT, 14)),
                food(utils, 2, ItemStack.EMPTY, new ItemStack(Items.COPPER_INGOT, 14)),
                food(utils, 3, ItemStack.EMPTY, new ItemStack(Items.BREAD, 14)),
                food(utils, 4, ItemStack.EMPTY, new ItemStack(Items.APPLE, 14))), TooltipNode.empty());
        widgets.createWidgets(widgets, List.of(group), new RelativeRect(162, 0), 162);
        equal(30, layout.slots.size(), "One promoted payout row and one cycling row");
        equal("1.4", ((AliCoinRange) layout.slots.get(26)).label(), "A rotating coin payout has its own overlay");
        equal(2, ((AliTradeWidgets.Choices) layout.slots.get(29)).candidates(List.of()).size(), "Other choices stay grouped");
        equal(true, layout.icons.stream().allMatch(stack -> stack.getCount() <= 1), "One count per slot");
    }

    private static ChainData cashierChain() {
        // The LC builder records new entries globally, even for a chain that is never registered.
        var entries = BuildDefaultMoneyDataEvent.getExistingEntries();
        int before = entries.size();
        try {
            return ChainData.builder("cashier", Component.literal("Cashier"))
                    .withCoreChain(Items.IRON_NUGGET).withCoin(Items.GOLD_NUGGET, 10)
                    .withCoin(Items.DIAMOND, 10).withCoin(Items.EMERALD, 10).back().build();
        } finally {
            entries.subList(before, entries.size()).clear();
        }
    }

    private static void cashierPrices(IServerUtils utils, TradeCoins coins, IRecipeLayoutBuilder builder) {
        var chain = cashierChain();
        var crossbow = AliLightmansCurrencyPlugin.Listings.enchantedPrice(chain, 1, 10, 0.25);
        equal(11F, crossbow.min(), "Cashier truncates the surcharge in core units");
        equal(14F, crossbow.max(), "The cashier never asks for 15 iron");
        var chestplate = AliLightmansCurrencyPlugin.Listings.enchantedPrice(chain, 100, 8, 0.25);
        equal(920F, chestplate.min(), "LC only charges the first two stacks of 925");
        equal(1200F, chestplate.max(), "LC only charges the first two stacks of 1275");
        var layout = new TestLayout();
        var widgets = new AliTradeWidgets(layout, builder, coins);
        List<IDataNode> rows = new ArrayList<>();
        for (RangeValue count : List.of(crossbow, new RangeValue(11.25F, 14.75F), new RangeValue(7, 10))) {
            rows.add(AliTradeUtils.itemsTrade(utils, new ItemStack(Items.IRON_INGOT), count, ItemStack.EMPTY,
                    Either.left(new ItemStack(Items.CROSSBOW)), new RangeValue(1), TooltipNode.empty(),
                    TERMS, TooltipNode.empty()));
        }
        widgets.createWidgets(widgets, rows, new RelativeRect(162, 0), 162);
        equal("1.1-1.4", ((AliCoinRange) layout.slots.get(0)).label(), "Cashier crossbow");
        equal("1.1-1.5", ((AliCoinRange) layout.slots.get(3)).label(), "Other providers use ALI's displayed bounds");
        equal("0.7-1", ((AliCoinRange) layout.slots.get(6)).label(), "An upper bound of exactly one copper");
    }

    private static void coinRanges(IServerUtils utils, TradeCoins coins, IRecipeLayoutBuilder builder) {
        TestLayout layout = new TestLayout();
        var widgets = new AliTradeWidgets(layout, builder, coins);
        var screenshot = copperRange(utils, 19, 33);
        var multi = AliTradeUtils.itemsTrade(utils, new ItemStack(Items.IRON_INGOT), new RangeValue(100, 300),
                new ItemStack(Items.BOOK), new RangeValue(1), new ItemStack(Items.COPPER_INGOT),
                new RangeValue(10, 30), TERMS, TooltipNode.empty());
        var choices = AliTradeUtils.subTrades(utils, List.of(
                food(utils, 19, ItemStack.EMPTY, new ItemStack(Items.APPLE)),
                food(utils, 33, ItemStack.EMPTY, new ItemStack(Items.BREAD))), TooltipNode.empty());
        widgets.createWidgets(widgets, List.of(screenshot, multi, copperRange(utils, 2, 8)),
                new RelativeRect(162, 0), 162);
        var range = (AliCoinRange) layout.slots.get(0);
        equal("1.9-3.3", range.label(), "19-33 copper");
        equal(Items.GOLD_INGOT, layout.icons.get(0).getItem(), "Use the upper denomination");
        equal(1, layout.icons.get(0).getCount(), "No JEI integer overlay");
        equal(1F, range.getCount().max(), "No rounded ALI overlay");
        equal(true, layout.icons.get(1).isEmpty(), "A decimal quote keeps the second slot free");
        equal("1-3", ((AliCoinRange) layout.slots.get(3)).label(), "100-300 promotes twice");
        equal(Items.GOLD_INGOT, layout.icons.get(3).getItem(), "Two tiers");
        equal(Items.BOOK, layout.icons.get(4).getItem(), "A non-coin second cost stays separate");
        equal("1-3", ((AliCoinRange) layout.slots.get(5)).label(), "Ranged payout");
        equal(Items.COPPER_INGOT, layout.icons.get(6).getItem(), "Below threshold keeps the currency");
        equal(8F, layout.slots.get(6).getCount().max(), "Below threshold keeps ALI numbers");
        equal(false, layout.slots.get(6) instanceof AliCoinRange, "Normal ranges keep the ordinary tooltip");

        var overlays = new ArrayList<Object>();
        var tips = new ArrayList<AliCoinTooltip>();
        var tooltip = (ITooltipBuilder) Proxy.newProxyInstance(ITooltipBuilder.class.getClassLoader(),
                new Class<?>[]{ITooltipBuilder.class}, (proxy, method, args) -> {
                    if (method.getName().equals("add")) tips.add((AliCoinTooltip) args[0]);
                    return proxy;
                });
        range.decorate((IRecipeSlotBuilder) Proxy.newProxyInstance(IRecipeSlotBuilder.class.getClassLoader(),
                new Class<?>[]{IRecipeSlotBuilder.class}, (proxy, method, args) -> {
                    if (method.getName().equals("setOverlay")) overlays.add(args[0]);
                    if (method.getName().equals("addRichTooltipCallback")) {
                        ((IRecipeSlotRichTooltipCallback) args[0]).onRichTooltip(null, tooltip);
                    }
                    return proxy;
                }), AliCoinTooltipTest.SLOT);
        equal(List.of(range), overlays, "Exactly one custom overlay");
        equal(1, tips.size(), "One dedicated price popup");
        AliCoinTooltipTest.run(tips.get(0), coins);
        String gold = Items.GOLD_INGOT.getDescription().getString();
        String copper = Items.COPPER_INGOT.getDescription().getString();
        equal("2 × " + gold + " + 7 × " + copper,
                AliCoinRange.choicePrice(coins, new ItemStack(Items.COPPER_INGOT), 27, 27).getString(),
                "A focused variant shows its own price");

        var merged = new TestLayout();
        var variantCoins = new TradeCoins(item -> item == Items.GOLD_NUGGET
                ? new TradeCoins.Exchange(Items.GOLD_INGOT, 10) : null);
        var variants = new AliTradeWidgets(merged, builder, variantCoins);
        variants.createWidgets(variants, List.of(choices), new RelativeRect(162, 0), 162);
        equal(3, merged.slots.size(), "Promoting a merged range does not add rows");
        equal("1.9-3.3", ((AliCoinRange) merged.slots.get(0)).label(), "Promote after merging prices");
        equal(2, ((AliTradeWidgets.Choices) merged.slots.get(2)).candidates(List.of()).size(), "Keep both choices");

        var thirds = new TradeCoins(item -> new TradeCoins.Exchange(Items.GOLD_INGOT, 3));
        equal(true, AliCoinRange.promote((ItemNode) screenshot.nodes().get(0), thirds) == null,
                "Never round a non-terminating quote");
        System.out.println("JEI coin intervals: 19-33, mixed tiers, tooltip, payout and grouped prices passed");
    }

    private static ItemsToItemsNode copperRange(IServerUtils utils, int min, int max) {
        return AliTradeUtils.itemsTrade(utils, new ItemStack(Items.COPPER_INGOT), new RangeValue(min, max),
                ItemStack.EMPTY, Either.left(new ItemStack(Items.PAPER)), new RangeValue(1), TooltipNode.empty(),
                TERMS, TooltipNode.empty());
    }

    private static int value(ItemStack stack) {
        return stack.getCount() * (stack.is(Items.GOLD_INGOT) ? 100 : stack.is(Items.COPPER_INGOT) ? 10 : 1);
    }

    private static IDataNode foods(IServerUtils utils, int price) {
        return AliTradeUtils.subTrades(utils, List.of(
                food(utils, price, ItemStack.EMPTY, new ItemStack(Items.BREAD)),
                food(utils, price, ItemStack.EMPTY, new ItemStack(Items.APPLE)),
                food(utils, price, ItemStack.EMPTY, new ItemStack(Items.BREAD))), TooltipNode.empty());
    }

    private static IDataNode food(IServerUtils utils, int price, ItemStack second, ItemStack result) {
        return AliTradeUtils.itemsTrade(utils, new ItemStack(Items.GOLD_NUGGET, price), second, result, TERMS, TooltipNode.empty());
    }

    private static void equal(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }

    private static final class TestLayout extends ClientUtils {
        private final List<ItemNode> slots = new ArrayList<>();
        private final List<ItemStack> icons = new ArrayList<>();

        @Override
        public List<IWidget> createWidgets(IWidgetUtils utils, List<IDataNode> nodes, RelativeRect rect, int width) {
            // ALI's arrow and level textures require Minecraft.options. Exercise the actual item widgets headlessly.
            for (IDataNode node : nodes) {
                for (IDataNode slot : ((ItemsToItemsNode) node).nodes()) {
                    new ItemWidget(utils, slot, new RelativeRect(18, 18), width);
                }
            }
            return List.of();
        }

        @Override
        public void addSlotWidget(Either<ItemStack, TagKey<? extends ItemLike>> stack, IDataNode node, RelativeRect rect) {
            slots.add((ItemNode) node);
            icons.add(stack.left().orElseThrow());
        }

        @Override
        public String getTranslationKey(int id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public TooltipNodePalette getTooltipCache() {
            throw new UnsupportedOperationException();
        }
    }
}
