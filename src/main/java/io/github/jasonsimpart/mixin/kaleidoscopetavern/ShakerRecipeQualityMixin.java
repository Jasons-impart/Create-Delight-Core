package io.github.jasonsimpart.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.container.SimpleInput;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidRules;
import io.github.jasonsimpart.compat.kaleidoscopetavern.TavernQuality;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Pseudo
@Mixin(value = ShakerRecipe.class, remap = false)
public abstract class ShakerRecipeQualityMixin {
    @ModifyReturnValue(method = "assemble(Lcom/github/ysbbbbbb/kaleidoscopetavern/crafting/container/SimpleInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"))
    private ItemStack createdelightcore$qualityFromActualIngredients(ItemStack result, SimpleInput input,
                                                                    HolderLookup.Provider registries) {
        if (!TavernQuality.supportsQuality(result)) return result;
        List<ItemStack> ingredients = new ArrayList<>();
        for (int slot = 0; slot < input.size(); slot++) {
            var ingredient = input.getItem(slot);
            if (!ingredient.isEmpty()) ingredients.add(ingredient.copy());
        }
        return TavernQuality.qualify(result, QualityFluidRules.rollBasinQuality(ingredients, List.of()));
    }
}
