package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopeworldliquor;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.bmt.kaleidoscope_world_liquor.event.effect.BeheadingEvent", remap = false)
public abstract class BeheadingBossMixin {
    @Unique
    private static final String CREATEDELIGHTCORE_BEHEADING_PROCESSING = "kaleidoscope_world_liquor_beheading_processing";

    @ModifyExpressionValue(method = "onLivingAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;is(Lnet/minecraft/tags/TagKey;)Z", remap = true),
            require = 1, allow = 1)
    private static boolean createdelightcore$includeBossesInRoll(boolean isBoss, @Share("isBoss") LocalBooleanRef boss) {
        boss.set(isBoss);
        return false;
    }

    // The second getPersistentData is reached only after the original roll succeeds.
    @Inject(method = "onLivingAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getPersistentData()Lnet/minecraft/nbt/CompoundTag;", ordinal = 1),
            cancellable = true, require = 1, allow = 1)
    private static void createdelightcore$damageProtectedTarget(LivingAttackEvent event, CallbackInfo ci,
                                                               @Share("isBoss") LocalBooleanRef boss) {
        LivingEntity target = event.getEntity();
        if (!boss.get() && target.getMaxHealth() <= 200.0F) return;

        LivingEntity attacker = (LivingEntity) event.getSource().getEntity();
        var damageSources = attacker.damageSources();
        var source = attacker instanceof Player player ? damageSources.playerAttack(player) : damageSources.mobAttack(attacker);
        var data = target.getPersistentData();
        event.setCanceled(true);
        data.putBoolean(CREATEDELIGHTCORE_BEHEADING_PROCESSING, true);
        try {
            target.hurt(source, target.getHealth() * 0.1F);
        } finally {
            data.remove(CREATEDELIGHTCORE_BEHEADING_PROCESSING);
        }
        ci.cancel();
    }
}
