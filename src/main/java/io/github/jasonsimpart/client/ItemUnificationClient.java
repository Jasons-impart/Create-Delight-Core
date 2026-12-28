package io.github.jasonsimpart.client;

import io.github.jasonsimpart.compat.unification.ClientItemUnificationCache;
import io.github.jasonsimpart.mixin.minecraft.CreativeModeTabsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

public final class ItemUnificationClient {
    private ItemUnificationClient() {
    }

    public static void register() {
        ClientItemUnificationCache.onUpdate = ItemUnificationClient::onCacheUpdate;
        ClientItemUnificationCache.onClear = ItemUnificationClient::onCacheClear;
    }

    private static void onCacheUpdate() {
        invalidateCreativeTabs();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof CreativeModeInventoryScreen screen) {
            // containerTick() alone refreshes open creative tabs and SessionSearchTrees.
            screen.containerTick();
        }
    }

    private static void onCacheClear() {
        invalidateCreativeTabs();
    }

    private static void invalidateCreativeTabs() {
        CreativeModeTabsAccessor.createdelightcore$setCachedParameters(null);
    }
}
