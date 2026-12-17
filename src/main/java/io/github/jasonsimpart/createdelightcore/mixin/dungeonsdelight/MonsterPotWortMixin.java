package io.github.jasonsimpart.createdelightcore.mixin.dungeonsdelight;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.createdelightcore.content.util.QualityFoodUtil;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.yirmiri.dungeonsdelight.common.block.entity.MonsterPotBlockEntity;
import net.yirmiri.dungeonsdelight.common.block.entity.container.MonsterPotRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One litre of wort represents four original 250 mB servings, in a single real bucket. */
@Mixin(value = MonsterPotBlockEntity.class, remap = false)
public abstract class MonsterPotWortMixin {
    private static final ResourceLocation BLOODY_MARY_RECIPE =
            new ResourceLocation("dungeonsdelight", "monster_cooking/drinks/bloody_mary");
    private static final ResourceLocation BLOODY_MARY = new ResourceLocation("dungeonsdelight", "bloody_mary");

    private static boolean createdelightcore$isWort(MonsterPotRecipe recipe) {
        return recipe.getId().equals(new ResourceLocation("createdelight", "alcohol_preparation/ghastly_spirits"));
    }

    @Inject(method = "canCook", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$requireRoomForBatch(MonsterPotRecipe recipe, CallbackInfoReturnable<Boolean> cir) {
        boolean wort = createdelightcore$isWort(recipe);
        if (!wort && !BLOODY_MARY_RECIPE.equals(recipe.getId())) return;
        var inventory = ((MonsterPotBlockEntity) (Object) this).getInventory();
        // The pot only compares item IDs when merging into its meal slot.
        if (!inventory.getStackInSlot(6).isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        if (!wort) return;
        for (int slot = 0; slot < 6; slot++) {
            if (inventory.getStackInSlot(slot).getCount() < 4) {
                cir.setReturnValue(false);
                return;
            }
        }
        // Buckets cannot stack. Require an empty destination and the real empty bucket before spending food.
        if (!inventory.getStackInSlot(8).isEmpty()
                || !ItemStack.isSameItemSameTags(inventory.getStackInSlot(7), recipe.getOutputContainer())) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "processCooking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", remap = true))
    private void createdelightcore$consumeFourServings(ItemStack ingredient, int count, Operation<Void> original,
                                                       @Local(argsOnly = true) MonsterPotRecipe recipe) {
        original.call(ingredient, createdelightcore$isWort(recipe) ? count * 4 : count);
    }

    @WrapOperation(method = "processCooking", at = @At(value = "INVOKE",
            target = "Lnet/yirmiri/dungeonsdelight/common/block/entity/container/MonsterPotRecipe;getResultItem(Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;",
            remap = true))
    private ItemStack createdelightcore$drinkQuality(MonsterPotRecipe recipe, RegistryAccess registries,
                                                     Operation<ItemStack> original) {
        ItemStack result = original.call(recipe, registries);
        boolean wort = createdelightcore$isWort(recipe);
        if (!wort && !BLOODY_MARY_RECIPE.equals(recipe.getId())) return result;
        var inventory = ((MonsterPotBlockEntity) (Object) this).getInventory();
        return QualityFoodUtil.rollPotOutputQuality(result, inventory, 6, wort ? 4 : 1);
    }

    @Inject(method = {"moveMealToOutput", "useStoredContainersOnMeal"}, at = @At("HEAD"), cancellable = true)
    private void createdelightcore$keepDrinkQualitiesSeparate(CallbackInfo ci) {
        var inventory = ((MonsterPotBlockEntity) (Object) this).getInventory();
        var meal = inventory.getStackInSlot(6);
        var output = inventory.getStackInSlot(8);
        if (BLOODY_MARY.equals(ForgeRegistries.ITEMS.getKey(meal.getItem()))
                && !output.isEmpty() && !ItemStack.isSameItemSameTags(meal, output)) {
            ci.cancel();
        }
    }
}
