package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.github.alexmodguy.alexscaves.server.entity.util.VillagerUndergroundCabinMapTrade;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACVanillaMapUtil;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;

@AliEntrypoint
public final class AliAlexsCavesPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "alexscaves";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    private static final class Listings {
        private static void register(IServerRegistry registry) {
            registry.registerItemListing(VillagerUndergroundCabinMapTrade.class, Listings::mapTrade);
            registry.registerItemListingCollector(VillagerUndergroundCabinMapTrade.class, (utils, trade) -> AliTradeUtils.mapItems());
        }

        private static ItemsToItemsNode mapTrade(IServerUtils utils, VillagerUndergroundCabinMapTrade trade, TooltipNode tooltip) {
            int emeraldCost = readField(trade, "emeraldCost");
            AliTradeUtils.Terms terms = new AliTradeUtils.Terms(readField(trade, "maxUses"), readField(trade, "villagerXp"), 0.2F);
            return AliTradeUtils.mapTrade(utils, new ItemStack(Items.EMERALD, emeraldCost), new ItemStack(Items.COMPASS),
                    "item.alexscaves.underground_cabin_explorer_map", ACTagRegistry.ON_UNDERGROUND_CABIN_MAPS,
                    ACVanillaMapUtil.UNDERGROUND_CABIN_MAP_DECORATION, terms, tooltip);
        }
    }
}
