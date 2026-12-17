package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernSplash;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Pseudo
@Mixin(value = DrinkBlockItem.class, remap = false)
public abstract class DrinkItemSplashQualityMixin {
    @WrapOperation(method = "makeThrownPotion(Lnet/minecraft/world/level/Level;DDDILnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/DrinkBlockItem;getEffectInstances(Lnet/minecraft/world/level/Level;I)Ljava/util/List;"))
    private List<MobEffectInstance> createdelightcore$rollBottleEffects(DrinkBlockItem item, Level level, int brewLevel,
                                                                       Operation<List<MobEffectInstance>> original,
                                                                       @Share("qualitySplash") LocalBooleanRef managed) {
        ItemStack source = TavernSplash.takeSource(item);
        if (source.isEmpty()) return original.call(item, level, brewLevel);
        managed.set(true);
        return TavernSplash.rollEffects(source, level.getRandom());
    }

    @ModifyExpressionValue(method = "makeThrownPotion(Lnet/minecraft/world/level/Level;DDDILnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack createdelightcore$markSplash(ItemStack bottle,
                                                   @Share("qualitySplash") LocalBooleanRef managed) {
        if (managed.get()) bottle.getOrCreateTag().putBoolean(TavernSplash.MANAGED_SPLASH, true);
        return bottle;
    }
}
