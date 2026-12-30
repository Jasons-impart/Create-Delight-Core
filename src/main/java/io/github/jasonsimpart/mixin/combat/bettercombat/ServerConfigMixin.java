package io.github.jasonsimpart.mixin.combat.bettercombat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Better Combat 2.4.0 clamps the upswing multiplier to at least 0.2; allow 0.0. */
@Pseudo
@Mixin(targets = "net.bettercombat.config.ServerConfig", remap = false)
public class ServerConfigMixin {
    @ModifyConstant(
            method = "getUpswingMultiplier()F",
            constant = @Constant(floatValue = 0.2F),
            remap = false,
            require = 1
    )
    private float createdelightcore$allowZeroUpswingMultiplier(float minimum) {
        return 0.0F;
    }
}
