package io.github.jasonsimpart.mixin.bakeries;

import com.renyigesai.bakeries.common.recipe.DoughCraftingRecipe;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.registry.QFComponents;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Bakeries' one-input forming recipe bypasses Create RecipeApplier. */
@Mixin(value = DoughCraftingRecipe.class, remap = false)
public abstract class DoughCraftingRecipeQualityMixin {
    @Inject(
            method = "assemble(Lnet/minecraft/world/item/crafting/SingleRecipeInput;"
                    + "Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"),
            cancellable = true,
            require = 1
    )
    private void createdelightcore$inheritDoughQuality(
            SingleRecipeInput input,
            HolderLookup.Provider registries,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack result = cir.getReturnValue();
        if (result == null || result.isEmpty()) {
            return;
        }
        ItemStack output = result.copy();
        // Never retain a recipe template's quality or mutate that shared template.
        output.remove(QFComponents.QUALITY_DATA_COMPONENT.get());
        ItemStack ingredient = input.item();
        Quality quality = QualityUtils.getQuality(ingredient);
        // Plain input must stay plain, even when a previous result carried quality.
        if (!ingredient.isEmpty() && QualityUtils.isValidQuality(quality) && quality.level() > 0) {
            if (registries instanceof RegistryAccess registryAccess) {
                QualityUtils.applyQuality(output, List.of(ingredient), null, registryAccess);
            } else {
                QualityUtils.applyQuality(output, quality);
            }
        }
        cir.setReturnValue(output);
    }
}
