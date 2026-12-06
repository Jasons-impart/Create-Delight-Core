package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.createdelightcore.compat.alcohol.AlcoholDrinks;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernSplash;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrownPotion.class)
public abstract class ThrownPotionDrunkMixin {
    @WrapOperation(method = "applySplash", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean createdelightcore$applySplashDrunk(LivingEntity target, MobEffectInstance effect, Entity source,
                                                       Operation<Boolean> original) {
        var tag = ((ThrownPotion) (Object) this).getItem().getTag();
        if (tag != null && tag.getBoolean(TavernSplash.MANAGED_SPLASH) && AlcoholDrinks.isDrunkEffect(effect.getEffect())) {
            return AlcoholDrinks.applyDrunk(effect, target, source);
        }
        return original.call(target, effect, source);
    }
}
