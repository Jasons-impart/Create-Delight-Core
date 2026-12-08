package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.effect.ShriekAttackEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(value = ShriekAttackEffect.class, remap = false)
public abstract class ShriekAttackEffectMixin {
    @Unique
    private static final ThreadLocal<Integer> CREATEDELIGHTCORE_AMPLIFIER = new ThreadLocal<>();

    @WrapOperation(method = {
            "applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V",
            "applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)V"
    }, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/effect/ShriekAttackEffect;performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            remap = false), remap = true, require = 2, allow = 2)
    private void createdelightcore$withAmplifier(ShriekAttackEffect effect, LivingEntity target, Operation<Void> original,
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

    @ModifyConstant(method = "performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            constant = @Constant(floatValue = 1.2F), require = 1, allow = 1)
    private float createdelightcore$scaleDamage(float baseMultiplier) {
        Integer amplifier = CREATEDELIGHTCORE_AMPLIFIER.get();
        return amplifier == null ? baseMultiplier : baseMultiplier + 0.3F * Math.max(0, amplifier);
    }
}
