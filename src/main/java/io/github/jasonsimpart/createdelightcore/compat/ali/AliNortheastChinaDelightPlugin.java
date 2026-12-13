package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.gunmu.northeast_china_delight.ModMapDecorations;
import com.gunmu.northeast_china_delight.villager.YardMapForEmeralds;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;
import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readStaticField;

@AliEntrypoint
public final class AliNortheastChinaDelightPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "northeast_china_delight";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    private static final class Listings {
        private static void register(IServerRegistry registry) {
            registry.registerItemListing(YardMapForEmeralds.class, Listings::mapTrade);
            registry.registerItemListingCollector(YardMapForEmeralds.class, (utils, trade) -> AliTradeUtils.mapItems());
        }

        private static ItemsToItemsNode mapTrade(IServerUtils utils, YardMapForEmeralds trade, TooltipNode tooltip) {
            int emeraldCost = readField(trade, "emeraldCost");
            AliTradeUtils.Terms terms = new AliTradeUtils.Terms(readField(trade, "maxUses"), readField(trade, "villagerXp"), 0.2F);
            return AliTradeUtils.mapTrade(utils, new ItemStack(Items.EMERALD, emeraldCost), new ItemStack(Items.COMPASS),
                    readStaticField(YardMapForEmeralds.class, "DISPLAY_NAME"), readStaticField(YardMapForEmeralds.class, "DESTINATION"),
                    ModMapDecorations.DONGBEI_YARD, terms, tooltip);
        }
    }
}
