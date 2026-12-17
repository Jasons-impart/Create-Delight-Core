package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.effect.UpsideDownEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(value = UpsideDownEffect.class, remap = false)
public abstract class UpsideDownEffectMixin {
    @Unique
    private static final ThreadLocal<Integer> CREATEDELIGHTCORE_AMPLIFIER = new ThreadLocal<>();

    @WrapOperation(method = {
            "applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V",
            "applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)V"
    }, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/effect/UpsideDownEffect;performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            remap = false), remap = true, require = 2, allow = 2)
    private void createdelightcore$withAmplifier(UpsideDownEffect effect, LivingEntity target, Operation<Void> original,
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

    @ModifyArg(method = "performEffect(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;",
                    remap = true), index = 0, require = 1, allow = 1)
    private double createdelightcore$scaleRange(double baseRange) {
        Integer amplifier = CREATEDELIGHTCORE_AMPLIFIER.get();
        return amplifier == null ? baseRange : baseRange + 8.0D * Math.max(0, amplifier);
    }
}
