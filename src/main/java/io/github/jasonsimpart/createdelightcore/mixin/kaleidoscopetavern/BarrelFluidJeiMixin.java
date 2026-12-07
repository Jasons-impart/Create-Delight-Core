package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopetavern.compat.jei.category.BarrelRecipeCategory", remap = false)
public abstract class BarrelFluidJeiMixin {
    @WrapOperation(
            method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lcom/github/ysbbbbbb/kaleidoscopetavern/crafting/recipe/BarrelRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;addItemStack(Lnet/minecraft/world/item/ItemStack;)Lmezz/jei/api/gui/builder/IIngredientAcceptor;"))
    private IIngredientAcceptor<?> createdelightcore$showFluid(IRecipeSlotBuilder slot, ItemStack bucket,
                                                            Operation<IIngredientAcceptor<?>> original,
                                                            @Local(argsOnly = true) BarrelRecipe recipe) {
        if (recipe.fluid() == Fluids.EMPTY) return slot;
        int capacity = 4000;
        return slot.setFluidRenderer(capacity, false, 16, 16).addFluidStack(recipe.fluid(), capacity);
    }
}
