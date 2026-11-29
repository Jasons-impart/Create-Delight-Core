package io.github.jasonsimpart.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.compat.kaleidoscopetavern.TavernBarrelRecipes;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopetavern.compat.jei.category.BarrelRecipeCategory", remap = false)
public abstract class FixedBarrelJeiMixin {
    @ModifyArg(
            method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At(value = "INVOKE", target = "Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;addIngredients(Lmezz/jei/api/ingredients/IIngredientType;Ljava/util/List;)Lmezz/jei/api/gui/builder/IIngredientAcceptor;"),
            index = 1)
    private List<ItemStack> createdelightcore$showFixedInputCounts(List<ItemStack> stacks,
                                                                    @Local(argsOnly = true) RecipeHolder<BarrelRecipe> holder,
                                                                    @Local Ingredient ingredient) {
        var recipe = holder.value();
        var batch = TavernBarrelRecipes.fixedBatch(recipe);
        if (batch == null || stacks.isEmpty()) return stacks;
        var inputs = recipe.ingredients().stream().filter(input -> !input.isEmpty()).toList();
        int index = inputs.indexOf(ingredient);
        if (index < 0 || index >= batch.ingredientCounts().size()) return stacks;
        int count = batch.ingredientCounts().get(index);
        return stacks.stream().map(stack -> stack.copyWithCount(count)).toList();
    }

    @ModifyArg(
            method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;", remap = true),
            index = 0)
    private int createdelightcore$showFixedOutputCount(int nativeCount,
                                                       @Local(argsOnly = true) RecipeHolder<BarrelRecipe> holder) {
        var recipe = holder.value();
        return TavernBarrelRecipes.fixedBatch(recipe) == null ? nativeCount : recipe.result().getCount();
    }
}
