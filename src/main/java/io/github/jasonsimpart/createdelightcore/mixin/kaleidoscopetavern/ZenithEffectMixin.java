package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.effect.ZenithEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = ZenithEffect.class, remap = false)
public abstract class ZenithEffectMixin {
    @Unique
    private static final ThreadLocal<Integer> CREATEDELIGHTCORE_AMPLIFIER = new ThreadLocal<>();

    @WrapOperation(method = {
            "applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V",
            "applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)V"
    }, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/effect/ZenithEffect;performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            remap = false), remap = true, require = 2, allow = 2)
    private void createdelightcore$withAmplifier(ZenithEffect effect, LivingEntity target, Operation<Void> original,
                                                @Local(argsOnly = true) int amplifier) {
        Integer previous = CREATEDELIGHTCORE_AMPLIFIER.get();
        CREATEDELIGHTCORE_AMPLIFIER.set(amplifier);
        try {
            original.call(effect, target);
        } finally {
            if (previous == null) {
                CREATEDELIGHTCORE_AMPLIFIER.remove();
            } else {
                CREATEDELIGHTCORE_AMPLIFIER.set(previous);
            }
        }
    }

    @WrapOperation(method = "performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
                    remap = true), require = 1, allow = 1)
    private boolean createdelightcore$applyZenithEffects(LivingEntity target, MobEffectInstance hunger,
                                                        Operation<Boolean> original) {
        Integer amplifier = CREATEDELIGHTCORE_AMPLIFIER.get();
        if (amplifier == null || amplifier <= 0) {
            return original.call(target, hunger);
        }
        boolean slowFalling = target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0));
        boolean regeneration = target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, amplifier >= 2 ? 1 : 0));
        if (amplifier >= 2) {
            return target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0)) || slowFalling || regeneration;
        }
        return slowFalling || regeneration;
    }
}
