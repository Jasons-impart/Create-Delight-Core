package io.github.jasonsimpart.client;

import io.github.jasonsimpart.compat.iceandfire.IceAndFireDimensionSpawnGuard;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class GateOfEternalColdTooltips {
    private static final String MARS_ONLY_TOOLTIP =
            "tooltip.createdelightcore.gate_of_eternal_cold.mars_only";

    private GateOfEternalColdTooltips() {
    }

    public static void append(ItemTooltipEvent event) {
        if (IceAndFireDimensionSpawnGuard.shouldShowMarsOnlyTooltip(event.getItemStack())) {
            event.getToolTip().add(Component.translatable(MARS_ONLY_TOOLTIP).withStyle(ChatFormatting.GOLD));
        }
    }
}
