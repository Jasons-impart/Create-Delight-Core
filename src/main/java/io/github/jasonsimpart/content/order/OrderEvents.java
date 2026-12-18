package io.github.jasonsimpart.content.order;

import io.github.jasonsimpart.content.configuration.ConfigurationModuleManager;
import io.github.jasonsimpart.content.cooler.SnowmanCoolerFuelManager;
import io.github.jasonsimpart.content.order.data.OrderDataManager;
import io.github.jasonsimpart.content.order.supply.SupplyCommissionBlockEntity;
import io.github.jasonsimpart.content.order.supply.SupplyCommissionMenu;
import io.github.jasonsimpart.content.order.supply.SupplyCommissionPlayerData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * 1.20.1 {@code eventhandlers.ForgeEventsHandler} 的 1.21.1 版：
 * 供应委托目录发现、活动委托台保护、数据包重载监听器与玩家模块刷新。
 */
public final class OrderEvents {
    private OrderEvents() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(OrderEvents::discoverSupplyCatalogItems);
        NeoForge.EVENT_BUS.addListener(OrderEvents::preventActiveSupplyTableBreak);
        NeoForge.EVENT_BUS.addListener(OrderEvents::addReloadListeners);
        NeoForge.EVENT_BUS.addListener(OrderEvents::refreshModulesOnDatapackSync);
    }

    private static void discoverSupplyCatalogItems(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        List<ResourceLocation> discovered = SupplyCommissionPlayerData.discoverInventorySupplies(player);
        if (discovered.isEmpty()) {
            return;
        }
        if (player.containerMenu instanceof SupplyCommissionMenu menu) {
            menu.refreshCatalogAfterDiscovery(player);
        }
        if (discovered.size() == 1) {
            ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(discovered.get(0)));
            player.displayClientMessage(Component.translatable(
                    "createdelightcore.supply_commission.item_discovered", item.getHoverName()), true);
        } else {
            player.displayClientMessage(Component.translatable(
                    "createdelightcore.supply_commission.items_discovered", discovered.size()), true);
        }
    }

    private static void preventActiveSupplyTableBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof SupplyCommissionBlockEntity table
                && table.hasActiveCommissions()) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(
                    Component.translatable("createdelightcore.supply_commission.break_active"), true);
        }
    }

    private static void addReloadListeners(AddReloadListenerEvent event) {
        event.addListener(SnowmanCoolerFuelManager.INSTANCE);
        event.addListener(OrderDataManager.INSTANCE);
        event.addListener(ConfigurationModuleManager.MODULE_RELOAD_LISTENER);
        event.addListener(ConfigurationModuleManager.MODE_RELOAD_LISTENER);
    }

    private static void refreshModulesOnDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            ConfigurationModuleManager.refreshPlayerModules(event.getPlayer());
        } else {
            event.getPlayerList().getPlayers().forEach(ConfigurationModuleManager::refreshPlayerModules);
        }
    }
}
