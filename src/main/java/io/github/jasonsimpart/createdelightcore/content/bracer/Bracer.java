package io.github.jasonsimpart.createdelightcore.content.bracer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.*;

public final class Bracer {
    public static final String SLOT = "tool_ability";
    public static final String WRENCH = "createdelightcore:wrench";
    private static final String ROOT = "ToolAbilityCharm";

    public static CompoundTag data(ItemStack stack) {
        CompoundTag data = stack.getTagElement(ROOT);
        return data == null ? new CompoundTag() : data;
    }

    public static boolean unlocked(ItemStack stack, String id) {
        return data(stack).getCompound("AbilityData").contains(id, 10);
    }

    public static ItemStack tool(ItemStack stack, String id) {
        return ItemStack.of(data(stack).getCompound("AbilityData").getCompound(id));
    }

    public static void install(ItemStack stack, String id, ItemStack tool) {
        CompoundTag root = stack.getOrCreateTagElement(ROOT);
        root.putInt("SchemaVersion", 2);
        CompoundTag tools = root.getCompound("AbilityData");
        tools.put(id, tool.copyWithCount(1).save(new CompoundTag()));
        root.put("AbilityData", tools);
        if (!root.hasUUID("Identity")) root.putUUID("Identity", UUID.randomUUID());
    }

    public static void disable(ItemStack stack) {
        data(stack).putString("SelectedCategory", "off");
    }

    public static void select(ItemStack stack, BracerRecipe.Tool tool) {
        CompoundTag root = stack.getOrCreateTagElement(ROOT);
        root.putString("SelectedCategory", tool.group().id());
        root.putString("SelectedTool", tool.group().auto() ? "createdelightcore:" + tool.group().id() : tool.ability());
    }

    public static String selected(ItemStack stack) {
        CompoundTag root = data(stack);
        return "off".equals(root.getString("SelectedCategory")) ? "" : root.getString("SelectedTool");
    }

    public static List<BracerRecipe.Tool> definitions(Level level) {
        return level.getRecipeManager().byKey(BracerRecipe.ID).orElse(null) instanceof BracerRecipe recipe
                ? recipe.tools() : List.of();
    }

    public static List<BracerRecipe.Tool> available(Level level, ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        return definitions(level).stream().filter(t -> t.installed(stack)).toList();
    }

    static boolean active(Player player, ItemStack stack, String adapter) {
        if (player.isSpectator()) return false;
        String id = selected(stack);
        return definitions(player.level()).stream().anyMatch(t -> t.ability().equals(id)
                && t.selectable() && t.adapter().equals(adapter) && t.installed(stack));
    }

    public static boolean vanillaActive(Player player, ItemStack stack) {
        return active(player, stack, "vanilla");
    }
}
