package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.category.BasinCategory;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import com.simibubi.create.foundation.item.ItemHelper;
import io.github.jasonsimpart.content.recipe.BerrySyrupFluidMixingRecipe;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.apache.commons.lang3.mutable.MutableInt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = BasinCategory.class, remap = false)
public abstract class BasinCategoryMixin {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "setRecipe", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/processing/recipe/HeatCondition;testBlazeBurner(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlock$HeatLevel;)Z"),
            // dg_js 的 BasinCategoryCompressionHeatJSMixin 也 Redirect 了同一个调用，同优先级下它会先占位，
            // 我们的这条会被 skip。require = 0 让它"抢不到就算了"，否则整个 BasinCategory 类加载直接崩。
            // 另注：Create 6 的 HeatCondition 只剩 NONE/HEATED/SUPERHEATED，没有 COOLED/FROZEN，
            // 所以这条分支在当前版本本来就是惰性的（详见汇报里的"冷却热档缺失"）。
            require = 0)
    private boolean createdelightcore$hideHeatingCatalysts(HeatCondition heat, HeatLevel level) {
        return io.github.jasonsimpart.content.cooler.CoolerHeat.isCooling(heat) || heat.testBlazeBurner(level);
    }

    @Inject(method = "setRecipe", at = @At("TAIL"))
    private void createdelightcore$coolingCatalysts(IRecipeLayoutBuilder builder, BasinRecipe recipe,
                                                    IFocusGroup focuses, CallbackInfo ci) {
        if (!io.github.jasonsimpart.content.cooler.CoolerHeat.isCooling(recipe.getRequiredHeat())) return;
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 134, 81)
                .addItemStack(io.github.jasonsimpart.registry.ModBlocks.SNOWMAN_COOLER.get().asItem().getDefaultInstance());
        if (io.github.jasonsimpart.content.cooler.CoolerHeat.isFreezing(recipe.getRequiredHeat()))
            builder.addSlot(RecipeIngredientRole.CATALYST, 153, 81)
                    .addItemStack(io.github.jasonsimpart.registry.ModItems.FROZEN_CAKE.get().getDefaultInstance());
    }

    @Inject(method = "setRecipe", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$setDynamicBerrySyrupRecipe(IRecipeLayoutBuilder builder, BasinRecipe recipe,
                                                              IFocusGroup focuses, CallbackInfo ci) {
        if (!(recipe instanceof BerrySyrupFluidMixingRecipe berrySyrupRecipe)) {
            return;
        }

        addInputs(builder, berrySyrupRecipe);
        builder.addSlot(RecipeIngredientRole.OUTPUT, 142, 51)
                .addIngredients(NeoForgeTypes.FLUID_STACK, berrySyrupRecipe.getJeiFluidResults());
        addHeatCatalysts(builder, berrySyrupRecipe);
        ci.cancel();
    }

    private static void addInputs(IRecipeLayoutBuilder builder, BasinRecipe recipe) {
        List<Pair<Ingredient, MutableInt>> condensedIngredients = ItemHelper.condenseIngredients(recipe.getIngredients());
        int size = condensedIngredients.size() + recipe.getFluidIngredients().size();
        int xOffset = size < 3 ? (3 - size) * 19 / 2 : 0;
        int i = 0;

        for (Pair<Ingredient, MutableInt> pair : condensedIngredients) {
            List<ItemStack> stacks = new ArrayList<>();
            for (ItemStack itemStack : pair.getFirst().getItems()) {
                ItemStack copy = itemStack.copy();
                copy.setCount(pair.getSecond().getValue());
                stacks.add(copy);
            }

            builder.addSlot(RecipeIngredientRole.INPUT, 17 + xOffset + (i % 3) * 19, 51 - (i / 3) * 19)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
                    .addItemStacks(stacks);
            i++;
        }

        for (SizedFluidIngredient fluidIngredient : recipe.getFluidIngredients()) {
            int x = 17 + xOffset + (i % 3) * 19;
            int y = 51 - (i / 3) * 19;
            CreateRecipeCategory.addFluidSlot(builder, x, y, fluidIngredient);
            i++;
        }
    }

    private static void addHeatCatalysts(IRecipeLayoutBuilder builder, BasinRecipe recipe) {
        HeatCondition requiredHeat = recipe.getRequiredHeat();
        if (!requiredHeat.testBlazeBurner(HeatLevel.NONE)) {
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 134, 81)
                    .addItemStack(AllBlocks.BLAZE_BURNER.asStack());
        }
        if (!requiredHeat.testBlazeBurner(HeatLevel.KINDLED)) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 153, 81)
                    .addItemStack(AllItems.BLAZE_CAKE.asStack());
        }
    }
}
