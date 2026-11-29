package io.github.jasonsimpart.mixin.combat.traveloptics;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.compat.combat.MiasmaPowerScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.gametechbc.traveloptics.spells.eldritch.ShadowedMiasmaSpell", remap = false)
public abstract class ShadowedMiasmaSpellMixin {
    /**
     * 1.21.1 的 traveloptics 把 getSpellPower 挪进了 getEffectLevel(IILvingEntity)，
     * onCast / getUniqueInfo 里已经没有这个调用（直接锚它们会 Scanned 0）。
     */
    @ModifyExpressionValue(
            method = "getEffectLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/gametechbc/traveloptics/spells/eldritch/ShadowedMiasmaSpell;getSpellPower(ILnet/minecraft/world/entity/Entity;)F"
            ),
            require = 1
    )
    private float createdelightcore$useDiminishingMiasmaPower(
            float originalPower,
            @Local(argsOnly = true) int spellLevel
    ) {
        float base = 2.0F + spellLevel - 1.0F;
        float rawMultiplier = base == 0.0F ? 0.0F : originalPower / base;
        return MiasmaPowerScaling.getMiasmaPower(spellLevel, rawMultiplier);
    }
}
