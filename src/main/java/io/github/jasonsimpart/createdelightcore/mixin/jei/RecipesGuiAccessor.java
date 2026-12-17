package io.github.jasonsimpart.createdelightcore.mixin.jei;

import mezz.jei.gui.recipes.RecipeGuiLayouts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipesGui", remap = false)
public interface RecipesGuiAccessor {
    @Accessor("layouts")
    RecipeGuiLayouts createdelightcore$getLayouts();
}
