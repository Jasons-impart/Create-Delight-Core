package io.github.jasonsimpart.compat.unification;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.util.List;

public final class ItemUnificationEvents {
    private ItemUnificationEvents() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(EventPriority.LOWEST, ItemUnificationEvents::hideCreativeEntries);
    }

    private static void hideCreativeEntries(BuildCreativeModeTabContentsEvent event) {
        for (ItemStack stack : List.copyOf(event.getParentEntries())) {
            if (ItemUnification.shouldHideFromCreative(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
        }
        for (ItemStack stack : List.copyOf(event.getSearchEntries())) {
            if (ItemUnification.shouldHideFromCreative(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
            }
        }
    }
}
