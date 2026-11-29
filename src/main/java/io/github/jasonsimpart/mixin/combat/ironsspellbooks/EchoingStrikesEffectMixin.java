package io.github.jasonsimpart.mixin.combat.ironsspellbooks;

import io.github.jasonsimpart.Config;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 回响打击按"事件原始伤害"计算时，改用 1.21.1 事件自带的原始伤害字段。
 * IronsSpellbooks 3.16 起拿的是 {@code LivingDamageEvent.Post}（1.20.1 是 LivingIncomingDamageEvent），
 * 该事件同时提供 getNewDamage()（结算后）与 getOriginalDamage()（结算前）。
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.effect.EchoingStrikesEffect", remap = false)
public abstract class EchoingStrikesEffectMixin {
    @Redirect(
            method = "createEcho",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/event/entity/living/LivingDamageEvent$Post;getNewDamage()F"
            ),
            require = 1
    )
    private static float createdelightcore$useOriginalDamage(LivingDamageEvent.Post event) {
        if (Config.ECHOING_STRIKES_USE_ORIGINAL_DAMAGE.get()) {
            return event.getOriginalDamage();
        }
        return event.getNewDamage();
    }
}
