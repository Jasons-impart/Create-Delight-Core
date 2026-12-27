package io.github.jasonsimpart.createdelightcore.content.bracer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;


import java.util.List;


final class BracerTooltip {
    private static final String LANG = "createdelightcore.bracer.";

    static void append(ItemStack stack, List<Component> lines) {
        var mc = Minecraft.getInstance();
        var stored = Bracer.data(stack).getCompound("AbilityData");
        boolean installed = Screen.hasShiftDown();
        if (mc.level == null || (!installed && !Screen.hasAltDown())) {
            lines.add(Component.translatable(LANG + "count", mc.level == null ? stored.size() : Bracer.available(mc.level, stack).size()));
            lines.add(Component.translatable(LANG + "details").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        lines.add(Component.translatable(LANG + (installed ? "installed" : "missing")).withStyle(ChatFormatting.GOLD));
        var rows = Bracer.definitions(mc.level).stream().filter(t -> t.installed(stack) == installed).toList();
        if (rows.isEmpty()) {
            lines.add(Component.translatable(LANG + "none").withStyle(ChatFormatting.GRAY));
            return;
        }

        int longest = rows.stream().mapToInt(row -> mc.font.width(row.label())).max().orElse(0);
        int space = Math.max(1, mc.font.width(" "));
        for (var category : rows.stream().map(BracerRecipe.Tool::group).distinct().toList()) {
            var group = rows.stream().filter(t -> t.group().equals(category)).toList();
            lines.add(Component.translatable(category.heading()).withStyle(ChatFormatting.AQUA));
            for (int i = 0; i < group.size(); i++) {
                var row = group.get(i);
                int gap = 2 + (longest - mc.font.width(row.label()) + space / 2) / space;
                String key = row.description();
                lines.add(Component.literal(i == group.size() - 1 ? "  └─ " : "  ├─ ")
                        .withStyle(ChatFormatting.DARK_GRAY)
                        .append(row.label().copy().withStyle(ChatFormatting.WHITE))
                        .append(" ".repeat(gap) + "-> ")
                        .append(Component.translatable(key).withStyle(ChatFormatting.GRAY)));
            }
        }
    }
}
