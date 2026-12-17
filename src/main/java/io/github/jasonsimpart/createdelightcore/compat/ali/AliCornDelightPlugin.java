package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.yanny.aci.api.RangeValue;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import oshi.util.tuples.Pair;

import java.util.List;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.items;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.itemsTrade;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.registerListing;

@AliEntrypoint
public final class AliCornDelightPlugin implements IPlugin {
    private static final String LISTING_PACKAGE = "cn.mcmod.corn_delight.villager.";

    @Override
    public String getModId() {
        return "corn_delight";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        registerListing(registry, LISTING_PACKAGE + "RandomPriceOrderItemListing", AliCornDelightPlugin::orderTrade,
                (utils, trade) -> new Pair<>(List.of(Items.EMERALD), items(tradeItem(trade))));
        registerListing(registry, LISTING_PACKAGE + "RandomPriceSellItemListing", AliCornDelightPlugin::sellTrade,
                (utils, trade) -> new Pair<>(items(tradeItem(trade)), List.of(Items.EMERALD)));
    }

    private static IDataNode orderTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
        int basePrice = readField(trade, "baseEmeraldCost");
        RangeValue price = new RangeValue(Math.min(basePrice + 5, 64), Math.min(basePrice + 19, 64));
        return itemsTrade(utils, new ItemStack(Items.EMERALD), price, ItemStack.EMPTY, new RangeValue(0),
                tradeItem(trade).copy(), itemCount(trade), terms(trade), tooltip);
    }

    private static IDataNode sellTrade(IServerUtils utils, ItemListing trade, TooltipNode tooltip) {
        int basePrice = readField(trade, "baseEmeraldCost");
        ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(basePrice, 64));
        return itemsTrade(utils, tradeItem(trade).copy(), itemCount(trade), ItemStack.EMPTY, new RangeValue(0),
                emeralds, new RangeValue(emeralds.getCount()), terms(trade), tooltip);
    }

    private static ItemStack tradeItem(ItemListing trade) {
        return readField(trade, "itemStack");
    }

    private static RangeValue itemCount(ItemListing trade) {
        int minCount = readField(trade, "minCount");
        int maxCount = readField(trade, "maxCount");
        return new RangeValue(Math.min(minCount, 64), Math.min(maxCount, 64));
    }

    private static AliTradeUtils.Terms terms(ItemListing trade) {
        return new AliTradeUtils.Terms(readField(trade, "maxUses"), readField(trade, "villagerXp"), readField(trade, "priceMultiplier"));
    }
}
