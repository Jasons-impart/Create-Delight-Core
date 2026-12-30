package io.github.jasonsimpart.mixin.alexsmobs;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Alex's Mobs 0.2.8 (alexsmobsup): the crimson-mosquito branch of
 * {@code EntityWarpedToad#tick()} uses {@link Float#MAX_VALUE} as an
 * effectively-infinite predation damage sentinel; use a finite value instead.
 */
@Pseudo
@Mixin(targets = "com.alexsmobsup.entity.EntityWarpedToad", remap = false)
public abstract class WarpedToadPredationDamageMixin {
    @ModifyConstant(
            method = "tick()V",
            constant = @Constant(floatValue = Float.MAX_VALUE),
            remap = false,
            require = 1,
            expect = 1,
            allow = 1
    )
    private float createdelightcore$finitePredationDamage(float original) {
        return 10_000.0F;
    }
}
