package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernShakerFluids;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Pseudo
@Mixin(targets = "com.yision.creategearsandtavern.compat.kaleidoscope.shaker.ShakerIngredientConversions", remap = false)
public abstract class CgtShakerConversionsMixin {
    @ModifyExpressionValue(
            method = "toIngredientStack(Lnet/minecraftforge/fluids/FluidStack;)Ljava/util/Optional;",
            at = @At(value = "INVOKE",
                    target = "Lcom/yision/creategearsandtavern/content/fluids/drink/KaleidoscopeDrinkVariant;brewLevel()I")
    )
    private static int createdelightcore$useQfQualityForBrewLevel(int nativeBrewLevel,
                                                                  @Local(argsOnly = true) FluidStack resource) {
        return QualityFoodFluidsApi.getQuality(resource).level() >= Quality.IRON.level() ? 4 : 0;
    }

    @ModifyReturnValue(
            method = "toSourceFluid(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraftforge/fluids/FluidStack;",
            at = @At("RETURN")
    )
    private static FluidStack createdelightcore$fallbackExternalSourceFluid(FluidStack result, ItemStack stack) {
        return !result.isEmpty() ? result : TavernShakerFluids.toSourceFluid(stack);
    }

    @ModifyReturnValue(
            method = "toIngredientStack(Lnet/minecraftforge/fluids/FluidStack;)Ljava/util/Optional;",
            at = @At("RETURN")
    )
    private static Optional<ItemStack> createdelightcore$fallbackExternalIngredient(Optional<ItemStack> result,
                                                                                    FluidStack resource) {
        return result.isPresent() ? result : TavernShakerFluids.toExternalIngredient(resource);
    }
}
