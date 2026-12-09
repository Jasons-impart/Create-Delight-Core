package io.github.jasonsimpart.mixin.iceandfire;

import com.iafenvoy.iceandfire.world.feature.SeaSerpentSpawnFeature;
import io.github.jasonsimpart.compat.iceandfire.IceAndFireWorldgenEntityGuard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.WorldGenLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Worldgen {@code addFreshEntity} bypasses {@code FinalizeSpawnEvent}.
 * Pack datapack retargets {@code #iceandfire:entity_gen/sea_serpent}; this mixin keeps the dimension veto.
 */
@Mixin(value = SeaSerpentSpawnFeature.class, remap = false)
public abstract class SeaSerpentSpawnFeatureMixin {
    @Redirect(
            method = "place",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/WorldGenLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")
    )
    private boolean cdc$guardSeaSerpentWorldgenSpawn(WorldGenLevel level, Entity entity) {
        return IceAndFireWorldgenEntityGuard.addFreshEntityIfSafe(level, entity);
    }
}
