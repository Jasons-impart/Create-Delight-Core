package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.yanny.ali.jei.compatibility.jei.JeiTradeLoot;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradePage;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeGuiLogic", remap = false)
public abstract class AliJeiRecipeGuiLogicMixin {
    @Shadow private IRecipeCategory<?> cachedRecipeCategory;
    @Shadow public abstract IRecipeCategory<?> getSelectedRecipeCategory();

    @Unique private int createdelightcore$lastTradeHeight = -1;

    @WrapMethod(method = "getVisibleRecipeLayoutsWithButtons", require = 1)
    private List<?> createdelightcore$fitTradePage(int height, int padding, AbstractContainerMenu menu,
            Operation<List<?>> original) {
        if (!(getSelectedRecipeCategory() instanceof JeiTradeLoot)) {
            return original.call(height, padding, menu);
        }
        // JEI caches layouts by category and sorter settings, even after a GUI scale change.
        if (createdelightcore$lastTradeHeight != height) {
            createdelightcore$lastTradeHeight = height;
            cachedRecipeCategory = null;
        }
        return AliTradePage.layout(height, () -> original.call(height, padding, menu));
    }
}
