package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.yanny.aci.api.RangeValue;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.nodes.MissingNode;
import com.yanny.ali.plugin.common.trades.TradeUtils;
import com.yanny.ali.plugin.server.MissingTooltipUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AliTradeFallback {
    private static final int MAX_SAMPLES = 16;

    private AliTradeFallback() {
    }

    public static IDataNode getItemListing(IServerUtils utils, ItemListing listing, TooltipNode tooltip) {
        try {
            Offers offers = resolve(listing);
            if (offers.offer() != null) {
                return TradeUtils.getNode(utils, offers.offer(), tooltip);
            }
            if (!offers.samples().isEmpty()) {
                return aggregate(utils, offers.samples(), tooltip);
            }
        } catch (Throwable ignored) {
            // Match ALI's isolation for an unregistered listing that cannot be rendered.
        }

        try {
            return new MissingNode(MissingTooltipUtils.getMissingItemListingTooltip(utils, listing).build());
        } catch (Throwable ignored) {
            return new MissingNode(TooltipNode.empty());
        }
    }

    public static Pair<List<Item>, List<Item>> collectItems(IServerUtils utils, ItemListing listing) {
        try {
            Offers offers = resolve(listing);
            if (offers.offer() != null) {
                return TradeUtils.collectItems(utils, offers.offer());
            }

            Set<Item> inputs = new LinkedHashSet<>();
            Set<Item> outputs = new LinkedHashSet<>();
            for (MerchantOffer offer : offers.samples()) {
                inputs.addAll(AliTradeUtils.items(offer.getBaseCostA(), offer.getCostB()));
                outputs.addAll(AliTradeUtils.items(offer.getResult()));
            }
            return new Pair<>(List.copyOf(inputs), List.copyOf(outputs));
        } catch (Throwable ignored) {
            return new Pair<>(List.of(), List.of());
        }
    }

    private static Offers resolve(ItemListing listing) {
        try {
            MerchantOffer offer = listing.getOffer(null, null);
            if (offer != null) {
                return new Offers(offer, List.of());
            }
        } catch (Throwable ignored) {
            // A listing may still work with a RandomSource.
        }

        List<MerchantOffer> samples = sample(listing);
        return new Offers(samples.isEmpty() ? embeddedOffer(listing) : null, samples);
    }

    private static List<MerchantOffer> sample(ItemListing listing) {
        List<MerchantOffer> samples = new ArrayList<>(MAX_SAMPLES);
        try {
            addSample(samples, listing.getOffer(null, new MinRandomSource()));
        } catch (Throwable ignored) {
            return samples;
        }
        try {
            addSample(samples, listing.getOffer(null, new MaxRandomSource()));
            if (samples.size() == 2 && matchesSlots(samples.get(0), samples.get(1))) {
                return List.of(samples.get(0));
            }
        } catch (Throwable ignored) {
            // The remaining seeds may still produce an offer.
        }

        RandomSource seeds = RandomSource.create(0x5EEDL);
        for (int i = 2; i < MAX_SAMPLES; i++) {
            try {
                addSample(samples, listing.getOffer(null, RandomSource.create(seeds.nextLong())));
            } catch (Throwable ignored) {
                // Leave this sample out and continue with the next seed.
            }
        }
        return samples;
    }

    private static void addSample(List<MerchantOffer> samples, @Nullable MerchantOffer offer) {
        if (offer != null) {
            // Some listings reuse their stacks across calls.
            samples.add(new MerchantOffer(offer.getBaseCostA().copy(), offer.getCostB().copy(),
                    offer.getResult().copy(), offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier()));
        }
    }

    private static boolean matchesSlots(MerchantOffer first, MerchantOffer second) {
        return ItemStack.matches(first.getBaseCostA(), second.getBaseCostA())
                && ItemStack.matches(first.getCostB(), second.getCostB())
                && ItemStack.matches(first.getResult(), second.getResult());
    }

    @Nullable
    private static MerchantOffer embeddedOffer(ItemListing listing) {
        MerchantOffer offer = null;
        try {
            for (Class<?> type = listing.getClass(); type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || !MerchantOffer.class.isAssignableFrom(field.getType())) {
                        continue;
                    }
                    if (!field.trySetAccessible()) {
                        return null;
                    }
                    MerchantOffer candidate = (MerchantOffer) field.get(listing);
                    if (candidate != null) {
                        if (offer != null) {
                            return null;
                        }
                        offer = candidate;
                    }
                }
            }
        } catch (Throwable ignored) {
            return null;
        }
        return offer;
    }

    private static IDataNode aggregate(IServerUtils utils, List<MerchantOffer> samples, TooltipNode tooltip) {
        Map<TradeKey, TradeRange> groups = new LinkedHashMap<>();
        for (MerchantOffer offer : samples) {
            TradeKey key = new TradeKey(new ItemKey(offer.getBaseCostA()), new ItemKey(offer.getCostB()),
                    new ItemKey(offer.getResult()));
            groups.computeIfAbsent(key, ignored -> new TradeRange(offer)).include(offer);
        }
        if (groups.size() == 1) {
            return groups.values().iterator().next().node(utils, tooltip);
        }
        List<IDataNode> trades = new ArrayList<>(groups.size());
        for (TradeRange trade : groups.values()) {
            trades.add(trade.node(utils, TooltipNode.empty()));
        }
        return AliTradeUtils.subTrades(utils, trades, tooltip);
    }

    private record Offers(@Nullable MerchantOffer offer, List<MerchantOffer> samples) {
    }

    private record ItemKey(Item item, @Nullable CompoundTag tag) {
        private ItemKey(ItemStack stack) {
            this(stack.getItem(), stack.getTag());
        }
    }

    private record TradeKey(ItemKey costA, ItemKey costB, ItemKey result) {
    }

    private static final class TradeRange {
        private final StackRange costA;
        private final StackRange costB;
        private final StackRange result;
        private final AliTradeUtils.Terms terms;

        private TradeRange(MerchantOffer offer) {
            costA = new StackRange(offer.getBaseCostA());
            costB = new StackRange(offer.getCostB());
            result = new StackRange(offer.getResult());
            terms = new AliTradeUtils.Terms(offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier());
        }

        private void include(MerchantOffer offer) {
            costA.include(offer.getBaseCostA());
            costB.include(offer.getCostB());
            result.include(offer.getResult());
        }

        private IDataNode node(IServerUtils utils, TooltipNode tooltip) {
            return AliTradeUtils.itemsTrade(utils, costA.stack, costA.count(), costB.stack, costB.count(),
                    result.stack, result.count(), terms, tooltip);
        }
    }

    private static final class StackRange {
        private final ItemStack stack;
        private int minCount;
        private int maxCount;

        private StackRange(ItemStack stack) {
            this.stack = stack;
            minCount = maxCount = stack.getCount();
        }

        private void include(ItemStack sample) {
            minCount = Math.min(minCount, sample.getCount());
            maxCount = Math.max(maxCount, sample.getCount());
        }

        private RangeValue count() {
            return new RangeValue(minCount, maxCount);
        }
    }

    static final class MinRandomSource extends ExtremeRandomSource {
        MinRandomSource() {
            super(false);
        }
    }

    static final class MaxRandomSource extends ExtremeRandomSource {
        MaxRandomSource() {
            super(true);
        }
    }

    private abstract static class ExtremeRandomSource implements RandomSource, PositionalRandomFactory {
        private final boolean maximum;

        private ExtremeRandomSource(boolean maximum) {
            this.maximum = maximum;
        }

        @Override
        public RandomSource fork() {
            return this;
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            return this;
        }

        @Override
        public RandomSource fromHashOf(String seed) {
            return this;
        }

        @Override
        public RandomSource at(int x, int y, int z) {
            return this;
        }

        @Override
        public void parityConfigString(StringBuilder builder) {
            builder.append(getClass().getSimpleName());
        }

        @Override
        public void setSeed(long seed) {
            // Stateless probe.
        }

        @Override
        public int nextInt() {
            return maximum ? Integer.MAX_VALUE : 0;
        }

        @Override
        public int nextInt(int bound) {
            return maximum ? Math.max(0, bound - 1) : 0;
        }

        @Override
        public long nextLong() {
            return maximum ? Long.MAX_VALUE : 0L;
        }

        @Override
        public boolean nextBoolean() {
            return maximum;
        }

        @Override
        public float nextFloat() {
            return maximum ? 0.999999F : 0.0F;
        }

        @Override
        public double nextDouble() {
            return maximum ? 0.999999D : 0.0D;
        }

        @Override
        public double nextGaussian() {
            return maximum ? 1.0D : -1.0D;
        }
    }
}
