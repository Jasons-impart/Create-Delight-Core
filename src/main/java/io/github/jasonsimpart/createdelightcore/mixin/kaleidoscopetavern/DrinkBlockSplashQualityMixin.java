package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.DrinkBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernSplash;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = DrinkBlock.class, remap = false)
public abstract class DrinkBlockSplashQualityMixin {
    @WrapOperation(method = "onProjectileHit", remap = true, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/BottleBlockItem;getBrewLevel(Lnet/minecraft/world/item/ItemStack;)I",
            remap = false))
    private int createdelightcore$selectSplashBottle(ItemStack stack, Operation<Integer> original,
                                                     @Share("splashBottle") LocalRef<ItemStack> selected) {
        if (!stack.is(((DrinkBlock) (Object) this).asItem()) || !TavernQuality.supportsDrinkEffects(stack)) {
            return original.call(stack);
        }
        ItemStack best = selected.get();
        if (best == null || TavernSplash.qualityRank(stack) > TavernSplash.qualityRank(best)) {
            selected.set(stack);
        }
        // A QF bottle can lack BrewLevel. Tavern needs a positive tier to enter its launch branch.
        return TavernQuality.NORMAL_BREW_LEVEL;
    }

    @WrapOperation(method = "onProjectileHit", remap = true, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/DrinkBlockItem;makeThrownPotion(Lnet/minecraft/world/level/Level;DDDILnet/minecraft/world/entity/Entity;)V",
            remap = false))
    private void createdelightcore$launchSelectedBottle(DrinkBlockItem item, Level level, double x, double y, double z,
                                                        int brewLevel, Entity owner, Operation<Void> original,
                                                        @Share("splashBottle") LocalRef<ItemStack> selected) {
        ItemStack bottle = selected.get();
        if (bottle == null) {
            original.call(item, level, x, y, z, brewLevel, owner);
            return;
        }
        TavernSplash.withSource(bottle, () -> original.call(item, level, x, y, z, brewLevel, owner));
    }
}
