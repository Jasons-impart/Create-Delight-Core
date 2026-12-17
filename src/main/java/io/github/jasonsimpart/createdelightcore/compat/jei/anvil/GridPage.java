package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The shared layout only sees display slots. Transfer stays on the original category. */
public interface GridPage {
    static boolean isArcane(RecipeType<?> type) {
        var id = type.getUid();
        return id.getNamespace().equals("irons_spellbooks") && id.getPath().equals("arcane_anvil");
    }

    List<ItemStack> header();
    Component title();
    int size();
    List<ItemStack> stacks(int index);
    default void describeTitle(ITooltipBuilder tooltip) { tooltip.add(title()); }
    boolean tooltip(int index, ItemStack displayed, ItemStack subject, ITooltipBuilder tooltip);
    boolean open(int index, ItemStack displayed, ItemStack subject, IRecipeCategory<?> original);
}
