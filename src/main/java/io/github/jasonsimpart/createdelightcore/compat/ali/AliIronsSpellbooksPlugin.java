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
import com.yanny.ali.language.Lang;
import com.yanny.ali.plugin.common.nodes.EmptyNode;
import com.yanny.ali.plugin.server.ItemCollectorUtils;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.Scroll;
import io.redspace.ironsspellbooks.loot.SpellFilter;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import oshi.util.tuples.Pair;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.items;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.itemsTrade;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.registerListing;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.subTrades;

@AliEntrypoint
public final class AliIronsSpellbooksPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "irons_spellbooks";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    private static final class Listings {
        private static final String WANDERING_TRADE = "io.redspace.ironsspellbooks.player.AdditionalWanderingTrades$";
        private static final String BIBLE_TRADE = "io.redspace.ironsspellbooks.entity.mobs.wizards.priest.PriestEntity$BibleTrade";
        private static final ResourceLocation BASIC_CURIOS = new ResourceLocation("irons_spellbooks", "magic_items/basic_curios");
        private static final ResourceLocation SCROLL_POUCH = new ResourceLocation("irons_spellbooks", "magic_items/scroll_pouch");
        private static final AliTradeUtils.Terms RARE_TRADE_TERMS = new AliTradeUtils.Terms(1, 5, 0.5F);

        private static void register(IServerRegistry registry) {
            registerListing(registry, WANDERING_TRADE + "RandomCurioTrade", Listings::curioTrade, Listings::curioItems);
            registerListing(registry, WANDERING_TRADE + "ScrollPouchTrade", Listings::pouchTrade, Listings::pouchItems);
            registerListing(registry, WANDERING_TRADE + "RandomScrollTrade", Listings::scrollTrade, Listings::scrollItems);
            registerListing(registry, BIBLE_TRADE, Listings::bibleTrade, (utils, trade) -> new Pair<>(
                    List.of(ItemRegistry.TRANSLATED_ARCHEVOKER_LOGBOOK.get()), List.of(ItemRegistry.VILLAGER_SPELL_BOOK.get())));
        }

        private static IDataNode curioTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
            List<Item> curios = lootItems(utils, BASIC_CURIOS);
            if (curios.isEmpty()) {
                return new EmptyNode(1, tooltip);
            }
            List<IDataNode> choices = curios.stream().<IDataNode>map(item -> itemsTrade(utils,
                    new ItemStack(Items.EMERALD, 64), ItemStack.EMPTY, new ItemStack(item), RARE_TRADE_TERMS, TooltipNode.empty()))
                    .toList();
            return subTrades(utils, choices, tooltip);
        }

        private static Pair<List<Item>, List<Item>> curioItems(IServerUtils utils, ItemListing trade) {
            List<Item> curios = lootItems(utils, BASIC_CURIOS);
            return new Pair<>(curios.isEmpty() ? List.of() : List.of(Items.EMERALD), curios);
        }

        private static IDataNode pouchTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
            PouchLoot loot = pouchLoot(utils);
            if (loot.items().isEmpty()) {
                return new EmptyNode(1, tooltip);
            }
            ItemStack bundle = new ItemStack(Items.BUNDLE).setHoverName(Component.translatable("item.irons_spellbooks.scroll_pouch"));
            TooltipNode contents = TooltipBuilder.array(builder -> loot.items().forEach(item ->
                    builder.add(TooltipBuilder.component(item.getDescription())))).build();
            return itemsTrade(utils, new ItemStack(Items.EMERALD), loot.price(), ItemStack.EMPTY, Either.left(bundle),
                    new RangeValue(1), contents, RARE_TRADE_TERMS, tooltip);
        }

        private static Pair<List<Item>, List<Item>> pouchItems(IServerUtils utils, ItemListing trade) {
            PouchLoot loot = pouchLoot(utils);
            if (loot.items().isEmpty()) {
                return new Pair<>(List.of(), List.of());
            }
            Set<Item> outputs = new LinkedHashSet<>();
            outputs.add(Items.BUNDLE);
            outputs.addAll(loot.items());
            return new Pair<>(List.of(Items.EMERALD), List.copyOf(outputs));
        }

        private static PouchLoot pouchLoot(IServerUtils utils) {
            // The pouch's randomize_spell function uses the default loot filter and quality 0..1.
            IntSummaryStatistics scrollWeight = new SpellFilter().getApplicableSpells().stream()
                    .filter(spell -> spell != SpellRegistry.none())
                    .flatMapToInt(spell -> IntStream.rangeClosed(1, spell.getMaxLevel())
                            .map(level -> 1 + spell.getRarity(level).getValue()))
                    .summaryStatistics();
            Set<Item> contents = new LinkedHashSet<>();
            int minWeight = 0;
            int maxWeight = 0;
            for (LootPool pool : utils.getLootPools(lootTable(utils, SCROLL_POUCH))) {
                List<Item> poolItems = ItemCollectorUtils.collectLootPool(utils, pool).stream()
                        .filter(item -> item != Items.AIR).toList();
                if (scrollWeight.getCount() == 0) {
                    poolItems = poolItems.stream().filter(item -> !(item instanceof Scroll)).toList();
                }
                contents.addAll(poolItems);
                if (poolItems.stream().anyMatch(Scroll.class::isInstance)) {
                    RangeValue rolls = utils.convertNumber(utils, pool.getRolls());
                    if (poolItems.stream().allMatch(Scroll.class::isInstance)) {
                        minWeight += (int) rolls.min() * scrollWeight.getMin();
                    }
                    maxWeight += (int) rolls.max() * scrollWeight.getMax();
                }
            }
            // Each generated scroll adds 4 * (rarity + 1) to an inclusive roll of 8..16.
            return new PouchLoot(List.copyOf(contents), new RangeValue(4 * minWeight + 8, 4 * maxWeight + 16));
        }

        private static List<Item> lootItems(IServerUtils utils, ResourceLocation id) {
            return ItemCollectorUtils.collectLootTable(utils, lootTable(utils, id)).stream()
                    .filter(item -> item != Items.AIR).distinct().toList();
        }

        private static LootTable lootTable(IServerUtils utils, ResourceLocation id) {
            LootTable table = utils.getLootTable(id);
            return table != null ? table : utils.getServerLevel().getServer().getLootData().getLootTable(id);
        }

        private static IDataNode scrollTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
            List<ScrollChoice> spells = scrollChoices(trade);
            if (spells.isEmpty()) {
                return new EmptyNode(1, tooltip);
            }
            ItemStack price = readField(trade, "price");
            ItemStack price2 = readField(trade, "price2");
            ItemStack forSale = readField(trade, "forSale");
            AliTradeUtils.Terms terms = new AliTradeUtils.Terms(readField(trade, "maxTrades"), readField(trade, "xp"),
                    readField(trade, "priceMult"));
            if (spells.size() == 1) {
                return spells.get(0).node(utils, price, price2, forSale, terms, tooltip);
            }
            List<IDataNode> choices = spells.stream()
                    .map(spell -> spell.node(utils, price, price2, forSale, terms, TooltipNode.empty())).toList();
            return subTrades(utils, choices, tooltip);
        }

        private static Pair<List<Item>, List<Item>> scrollItems(IServerUtils utils, ItemListing trade) {
            if (scrollChoices(trade).isEmpty()) {
                return new Pair<>(List.of(), List.of());
            }
            return new Pair<>(items(readField(trade, "price"), readField(trade, "price2")),
                    items(AliTradeUtils.<ItemStack>readField(trade, "forSale")));
        }

        private static List<ScrollChoice> scrollChoices(ItemListing trade) {
            SpellFilter filter = readField(trade, "spellFilter");
            float minQuality = readField(trade, "minQuality");
            float maxQuality = readField(trade, "maxQuality");
            List<ScrollChoice> choices = new ArrayList<>();
            for (AbstractSpell spell : filter.getApplicableSpells().stream().distinct().toList()) {
                if (spell == SpellRegistry.none()) {
                    continue;
                }
                int maxSpellLevel = spell.getMaxLevel();
                int minLevel = 1 + (int) (maxSpellLevel * minQuality);
                int maxLevel = 1 + (int) ((maxSpellLevel - 1) * maxQuality);
                if (minLevel <= maxLevel) {
                    choices.add(new ScrollChoice(spell, minLevel, maxLevel));
                }
            }
            return choices;
        }

        private static IDataNode bibleTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
            return itemsTrade(utils, new ItemStack(ItemRegistry.TRANSLATED_ARCHEVOKER_LOGBOOK.get()), ItemStack.EMPTY,
                    new ItemStack(ItemRegistry.VILLAGER_SPELL_BOOK.get()), RARE_TRADE_TERMS, tooltip);
        }

        private record PouchLoot(List<Item> items, RangeValue price) {
        }

        private record ScrollChoice(AbstractSpell spell, int minLevel, int maxLevel) {
            private IDataNode node(IServerUtils utils, ItemStack price, ItemStack price2, ItemStack forSale,
                    AliTradeUtils.Terms terms, TooltipNode tooltip) {
                IntSummaryStatistics costs = IntStream.rangeClosed(minLevel, maxLevel)
                        .map(level -> 5 * spell.getRarity(level).getValue() + level).summaryStatistics();
                RangeValue emeralds = new RangeValue(costs.getMin() + 4, costs.getMax() + 7);
                ItemStack scroll = forSale.copy();
                ISpellContainer.createScrollContainer(spell, minLevel, scroll);
                TooltipNode levels = utils.getValueTooltip(utils, UniformGenerator.between(minLevel, maxLevel))
                        .build(Lang.Value.LEVELS);
                return itemsTrade(utils, price.copy(), emeralds, price2.copy(), Either.left(scroll),
                        new RangeValue(scroll.getCount()), levels, terms, tooltip);
            }
        }
    }
}
