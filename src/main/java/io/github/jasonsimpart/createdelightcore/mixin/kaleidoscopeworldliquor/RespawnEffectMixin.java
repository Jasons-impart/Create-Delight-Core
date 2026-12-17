package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopeworldliquor;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.bmt.kaleidoscope_world_liquor.effect.RespawnEffect", remap = false)
public abstract class RespawnEffectMixin {
    @WrapOperation(method = "performEffect(Lnet/minecraft/world/entity/LivingEntity;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
                    remap = true), require = 1, allow = 1)
    private boolean createdelightcore$applyRespawnEffects(ServerPlayer player, MobEffectInstance hunger,
                                                         Operation<Boolean> original, @Local(argsOnly = true) int amplifier) {
        if (amplifier <= 0) {
            return original.call(player, hunger);
        }
        boolean regeneration = player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
        if (amplifier >= 2) {
            return player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1)) || regeneration;
        }
        return regeneration;
    }
}
