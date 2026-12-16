package io.github.jasonsimpart.mixin.create_mechanical_spawner;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.oierbravo.create_mechanical_spawner.foundation.utility.LivingEntityHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mechanical spawner {@code addFreshEntity} skips {@code Mob#finalizeSpawn}.
 * Restore {@code MobSpawnType.SPAWNER} via {@link EventHooks#finalizeMobSpawn} so
 * MobCurrencyDrops anti-farm, ImprovedMobs {@code ignoreSpawner}, and vanilla gear/slime size apply.
 */
@Mixin(value = LivingEntityHelper.class, remap = false)
public abstract class LivingEntityHelperMixin {
    @WrapOperation(
            method = {"spawnLivingEntity", "spawnRandomLivingEntity"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z",
                    remap = false
            ),
            expect = 2
    )
    private static boolean createdelightcore$finalizeSpawnerSpawn(Level level, Entity entity, Operation<Boolean> original) {
        if (entity instanceof Mob mob && level instanceof ServerLevel serverLevel) {
            EventHooks.finalizeMobSpawn(
                    mob,
                    serverLevel,
                    serverLevel.getCurrentDifficultyAt(mob.blockPosition()),
                    MobSpawnType.SPAWNER,
                    null
            );
            if (mob.isSpawnCancelled()) {
                return false;
            }
        }
        return original.call(level, entity);
    }
}
