package io.github.jasonsimpart.mixin.ironsspellbooks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidApi;
import io.redspace.ironsspellbooks.recipe_types.alchemist_cauldron.BrewAlchemistCauldronRecipe;
import io.redspace.ironsspellbooks.recipe_types.alchemist_cauldron.EmptyAlchemistCauldronRecipe;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ignore only quality when testing recipes; storage still separates different quality batches. */
@Mixin(value = {BrewAlchemistCauldronRecipe.class, EmptyAlchemistCauldronRecipe.class}, remap = false)
public abstract class AlchemistRecipeQualityMixin {
    // 1.21.1 起 FluidHelper 那层兼容壳没了，配方直接调 FluidStack.isSameFluidSameComponents。
    @WrapOperation(method = "matches", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/fluids/FluidStack;isSameFluidSameComponents(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/FluidStack;)Z"))
    private boolean createdelightcore$matchWithoutQuality(FluidStack expected, FluidStack actual,
                                                          Operation<Boolean> original) {
        return original.call(QualityFluidApi.stripQualityForComparison(expected),
                QualityFluidApi.stripQualityForComparison(actual));
    }
}
