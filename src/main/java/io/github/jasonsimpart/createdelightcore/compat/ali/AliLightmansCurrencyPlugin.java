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
import com.yanny.ali.api.ListNode;
import com.yanny.ali.language.Lang;
import com.yanny.ali.plugin.common.nodes.EmptyNode;
import com.yanny.ali.plugin.common.nodes.ItemNode;
import com.yanny.ali.plugin.common.nodes.MissingNode;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.SubTradesNode;
import com.yanny.ali.plugin.mods.PluginUtils;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.EnchantedBookForCoinsTrade;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.EnchantedItemForCoinsTrade;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.ItemsForMapTrade;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.RandomTrade;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.SimpleTrade;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.configured.ConfiguredItemListing;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.mods.VillagerTradeMod;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.registries.ForgeRegistries;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.items;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.itemsTrade;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.mapTrade;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;

@AliEntrypoint
public final class AliLightmansCurrencyPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "lightmanscurrency";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    // ALI instantiates the entry point before checking whether Lightman's Currency is loaded.
    static final class Listings {
        private static final int MIN_ENCHANT_LEVEL = 5;
        private static final int MAX_ENCHANT_LEVEL = 19;

        private static void register(IServerRegistry registry) {
            registry.registerItemListing(ConfiguredItemListing.class, Listings::configuredTrade);
            registry.registerItemListingCollector(ConfiguredItemListing.class, Listings::configuredItems);
            registry.registerItemListing(EnchantedBookForCoinsTrade.class, Listings::enchantedBookTrade);
            registry.registerItemListingCollector(EnchantedBookForCoinsTrade.class, (utils, trade) ->
                    new Pair<>(List.of(readField(trade, "baseCoin"), Items.BOOK), List.of(Items.ENCHANTED_BOOK)));
            registry.registerItemListing(EnchantedItemForCoinsTrade.class, Listings::enchantedItemTrade);
            registry.registerItemListingCollector(EnchantedItemForCoinsTrade.class, (utils, trade) ->
                    new Pair<>(List.of(AliTradeUtils.<Item>readField(trade, "baseCoin")),
                            List.of(AliTradeUtils.<Item>readField(trade, "sellItem"))));
            registry.registerItemListing(ItemsForMapTrade.class, Listings::coinMapTrade);
            registry.registerItemListingCollector(ItemsForMapTrade.class, (utils, trade) ->
                    new Pair<>(items(readField(trade, "price1"), readField(trade, "price2")), List.of(Items.MAP)));
            registry.registerItemListing(RandomTrade.class, Listings::randomTrade);
            registry.registerItemListingCollector(RandomTrade.class, Listings::randomItems);
            registry.registerItemListing(SimpleTrade.class, Listings::simpleTrade);
            registry.registerItemListingCollector(SimpleTrade.class, (utils, trade) ->
                    new Pair<>(items(readField(trade, "price"), readField(trade, "price2")),
                            items(AliTradeUtils.<ItemStack>readField(trade, "forSale"))));
        }

        private static IDataNode configuredTrade(IServerUtils utils, ConfiguredItemListing trade, TooltipNode tooltip) {
            VillagerTrades.ItemListing source = readField(trade, "tradeSource");
            IDataNode node = utils.getItemListing(utils, source, tooltip);
            if (!(node instanceof MissingNode)) {
                VillagerTradeMod mod = tradeMod(trade);
                if (mod != null) {
                    replaceEmeraldNodes(node, stack -> mod.modifyCost(null, stack), stack -> mod.modifyResult(null, stack));
                }
            }
            return node;
        }

        private static Pair<List<Item>, List<Item>> configuredItems(IServerUtils utils, ConfiguredItemListing trade) {
            VillagerTrades.ItemListing source = readField(trade, "tradeSource");
            Pair<List<Item>, List<Item>> collected = utils.collectItems(utils, source);
            VillagerTradeMod mod = tradeMod(trade);
            if (mod == null) {
                return collected;
            }
            return new Pair<>(replaceEmeraldItems(collected.getA(), stack -> mod.modifyCost(null, stack)),
                    replaceEmeraldItems(collected.getB(), stack -> mod.modifyResult(null, stack)));
        }

        @Nullable
        private static VillagerTradeMod tradeMod(ConfiguredItemListing trade) {
            Supplier<VillagerTradeMod> supplier = readField(trade, "modSupplier");
            return supplier != null ? supplier.get() : null;
        }

        private static void replaceEmeraldNodes(IDataNode node, UnaryOperator<ItemStack> modifyCost,
                UnaryOperator<ItemStack> modifyResult) {
            if (node instanceof ItemsToItemsNode trade) {
                // ALI 1.12 orders these children as cost A, cost B and result.
                List<IDataNode> slots = trade.nodes();
                slots.set(0, replaceEmeraldSlot(slots.get(0), modifyCost));
                slots.set(1, replaceEmeraldSlot(slots.get(1), modifyCost));
                slots.set(2, replaceEmeraldSlot(slots.get(2), modifyResult));
            } else if (node instanceof ListNode trades) {
                trades.nodes().forEach(child -> replaceEmeraldNodes(child, modifyCost, modifyResult));
            }
        }

        private static IDataNode replaceEmeraldSlot(IDataNode slot, UnaryOperator<ItemStack> modify) {
            if (slot instanceof ItemNode item) {
                ItemStack original = item.getModifiedItem().left().orElse(ItemStack.EMPTY);
                if (original.is(Items.EMERALD)) {
                    ItemStack updated = modify.apply(original);
                    if (!ItemStack.matches(original, updated)) {
                        return new ItemNode(item.getChance(), item.getCount(), updated, item.getTooltip(),
                                item.getFunctions(), item.getConditions());
                    }
                }
            }
            return slot;
        }

        private static List<Item> replaceEmeraldItems(List<Item> items, UnaryOperator<ItemStack> modify) {
            return items.stream().map(item -> item == Items.EMERALD
                    ? modify.apply(new ItemStack(Items.EMERALD)).getItem() : item).toList();
        }

        private static ItemsToItemsNode enchantedBookTrade(IServerUtils utils, EnchantedBookForCoinsTrade trade,
                TooltipNode tooltip) {
            Item coin = readField(trade, "baseCoin");
            int baseCount = readField(trade, "baseCoinCount");
            int maxPriceFactor = ForgeRegistries.ENCHANTMENTS.getValues().stream().filter(Enchantment::isTradeable)
                    .mapToInt(enchantment -> {
                        // LC rolls 0..(4 + 10 * level), adds 1 + level and doubles treasure prices.
                        int factor = 5 + 11 * Math.max(1, enchantment.getMaxLevel());
                        return enchantment.isTreasureOnly() ? 2 * factor : factor;
                    }).max().orElse(2);
            RangeValue price = new RangeValue(2F * baseCount, (float) maxPriceFactor * baseCount);
            TooltipNode randomEnchantment = TooltipBuilder.keyOnly(Lang.Functions.ENCHANT_RANDOMLY).build();
            return itemsTrade(utils, new ItemStack(coin), price, new ItemStack(Items.BOOK),
                    Either.left(new ItemStack(Items.ENCHANTED_BOOK)), new RangeValue(1), randomEnchantment,
                    terms(trade), tooltip);
        }

        private static ItemsToItemsNode enchantedItemTrade(IServerUtils utils, EnchantedItemForCoinsTrade trade,
                TooltipNode tooltip) {
            Item coin = readField(trade, "baseCoin");
            Item sale = readField(trade, "sellItem");
            int baseCount = readField(trade, "baseCoinCount");
            double modifier = readField(trade, "basePriceModifier");
            // LC truncates the enchantment surcharge in core units before splitting the two payment stacks.
            // Leaving 11.25..14.75 in RangeValue would make ALI round the upper bound up to 15.
            ChainData chain = CoinAPI.getApi().ChainDataOfCoin(coin);
            long unit = chain == null ? 0 : chain.getCoreValue(coin);
            Item lowest = chain == null ? null : chain.getCoreChain().stream()
                    .filter(entry -> entry.getCoreValue() == 1).map(entry -> entry.getCoin()).findFirst().orElse(null);
            RangeValue price;
            if (unit > 0 && lowest != null) {
                price = enchantedPrice(chain, unit, baseCount, modifier);
                coin = lowest;
            } else {
                price = new RangeValue((float) (baseCount + MIN_ENCHANT_LEVEL * modifier),
                        (float) (baseCount + MAX_ENCHANT_LEVEL * modifier));
            }
            TooltipNode enchantment = TooltipBuilder.branch(builder -> builder
                    .add(utils.getValueTooltip(utils, UniformGenerator.between(MIN_ENCHANT_LEVEL, MAX_ENCHANT_LEVEL)).build(Lang.Value.LEVELS))
                    .add(utils.getValueTooltip(utils, false).build(Lang.Value.TREASURE))).build(Lang.Functions.ENCHANT_WITH_LEVELS);
            return itemsTrade(utils, new ItemStack(coin), price, ItemStack.EMPTY, Either.left(new ItemStack(sale)),
                    new RangeValue(1), enchantment, terms(trade), tooltip);
        }

        static RangeValue enchantedPrice(ChainData chain, long unit, int count, double modifier) {
            return new RangeValue(enchantedCost(chain, unit, count, modifier, MIN_ENCHANT_LEVEL),
                    enchantedCost(chain, unit, count, modifier, MAX_ENCHANT_LEVEL));
        }

        private static long enchantedCost(ChainData chain, long unit, int count, double modifier, int level) {
            long total = unit * count + (long) (unit * level * modifier);
            if (!(CoinValue.fromNumber(chain, total) instanceof CoinValue value)) {
                return 0;
            }
            // EnchantedItemForCoinsTrade.getOffer only passes stacks 0 and 1 to MerchantOffer.
            return value.getAsSeperatedItemList().stream().limit(2)
                    .mapToLong(stack -> chain.getCoreValue(stack) * stack.getCount()).sum();
        }

        private static ItemsToItemsNode coinMapTrade(IServerUtils utils, ItemsForMapTrade trade, TooltipNode tooltip) {
            return mapTrade(utils, readField(trade, "price1"), readField(trade, "price2"), readField(trade, "displayName"),
                    readField(trade, "destination"), readField(trade, "mapDecorationType"), terms(trade), tooltip);
        }

        private static IDataNode randomTrade(IServerUtils utils, RandomTrade trade, TooltipNode tooltip) {
            ItemStack costA = readField(trade, "price1");
            ItemStack costB = readField(trade, "price2");
            AliTradeUtils.Terms terms = terms(trade);
            List<ItemStack> options = readField(trade, "sellItemOptions");
            if (options != null && !options.isEmpty()) {
                List<IDataNode> choices = options.stream()
                        .<IDataNode>map(stack -> itemsTrade(utils, costA, costB, stack, terms, tooltip)).toList();
                return new SubTradesNode<>(utils, choices, tooltip) {
                    @Override
                    public List<IDataNode> getSubTrades(IServerUtils utils, List<IDataNode> choices) {
                        return choices;
                    }
                };
            }
            TagKey<Item> tag = readField(trade, "sellItemTag");
            if (options == null && tag != null) {
                return itemsTrade(utils, costA, new RangeValue(costA.getCount()), costB, Either.right(tag),
                        new RangeValue(1), TooltipNode.empty(), terms, tooltip);
            }
            return new EmptyNode(1, tooltip);
        }

        private static Pair<List<Item>, List<Item>> randomItems(IServerUtils utils, RandomTrade trade) {
            List<ItemStack> options = readField(trade, "sellItemOptions");
            TagKey<Item> tag = readField(trade, "sellItemTag");
            List<Item> results = options != null ? items(options.toArray(ItemStack[]::new))
                    : tag != null ? PluginUtils.getItems(utils, tag) : List.of();
            return new Pair<>(items(readField(trade, "price1"), readField(trade, "price2")), results);
        }

        private static ItemsToItemsNode simpleTrade(IServerUtils utils, SimpleTrade trade, TooltipNode tooltip) {
            return itemsTrade(utils, readField(trade, "price"), readField(trade, "price2"), readField(trade, "forSale"),
                    terms(trade), tooltip);
        }

        private static AliTradeUtils.Terms terms(VillagerTrades.ItemListing trade) {
            return new AliTradeUtils.Terms(readField(trade, "maxTrades"), readField(trade, "xp"), readField(trade, "priceMult"));
        }
    }
}
