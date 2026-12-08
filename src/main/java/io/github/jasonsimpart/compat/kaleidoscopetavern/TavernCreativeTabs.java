package io.github.jasonsimpart.compat.kaleidoscopetavern;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

import java.util.ArrayList;
import java.util.Map;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = CreateDelightCore.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class TavernCreativeTabs {
    private TavernCreativeTabs() {}

    @SubscribeEvent
    public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        // 流体品质实现已并入本 mod，这里只判断酒馆本体与 quality_food。
        if (!OptionalMods.isLoaded(ModIds.KALEIDOSCOPE_TAVERN) || !OptionalMods.isLoaded(ModIds.QUALITY_FOOD)
                || !event.getTabKey().location().getNamespace().equals("kaleidoscope_tavern")) return;
        var snapshot = new ArrayList<ItemStack>(event.getParentEntries());
        for (var original : snapshot) {
            if (!TavernQuality.supportsQuality(original)) continue;
            var qualified = TavernQuality.qualify(original, QualityBridge.ofLevel(3));
            if (ItemStack.matches(original, qualified)) continue;
            event.getParentEntries().remove(original);
            event.getSearchEntries().remove(original);
            event.accept(qualified, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}
