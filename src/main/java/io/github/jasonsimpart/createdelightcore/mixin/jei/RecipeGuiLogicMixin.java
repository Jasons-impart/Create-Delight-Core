package io.github.jasonsimpart.createdelightcore.mixin.jei;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.AnvilLayouts;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.GridPage;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.common.config.RecipeSorterStage;
import mezz.jei.gui.recipes.layouts.IRecipeLayoutList;
import mezz.jei.gui.recipes.lookups.IFocusedRecipes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.Set;

@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeGuiLogic", remap = false)
public abstract class RecipeGuiLogicMixin {
    @WrapMethod(method = "createRecipeLayoutsWithButtons", require = 1)
    private IRecipeLayoutList createdelightcore$lazyAnvil(Set<RecipeSorterStage> stages,
            IFocusedRecipes<?> focused, AbstractContainerMenu menu, Player player,
            Operation<IRecipeLayoutList> original) {
        var type = focused.getRecipeCategory().getRecipeType();
        if ((RecipeTypes.ANVIL.equals(type) || GridPage.isArcane(type))
                && !focused.getRecipes().isEmpty() && focused.getRecipes().get(0) instanceof GridPage) {
            return new AnvilLayouts(focused,
                    single -> original.call(Set.of(), single, menu, player));
        }
        return original.call(stages, focused, menu, player);
    }
}
