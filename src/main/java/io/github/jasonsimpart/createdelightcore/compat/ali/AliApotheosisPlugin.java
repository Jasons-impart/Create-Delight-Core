package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.datafixers.util.Either;
import com.yanny.aci.api.RangeValue;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.nodes.EmptyNode;
import dev.shadowsoffire.apotheosis.adventure.affix.trades.AffixTrade;
import dev.shadowsoffire.apotheosis.adventure.loot.AffixLootEntry;
import dev.shadowsoffire.apotheosis.adventure.loot.AffixLootRegistry;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityClamp;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import oshi.util.tuples.Pair;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;

@AliEntrypoint
public final class AliApotheosisPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "apotheosis";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    // AffixTrade.getOffer needs a nearby player and rolls their luck. Preview the data, never roll an offer.
    private static final class Listings {
        private static final AliTradeUtils.Terms TERMS = new AliTradeUtils.Terms(1, 100, 1F);

        static void register(IServerRegistry registry) {
            registry.registerItemListing(AffixTrade.class, Listings::trade);
            registry.registerItemListingCollector(AffixTrade.class, (utils, trade) -> new Pair<>(
                    AliTradeUtils.items(readField(trade, "price"), readField(trade, "price2")),
                    entries(trade).map(entry -> entry.getStack().getItem()).distinct().toList()));
        }

        private static Stream<AffixLootEntry> entries(AffixTrade trade) {
            List<DynamicHolder<AffixLootEntry>> entries = readField(trade, "entries");
            // An unrestricted listing can draw from the entire registry across dimensions and stages.
            Stream<AffixLootEntry> choices = entries.isEmpty() ? AffixLootRegistry.INSTANCE.getValues().stream()
                    : entries.stream().map(DynamicHolder::getOptional).flatMap(Optional::stream);
            return choices.filter(entry -> !entry.getStack().isEmpty());
        }

        private static IDataNode trade(IServerUtils utils, AffixTrade trade, TooltipNode tooltip) {
            ItemStack first = readField(trade, "price");
            ItemStack second = readField(trade, "price2");
            RarityClamp rarities = readField(trade, "rarities");
            List<IDataNode> choices = entries(trade).<IDataNode>map(entry -> {
                ItemStack item = entry.getStack().copy();
                RarityClamp limits = rarities == RarityClamp.UNCLAMPED ? entry : rarities;
                return AliTradeUtils.itemsTrade(utils, first, new RangeValue(first.getCount()), second,
                        Either.left(item), new RangeValue(item.getCount()), affixes(limits), TERMS, TooltipNode.empty());
            }).toList();
            return choices.isEmpty() ? new EmptyNode(1, tooltip) : AliTradeUtils.subTrades(utils, choices, tooltip);
        }

        private static TooltipNode affixes(RarityClamp limits) {
            LootRarity min = limits.getMinRarity();
            LootRarity max = limits.getMaxRarity();
            if (min == null && max == null) {
                return TooltipBuilder.component(Component.translatable("reward.apotheosis.random_affix")).build();
            }
            Component lower = (min == null ? RarityRegistry.getMinRarity().get() : min).toComponent();
            Component upper = (max == null ? RarityRegistry.getMaxRarity().get() : max).toComponent();
            Component range = min == max ? lower : Component.translatable("misc.apotheosis.affix_bounds", lower, upper);
            return TooltipBuilder.component(Component.translatable("reward.apotheosis.affix", range)).build();
        }
    }
}
