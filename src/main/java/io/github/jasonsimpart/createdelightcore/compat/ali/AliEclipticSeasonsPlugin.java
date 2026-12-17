package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.teamtea.eclipticseasons.api.data.quest.SeasonQuest.SeasonTrade;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.trades.ItemsToItemsNode;
import com.yanny.ali.plugin.common.trades.TradeUtils;
import net.minecraft.network.chat.Component;

@AliEntrypoint
public final class AliEclipticSeasonsPlugin implements IPlugin {
    @Override
    public String getModId() {
        return "eclipticseasons";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        Listings.register(registry);
    }

    private static final class Listings {
        private static void register(IServerRegistry registry) {
            registry.registerItemListing(SeasonTrade.class, Listings::tradeNode);
            registry.registerItemListingCollector(SeasonTrade.class, (utils, trade) -> TradeUtils.collectItems(utils, trade.value()));
        }

        private static ItemsToItemsNode tradeNode(IServerUtils utils, SeasonTrade trade, TooltipNode tooltip) {
            Component terms = trade.start().getTranslation().append(" ~ ").append(trade.end().getTranslation());
            TooltipNode combined = TooltipBuilder.array(builder -> builder
                    .add(tooltip).add(TooltipBuilder.component(terms))).build();
            return TradeUtils.getNode(utils, trade.value(), combined);
        }
    }
}
