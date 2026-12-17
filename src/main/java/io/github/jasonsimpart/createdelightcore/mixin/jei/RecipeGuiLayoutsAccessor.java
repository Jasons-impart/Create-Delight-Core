package io.github.jasonsimpart.createdelightcore.mixin.jei;

import mezz.jei.gui.recipes.RecipeLayoutWithButtons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeGuiLayouts", remap = false)
public interface RecipeGuiLayoutsAccessor {
    @Accessor("recipeLayoutsWithButtons")
    List<RecipeLayoutWithButtons<?>> createdelightcore$getVisibleLayouts();
}
