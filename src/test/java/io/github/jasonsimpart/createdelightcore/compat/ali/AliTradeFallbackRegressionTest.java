package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.yanny.aci.api.RangeValue;
import com.yanny.aci.manager.CorePluginManager;
import com.yanny.aci.manager.CoreServerRegistry;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.IClientRegistry;
import com.yanny.ali.api.ICommonRegistry;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.configuration.AliConfig;
import com.yanny.ali.manager.AliClientRegistry;
import com.yanny.ali.manager.AliCommonRegistry;
import com.yanny.ali.plugin.common.nodes.ItemNode;
import com.yanny.ali.plugin.common.nodes.MissingNode;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.SubTradesNode;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.configured.ConfiguredItemListing;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.mods.VillagerTradeMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import org.apache.commons.lang3.function.TriFunction;
import oshi.util.tuples.Pair;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

public final class AliTradeFallbackRegressionTest {
    private static final IServerUtils UTILS = (IServerUtils) Proxy.newProxyInstance(
            IServerUtils.class.getClassLoader(), new Class<?>[]{IServerUtils.class}, (proxy, method, args) ->
                    switch (method.getName()) {
                        case "getValueTooltip" -> TooltipBuilder.value(args[1]);
                        case "getItemListing" -> AliTradeFallback.getItemListing((IServerUtils) proxy, (ItemListing) args[1],
                                (TooltipNode) args[2]);
                        case "collectItems" -> AliTradeFallback.collectItems((IServerUtils) proxy, (ItemListing) args[1]);
                        default -> throw new UnsupportedOperationException(method.getName());
                    });

    private AliTradeFallbackRegressionTest() {
    }

    public static void run() {
        var previousManager = CorePluginManager.INSTANCE;
        try {
            new TestPluginManager();
            extremeRandomSources();
            nativeOfferSkipsSampling();
            firstThrowSkipsRemainingProbes();
            matchingProbesShortCircuit();
            aggregateCountsInAllSlots();
            aggregateAndCollectUniqueItems();
            recoverSingleEmbeddedOffer();
            configuredTradeReplacesEmeralds();
            AliTradeWidgetsRegressionTest.run(UTILS);
        } finally {
            CorePluginManager.INSTANCE = previousManager;
        }
    }

    private static void extremeRandomSources() {
        RandomSource min = new AliTradeFallback.MinRandomSource();
        RandomSource max = new AliTradeFallback.MaxRandomSource();
        equal(0, min.nextInt(47), "Minimum bounded draw");
        equal(46, max.nextInt(47), "Maximum bounded draw");
        equal(0, max.nextInt(1), "Maximum draw with one choice");
        equal(8, min.nextInt(8, 11), "Minimum draw with an origin");
        equal(10, max.nextInt(8, 11), "Maximum draw with an origin");
        equal(0.0F, min.nextFloat(), "Minimum float");
        equal(0.999999F, max.nextFloat(), "Maximum float");
        equal(0.0D, min.nextDouble(), "Minimum double");
        equal(0.999999D, max.nextDouble(), "Maximum double");
        equal(false, min.nextBoolean(), "Minimum boolean");
        equal(true, max.nextBoolean(), "Maximum boolean");
        equal(0L, min.nextLong(), "Minimum long");
        equal(Integer.MAX_VALUE, max.nextInt(), "Maximum unbounded draw");
    }

    private static void nativeOfferSkipsSampling() {
        AtomicInteger calls = new AtomicInteger();
        ItemListing listing = (entity, random) -> {
            calls.incrementAndGet();
            return offer(new ItemStack(Items.EMERALD, 5), ItemStack.EMPTY, new ItemStack(Items.BREAD));
        };
        ItemsToItemsNode node = requireNode(ItemsToItemsNode.class, listing);
        assertCount(node, 0, 5, 5);
        equal(1, calls.get(), "A native offer skips all extra probes");
    }

    private static void firstThrowSkipsRemainingProbes() {
        AtomicInteger probes = new AtomicInteger();
        ItemListing listing = (entity, random) -> {
            if (random != null) {
                probes.incrementAndGet();
                throw new AssertionError("This trade needs an entity");
            }
            return null;
        };
        requireNode(MissingNode.class, listing);
        equal(1, probes.get(), "The first failed probe stops sampling");
        assertItems(collect(listing), List.of(), List.of());
        equal(2, probes.get(), "The collector stops at the same probe");
    }

    private static void matchingProbesShortCircuit() {
        AtomicInteger probes = new AtomicInteger();
        ItemListing listing = (entity, random) -> {
            if (random == null) {
                throw new NullPointerException("This trade needs a RandomSource");
            }
            probes.incrementAndGet();
            ItemStack result = new ItemStack(Items.BREAD, 2);
            result.getOrCreateTag().putString("variety", "plain");
            return offer(new ItemStack(Items.EMERALD, 6 + random.nextInt(1)), new ItemStack(Items.COMPASS), result);
        };
        ItemsToItemsNode node = requireNode(ItemsToItemsNode.class, listing);
        assertCount(node, 0, 6, 6);
        equal(2, probes.get(), "Matching extremes skip all seeded samples");
        assertItems(collect(listing), List.of(Items.EMERALD, Items.COMPASS), List.of(Items.BREAD));
        equal(4, probes.get(), "The collector uses the same short circuit");
    }

    private static void aggregateCountsInAllSlots() {
        AtomicInteger probes = new AtomicInteger();
        ItemStack reused = new ItemStack(Items.BREAD);
        ItemListing listing = (entity, random) -> {
            if (random == null) {
                return null;
            }
            probes.incrementAndGet();
            reused.setCount(random.nextInt(8, 11));
            return offer(new ItemStack(Items.EMERALD, random.nextInt(5, 9)),
                    new ItemStack(Items.WHEAT, random.nextInt(1, 4)), reused);
        };
        ItemsToItemsNode node = requireNode(ItemsToItemsNode.class, listing);
        assertCount(node, 0, 5, 8);
        assertCount(node, 1, 1, 3);
        assertCount(node, 2, 8, 10);
        equal(16, probes.get(), "Different counts trigger the full sampling budget");
    }

    private static void aggregateAndCollectUniqueItems() {
        ItemListing listing = (entity, random) -> {
            if (random == null) {
                return null;
            }
            int variant = random.nextInt(3);
            ItemStack result = new ItemStack(variant == 1 ? Items.BREAD : Items.APPLE);
            result.getOrCreateTag().putInt("variant", variant);
            return offer(new ItemStack(Items.EMERALD), new ItemStack(Items.EMERALD), result);
        };
        SubTradesNode<?> trades = requireNode(SubTradesNode.class, listing);
        equal(3, trades.nodes().size(), "Repeated offers collapse while different NBT stays distinct");
        Set<Integer> variants = trades.nodes().stream().map(node -> stack((ItemsToItemsNode) node, 2).getTag().getInt("variant"))
                .collect(Collectors.toSet());
        equal(Set.of(0, 1, 2), variants, "The seeded probes find the intermediate variant");
        Pair<List<Item>, List<Item>> collected = collect(listing);
        equal(List.of(Items.EMERALD), collected.getA(), "Both cost slots are deduplicated");
        equal(2, collected.getB().size(), "Output items are deduplicated across NBT variants");
        equal(Set.of(Items.APPLE, Items.BREAD), Set.copyOf(collected.getB()), "The collector finds all sampled items");
    }

    private static void recoverSingleEmbeddedOffer() {
        EmbeddedOfferListing listing = new EmbeddedOfferListing();
        ItemsToItemsNode node = requireNode(ItemsToItemsNode.class, listing);
        assertCount(node, 0, 9, 9);
        equal(Items.MAP, stack(node, 2).getItem(), "A private offer on a superclass is displayed");
        assertItems(collect(listing), List.of(Items.EMERALD, Items.COMPASS), List.of(Items.MAP));
        ItemListing ambiguous = new AmbiguousOfferListing();
        requireNode(MissingNode.class, ambiguous);
        assertItems(collect(ambiguous), List.of(), List.of());
    }

    @SuppressWarnings("unchecked")
    private static void configuredTradeReplacesEmeralds() {
        Map<String, Object> handlers = new HashMap<>();
        IServerRegistry registry = (IServerRegistry) Proxy.newProxyInstance(IServerRegistry.class.getClassLoader(),
                new Class<?>[]{IServerRegistry.class}, (proxy, method, args) -> {
                    if (args[0] == ConfiguredItemListing.class) {
                        handlers.put(method.getName(), args[1]);
                    }
                    return null;
                });
        new AliLightmansCurrencyPlugin().registerServer(registry);
        var nodeHandler = (TriFunction<IServerUtils, ConfiguredItemListing, TooltipNode, IDataNode>) handlers.get("registerItemListing");
        var collector = (BiFunction<IServerUtils, ConfiguredItemListing, Pair<List<Item>, List<Item>>>) handlers.get("registerItemListingCollector");
        VillagerTradeMod currency = new VillagerTradeMod() {
            @Override
            public ItemStack modifyCost(Entity entity, ItemStack stack) {
                return new ItemStack(Items.GOLD_NUGGET, stack.getCount());
            }

            @Override
            public ItemStack modifyResult(Entity entity, ItemStack stack) {
                return new ItemStack(Items.IRON_NUGGET, stack.getCount());
            }
        };
        ItemListing source = (entity, random) -> random == null ? null : offer(new ItemStack(Items.EMERALD, random.nextInt(6, 9)),
                new ItemStack(Items.EMERALD), new ItemStack(Items.EMERALD, 2));
        ConfiguredItemListing single = new ConfiguredItemListing(source, () -> currency);
        ItemsToItemsNode trade = (ItemsToItemsNode) nodeHandler.apply(UTILS, single, TooltipNode.empty());
        assertCurrency(trade, Items.IRON_NUGGET);
        assertCount(trade, 0, 6, 8);
        assertItems(collector.apply(UTILS, single), List.of(Items.GOLD_NUGGET), List.of(Items.IRON_NUGGET));

        ItemListing choices = (entity, random) -> random == null ? null : offer(new ItemStack(Items.EMERALD),
                new ItemStack(Items.EMERALD), new ItemStack(random.nextBoolean() ? Items.COMPASS : Items.EMERALD));
        ConfiguredItemListing multiple = new ConfiguredItemListing(choices, () -> currency);
        SubTradesNode<?> trades = (SubTradesNode<?>) nodeHandler.apply(UTILS, multiple, TooltipNode.empty());
        equal(2, trades.nodes().size(), "The configured listing retains both fallback trades");
        assertCurrency((ItemsToItemsNode) trades.nodes().get(0), Items.IRON_NUGGET);
        assertCurrency((ItemsToItemsNode) trades.nodes().get(1), Items.COMPASS);
        assertItems(collector.apply(UTILS, multiple), List.of(Items.GOLD_NUGGET), List.of(Items.IRON_NUGGET, Items.COMPASS));
    }

    private static void assertCurrency(ItemsToItemsNode trade, Item result) {
        equal(Items.GOLD_NUGGET, stack(trade, 0).getItem(), "The configured currency replaces the first emerald cost");
        equal(Items.GOLD_NUGGET, stack(trade, 1).getItem(), "The configured currency replaces the second emerald cost");
        equal(result, stack(trade, 2).getItem(), "The configured listing applies the result conversion");
    }

    private static MerchantOffer offer(ItemStack costA, ItemStack costB, ItemStack result) {
        return new MerchantOffer(costA, costB, result, 7, 3, 0.2F);
    }

    private static <T extends IDataNode> T requireNode(Class<T> type, ItemListing listing) {
        IDataNode node = AliTradeFallback.getItemListing(UTILS, listing, TooltipNode.empty());
        if (!type.isInstance(node)) {
            throw new AssertionError("Expected " + type.getSimpleName() + ", got " + node.getClass().getSimpleName());
        }
        return type.cast(node);
    }

    private static Pair<List<Item>, List<Item>> collect(ItemListing listing) {
        return AliTradeFallback.collectItems(UTILS, listing);
    }

    private static void assertItems(Pair<List<Item>, List<Item>> items, List<Item> inputs, List<Item> outputs) {
        equal(inputs, items.getA(), "Collected inputs");
        equal(outputs, items.getB(), "Collected outputs");
    }

    private static void assertCount(ItemsToItemsNode node, int slot, int min, int max) {
        RangeValue range = ((ItemNode) node.nodes().get(slot)).getCount();
        equal((float) min, range.min(), "Minimum for slot " + slot);
        equal((float) max, range.max(), "Maximum for slot " + slot);
    }

    private static ItemStack stack(ItemsToItemsNode trade, int slot) {
        return ((ItemNode) trade.nodes().get(slot)).getModifiedItem().left().orElseThrow();
    }

    private static void equal(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }

    private static class EmbeddedOfferBase implements ItemListing {
        private final MerchantOffer embedded = offer(new ItemStack(Items.EMERALD, 9), new ItemStack(Items.COMPASS),
                new ItemStack(Items.MAP));

        @Override
        public MerchantOffer getOffer(Entity entity, RandomSource random) {
            return null;
        }
    }

    private static final class EmbeddedOfferListing extends EmbeddedOfferBase {
        private static final MerchantOffer DECOY = offer(new ItemStack(Items.WHEAT), ItemStack.EMPTY, new ItemStack(Items.BREAD));
        private final MerchantOffer unset = null;
    }

    private static final class AmbiguousOfferListing extends EmbeddedOfferBase {
        private final MerchantOffer second = offer(new ItemStack(Items.EMERALD), ItemStack.EMPTY, new ItemStack(Items.PAPER));
    }

    // ALI's tooltip builders use the server registry's palette, even for empty tooltips.
    private static final class TestPluginManager extends CorePluginManager<ICommonRegistry, IServerRegistry,
            AliCommonRegistry, AliClientRegistry, TooltipRegistry, IClientRegistry, IPlugin> {
        private TestPluginManager() {
            serverRegistry = new TooltipRegistry();
        }

        @Override
        protected List<IPlugin> getPlugins() {
            return List.of();
        }

        @Override
        protected AliCommonRegistry createCommonRegistry() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected AliClientRegistry createClientRegistry(AliCommonRegistry registry) {
            throw new UnsupportedOperationException();
        }

        @Override
        protected TooltipRegistry createServerRegistry(AliCommonRegistry registry, ServerLevel level) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class TooltipRegistry extends CoreServerRegistry<AliConfig, AliCommonRegistry, IServerUtils> {
        private TooltipRegistry() {
            super(null, null);
        }

        @Override
        public <T> TooltipBuilder getValueTooltip(IServerUtils utils, T value) {
            return TooltipBuilder.value(value);
        }
    }
}
