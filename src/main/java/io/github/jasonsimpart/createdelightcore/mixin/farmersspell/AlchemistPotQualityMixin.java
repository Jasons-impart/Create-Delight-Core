package io.github.jasonsimpart.createdelightcore.mixin.farmersspell;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.createdelightcore.content.util.QualityFoodUtil;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

@Pseudo
@Mixin(targets = "com.chenjdy.farmers_spell.block.entity.AlchemistPotBlockEntity", remap = false)
public abstract class AlchemistPotQualityMixin {
    private static final ResourceLocation BUTTERBEER =
            new ResourceLocation("farmers_spell", "alchemist_cooking/butterbeer");
    private static final ResourceLocation WISP_BUTTER =
            new ResourceLocation("farmers_spell", "alchemist_cooking/wsip_butter");

    @Shadow @Final private ItemStackHandler inventory;

    private static boolean createdelightcore$hasQualityOutput(CookingPotRecipe recipe) {
        return BUTTERBEER.equals(recipe.getId()) || WISP_BUTTER.equals(recipe.getId());
    }

    @Inject(method = "canCook(Lvectorwing/farmersdelight/common/crafting/CookingPotRecipe;)Z",
            at = @At("HEAD"), cancellable = true)
    private void createdelightcore$waitForPreviousBatch(CookingPotRecipe recipe, CallbackInfoReturnable<Boolean> cir) {
        if (createdelightcore$hasQualityOutput(recipe) && !inventory.getStackInSlot(6).isEmpty()) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "processCooking", at = @At(value = "INVOKE",
            target = "Lvectorwing/farmersdelight/common/crafting/CookingPotRecipe;assemble(Lnet/minecraftforge/items/wrapper/RecipeWrapper;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack createdelightcore$qualityFromIngredients(CookingPotRecipe recipe, RecipeWrapper input,
                                                                RegistryAccess registries, Operation<ItemStack> original) {
        ItemStack result = original.call(recipe, input, registries);
        return createdelightcore$hasQualityOutput(recipe)
                ? QualityFoodUtil.rollPotOutputQuality(result, inventory, 6, 1)
                : result;
    }
}
