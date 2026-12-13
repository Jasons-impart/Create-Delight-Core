package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.logging.LogUtils;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeUtils.readField;

@AliEntrypoint
public final class AliIntegratedApiPlugin implements IPlugin {
    private static final String MAP_LISTING = "com.craisinlord.integrated_api.misc.maptrades.StructureSpecificMaps$TreasureMapForEmeralds";

    @Override
    public String getModId() {
        return "integrated_api";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        try {
            Class<? extends VillagerTrades.ItemListing> listing = Class.forName(MAP_LISTING).asSubclass(VillagerTrades.ItemListing.class);
            registry.registerItemListing(listing, AliIntegratedApiPlugin::mapTrade);
            registry.registerItemListingCollector(listing, (utils, trade) -> AliTradeUtils.mapItems());
        } catch (ClassNotFoundException e) {
            LogUtils.getLogger().warn("ALI could not find the Integrated API map trade class {}", MAP_LISTING);
        }
    }

    private static ItemsToItemsNode mapTrade(IServerUtils utils, VillagerTrades.ItemListing trade, TooltipNode tooltip) {
        int emeraldCost = readField(trade, "emeraldCost");
        ResourceKey<?> destination = readField(trade, "destination");
        TagKey<?> destinationTag = readField(trade, "destinationTag");
        AliTradeUtils.Terms terms = new AliTradeUtils.Terms(readField(trade, "maxUses"), readField(trade, "villagerXp"), 0.2F);
        return AliTradeUtils.mapTrade(utils, new ItemStack(Items.EMERALD, emeraldCost), new ItemStack(Items.COMPASS),
                readField(trade, "displayName"), destinationTag != null ? destinationTag : destination.location(),
                readField(trade, "destinationType"), terms, tooltip);
    }
}
