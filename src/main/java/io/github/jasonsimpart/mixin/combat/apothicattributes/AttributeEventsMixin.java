package io.github.jasonsimpart.mixin.combat.apothicattributes;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.impl.AttributeEvents;
import dev.shadowsoffire.apothic_attributes.payload.CritParticlePayload;
import io.github.jasonsimpart.Config;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把暴击改成「可叠加多次」的算法。
 * <p>
 * 1.21.1 侧的 ApothicAttributes 2.11 去掉了 {@code AttributesLib.CHANNEL} 与
 * {@code PacketDistro}，粒子包改成 CustomPacketPayload + NeoForge 的
 * {@code PacketDistributor}；这里同步到 {@code CritParticlePayload}。
 */
@Mixin(value = AttributeEvents.class, remap = false)
public abstract class AttributeEventsMixin {
    @Inject(method = "apothCriticalStrike", at = @At("HEAD"), cancellable = true, require = 1)
    private void createdelightcore$useAdditiveMulticrit(LivingIncomingDamageEvent event, CallbackInfo ci) {
        if (!Config.ENABLE_ADDITIVE_MULTICRIT.get()) {
            return;
        }

        Entity sourceEntity = event.getSource().getEntity();
        if (!(sourceEntity instanceof LivingEntity attacker)) {
            ci.cancel();
            return;
        }

        double critChance = attacker.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE);
        float critDamage = (float) attacker.getAttributeValue(ALObjects.Attributes.CRIT_DAMAGE);
        RandomSource random = event.getEntity().getRandom();
        float originalDamage = event.getAmount();
        float modifiedDamage = originalDamage;
        boolean didCrit = false;

        while (random.nextFloat() <= critChance && critDamage > 1.0F) {
            critChance--;
            modifiedDamage += originalDamage * (critDamage - 1.0F);
            critDamage *= 0.85F;
            didCrit = true;
        }

        event.setAmount(modifiedDamage);
        if (didCrit && !attacker.level().isClientSide) {
            PacketDistributor.sendToPlayersTrackingEntity(
                    event.getEntity(),
                    new CritParticlePayload(event.getEntity().getId())
            );
        }
        ci.cancel();
    }
}
