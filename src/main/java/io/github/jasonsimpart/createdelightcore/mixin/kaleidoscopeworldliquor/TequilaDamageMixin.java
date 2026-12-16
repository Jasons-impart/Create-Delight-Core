package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopeworldliquor;

import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.bmt.kaleidoscope_world_liquor.event.effect.DamageEvent", remap = false)
public abstract class TequilaDamageMixin {
    @Inject(method = "onLivingHurt", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void createdelightcore$skipInvulnerabilityBypassingDamage(LivingHurtEvent event, CallbackInfo ci) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            ci.cancel();
        }
    }

    @ModifyConstant(method = "onLivingHurt", constant = @Constant(floatValue = 0.4F), require = 1, allow = 1)
    private static float createdelightcore$baseDamageCap(float original) {
        return 0.7F;
    }

    // The same constant sets the step and both operands of the minimum clamp.
    @ModifyConstant(method = "onLivingHurt", constant = @Constant(floatValue = 0.05F), require = 3, allow = 3)
    private static float createdelightcore$damageCapStepAndMinimum(float original) {
        return 0.1F;
    }
}
