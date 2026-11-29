package io.github.jasonsimpart.mixin.dungeonsdelight;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidApi;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidRules;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotBlockEntity;
import net.yirmiri.dungeonsdelight.common.block.monster_pot.MonsterPotRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;

/** One litre of wort represents four original 250 mB servings, in a single real bucket. */
@Mixin(value = MonsterPotBlockEntity.class, remap = false)
public abstract class MonsterPotWortMixin {
    private static boolean createdelightcore$isWort(MonsterPotBlockEntity pot, MonsterPotRecipe recipe) {
        if (pot.getLevel() == null) {
            return false;
        }
        var holder = pot.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath("createdelight", "alcohol_preparation/ghastly_spirits"))
                .orElse(null);
        return holder != null && holder.value() == recipe;
    }

    @Inject(method = "canCook", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$requireFullBucketIngredients(MonsterPotRecipe recipe, CallbackInfoReturnable<Boolean> cir) {
        if (!createdelightcore$isWort((MonsterPotBlockEntity) (Object) this, recipe)) return;
        var pot = (MonsterPotBlockEntity) (Object) this;
        var inventory = pot.getInventory();
        for (int slot = 0; slot < 6; slot++) {
            if (inventory.getStackInSlot(slot).getCount() < 4) {
                cir.setReturnValue(false);
                return;
            }
        }
        // Buckets cannot stack. Require an empty destination and the real empty bucket before spending food.
        if (!inventory.getStackInSlot(6).isEmpty() || !inventory.getStackInSlot(8).isEmpty()
                || !ItemStack.isSameItemSameComponents(inventory.getStackInSlot(7), recipe.getOutputContainer())) {
            cir.setReturnValue(false);
        }
    }

    // 1.21.1 的 processCooking 签名是 (RecipeHolder<MonsterPotRecipe>, MonsterPotBlockEntity)——
    // 第二个参数是方块实体本身而不是配方，配方要从 holder.value() 取。
    // @Local(argsOnly=true) 按类型抓不到配方，改成 HEAD 处存进 @Share。
    @Inject(method = "processCooking", at = @At("HEAD"))
    private void createdelightcore$captureRecipe(net.minecraft.world.item.crafting.RecipeHolder<MonsterPotRecipe> holder,
                                                 MonsterPotBlockEntity pot, CallbackInfoReturnable<Boolean> cir,
                                                 @Share("wortRecipe") com.llamalad7.mixinextras.sugar.ref.LocalRef<MonsterPotRecipe> share) {
        share.set(holder.value());
    }

    @WrapOperation(method = "processCooking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", remap = true))
    private void createdelightcore$consumeFourServings(ItemStack ingredient, int count, Operation<Void> original,
                                                       @Share("wortRecipe") com.llamalad7.mixinextras.sugar.ref.LocalRef<MonsterPotRecipe> share) {
        MonsterPotRecipe recipe = share.get();
        boolean wort = recipe != null && createdelightcore$isWort((MonsterPotBlockEntity) (Object) this, recipe);
        original.call(ingredient, wort ? count * 4 : count);
    }

    // 1.21.1 里产物来自 MonsterPotRecipe#assemble(RecipeWrapper, HolderLookup.Provider)，
    // 不再是 1.20.1 的 getResultItem(RegistryAccess)。
    @WrapOperation(method = "processCooking", at = @At(value = "INVOKE",
            target = "Lnet/yirmiri/dungeonsdelight/common/block/monster_pot/MonsterPotRecipe;assemble(Lnet/neoforged/neoforge/items/wrapper/RecipeWrapper;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            remap = true))
    private ItemStack createdelightcore$wortQuality(MonsterPotRecipe recipe, net.neoforged.neoforge.items.wrapper.RecipeWrapper input,
                                                    net.minecraft.core.HolderLookup.Provider registries,
                                                    Operation<ItemStack> original) {
        ItemStack result = original.call(recipe, input, registries);
        if (!createdelightcore$isWort((MonsterPotBlockEntity) (Object) this, recipe)) return result;
        var inventory = ((MonsterPotBlockEntity) (Object) this).getInventory();
        var inputs = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 6; slot++) inputs.add(inventory.getStackInSlot(slot).copyWithCount(4));
        return QualityFluidRules.applyItemOutputQuality(
                QualityFluidRules.rollBasinQuality(inputs, java.util.List.of()),
                QualityFluidApi.clearItemQuality(result.copy()));
    }
}
