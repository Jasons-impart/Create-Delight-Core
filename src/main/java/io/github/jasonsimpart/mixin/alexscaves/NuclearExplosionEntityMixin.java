package io.github.jasonsimpart.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.entity.item.NuclearExplosionEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Keeps the forced-chunk tick flag stable across load and release so the
 * removal path releases the same {@code ENTITY_TICKING} ticket created at
 * load time.
 */
@Mixin(value = NuclearExplosionEntity.class, remap = false)
public abstract class NuclearExplosionEntityMixin {
    @ModifyArg(
            method = "loadChunksAround(Z)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/common/world/chunk/TicketController;forceChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;IIZZ)Z"
            ),
            index = 5,
            require = 1
    )
    private static boolean createdelightcore$keepTickingFlag(boolean ticking) {
        return true;
    }
}
