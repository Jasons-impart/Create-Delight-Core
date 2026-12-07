package io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopetavern.util.ItemUtils;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;

import javax.annotation.Nullable;

public final class TavernBarrelPour {
    private TavernBarrelPour() {}

    @Nullable
    public static EmptyingRecipe findRecipe(Level level, ItemStack held) {
        if (held.isEmpty()) return null;

        var input = new RecipeWrapper(new ItemStackHandler(1));
        input.setItem(0, held.copyWithCount(1));
        EmptyingRecipe recipe = AllRecipeTypes.EMPTYING.<RecipeWrapper, EmptyingRecipe>find(input, level).orElse(null);
        if (recipe == null || recipe.getFluidResults().size() != 1 || recipe.getRollableResults().size() != 1) return null;

        var fluid = recipe.getResultingFluid();
        var remainder = recipe.getRollableResults().get(0);
        if (fluid.isEmpty() || fluid.getFluid().getBucket() != Items.AIR
                || remainder.getChance() != 1 || remainder.getStack().isEmpty() || remainder.getStack().getCount() != 1) {
            return null;
        }

        return level.getRecipeManager().getAllRecipesFor(ModRecipes.BARREL_RECIPE).stream()
                .anyMatch(barrel -> barrel.fluid() == fluid.getFluid()) ? recipe : null;
    }

    public static boolean pour(ServerPlayer player, ItemStack held, IFluidHandler tank) {
        var recipe = findRecipe(player.level(), held);
        if (recipe == null) return false;

        var fluid = recipe.getResultingFluid().copy();
        if (ModList.get().isLoaded("quality_food_fluids")) {
            fluid = QualityFoodFluidsCreateRules.applyEmptyingQuality(held, fluid);
        }
        if (tank.fill(fluid, IFluidHandler.FluidAction.SIMULATE) != fluid.getAmount()) return false;

        tank.fill(fluid, IFluidHandler.FluidAction.EXECUTE);
        if (!player.isCreative()) held.shrink(1);
        ItemUtils.getItemToLivingEntity(player, recipe.getRollableResults().get(0).getStack().copy());
        var sound = fluid.getFluid().getFluidType().getSound(fluid, SoundActions.BUCKET_EMPTY);
        if (sound != null) player.playSound(sound);
        return true;
    }
}
