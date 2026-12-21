package io.github.jasonsimpart.mixin.alexsmobs;

import io.github.jasonsimpart.compat.alexsmobs.BaldEagleChunkTickets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Alex's Mobs falconry forces a 3x3 of chunks with
 * {@code ServerLevel.setChunkForced(..., true)} and never releases them.
 * Replace that with short-lived region tickets; see
 * {@link BaldEagleChunkTickets}.
 */
@Pseudo
@Mixin(targets = "com.alexsmobsup.entity.EntityBaldEagle", remap = false)
public abstract class BaldEagleChunkTicketMixin {
    @Shadow(remap = false)
    private int lastPlayerControlTime;

    @Inject(
            method = "loadChunkOnServer(Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 1
    )
    private void createdelightcore$useTemporaryChunkTickets(BlockPos center, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            BaldEagleChunkTickets.refresh(serverLevel, self.getUUID(), center.getX(), center.getZ());
        }
        ci.cancel();
    }

    @Inject(
            method = "tick()V",
            at = @At("RETURN"),
            remap = false,
            require = 1
    )
    private void createdelightcore$releaseTicketsWhenControlEnds(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel && this.lastPlayerControlTime <= 0) {
            BaldEagleChunkTickets.release(serverLevel, self.getUUID());
        }
    }

    @Inject(
            method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/TamableAnimal;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"
            ),
            remap = false,
            require = 1
    )
    private void createdelightcore$releaseTicketsOnRemove(RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            BaldEagleChunkTickets.release(serverLevel, self.getUUID());
        }
    }
}
