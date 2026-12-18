package io.github.jasonsimpart.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.entity.item.BeholderEyeEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.compat.alexscaves.BeholderEyeChunkReleaser;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks every forced chunk ticket loaded by the beholder eye and releases it
 * with the matching tick flag. This also releases the player chunk that
 * upstream {@code loadChunksAround(false)} skips when the using player is
 * offline, has been cleared, or has moved to another chunk.
 */
@Mixin(value = BeholderEyeEntity.class, remap = false)
public abstract class BeholderEyeEntityMixin implements BeholderEyeChunkReleaser {
    @Shadow(remap = false)
    private boolean loadingChunks;

    @Shadow(remap = false)
    protected abstract void loadChunksAround(boolean load);

    @Unique
    private final Set<Long> createdelightcore$forcedChunks = new HashSet<>();

    @Unique
    private ResourceKey<Level> createdelightcore$forcedDimension;

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/resources/ResourceLocation;)Lnet/neoforged/neoforge/common/world/chunk/TicketController;"
            ),
            require = 1
    )
    private static TicketController createdelightcore$attachLoadingValidation(ResourceLocation id) {
        return new TicketController(id, (level, ticketHelper) -> {
            for (UUID owner : Set.copyOf(ticketHelper.getEntityTickets().keySet())) {
                ticketHelper.removeAllTickets(owner);
            }
        });
    }

    @WrapOperation(
            method = "loadChunksAround(Z)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/common/world/chunk/TicketController;forceChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;IIZZ)Z"
            ),
            require = 2
    )
    private boolean createdelightcore$trackForcedChunks(
            TicketController controller,
            ServerLevel level,
            Entity owner,
            int chunkX,
            int chunkZ,
            boolean add,
            boolean ticking,
            Operation<Boolean> original
    ) {
        long packed = ChunkPos.asLong(chunkX, chunkZ);
        if (add) {
            if (this.createdelightcore$forcedDimension != null
                    && !this.createdelightcore$forcedDimension.equals(level.dimension())
                    && !this.createdelightcore$forcedChunks.isEmpty()) {
                ServerLevel oldLevel = level.getServer() != null
                        ? level.getServer().getLevel(this.createdelightcore$forcedDimension)
                        : null;
                if (oldLevel != null) {
                    for (long oldPacked : this.createdelightcore$forcedChunks) {
                        controller.forceChunk(
                                oldLevel,
                                owner,
                                ChunkPos.getX(oldPacked),
                                ChunkPos.getZ(oldPacked),
                                false,
                                true
                        );
                    }
                }
                this.createdelightcore$forcedChunks.clear();
            }
            this.createdelightcore$forcedDimension = level.dimension();
            this.createdelightcore$forcedChunks.add(packed);
        } else {
            if (this.createdelightcore$forcedDimension == null
                    || this.createdelightcore$forcedDimension.equals(level.dimension())) {
                this.createdelightcore$forcedChunks.remove(packed);
            }
        }
        return original.call(controller, level, owner, chunkX, chunkZ, add, true);
    }

    @Override
    public void createdelightcore$releaseForcedChunks(ServerLevel leavingLevel) {
        if (!this.loadingChunks && this.createdelightcore$forcedChunks.isEmpty()) {
            return;
        }
        this.loadingChunks = false;
        this.loadChunksAround(false);
        if (this.createdelightcore$forcedChunks.isEmpty()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        ServerLevel targetLevel = leavingLevel;
        if (this.createdelightcore$forcedDimension != null && leavingLevel.getServer() != null) {
            ServerLevel trackedLevel = leavingLevel.getServer().getLevel(this.createdelightcore$forcedDimension);
            if (trackedLevel != null) {
                targetLevel = trackedLevel;
            }
        }
        for (long packed : this.createdelightcore$forcedChunks) {
            BeholderEyeEntity.TICKET_CONTROLLER.forceChunk(
                    targetLevel,
                    self,
                    ChunkPos.getX(packed),
                    ChunkPos.getZ(packed),
                    false,
                    true
            );
        }
        this.createdelightcore$forcedChunks.clear();
        this.createdelightcore$forcedDimension = null;
    }

    @Inject(method = "loadChunksAround(Z)V", at = @At("RETURN"), require = 1)
    private void createdelightcore$releaseTrackedChunks(boolean load, CallbackInfo ci) {
        if (load || this.createdelightcore$forcedChunks.isEmpty()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (!(self.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerLevel targetLevel = serverLevel;
        if (this.createdelightcore$forcedDimension != null && serverLevel.getServer() != null) {
            ServerLevel trackedLevel = serverLevel.getServer().getLevel(this.createdelightcore$forcedDimension);
            if (trackedLevel != null) {
                targetLevel = trackedLevel;
            }
        }
        for (long packed : this.createdelightcore$forcedChunks) {
            BeholderEyeEntity.TICKET_CONTROLLER.forceChunk(
                    targetLevel,
                    self,
                    ChunkPos.getX(packed),
                    ChunkPos.getZ(packed),
                    false,
                    true
            );
        }
        this.createdelightcore$forcedChunks.clear();
        this.createdelightcore$forcedDimension = null;
    }

    @Inject(
            method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V",
            at = @At("HEAD"),
            require = 1
    )
    private void createdelightcore$releaseChunksOnRemove(RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level() instanceof ServerLevel serverLevel) {
            this.createdelightcore$releaseForcedChunks(serverLevel);
        }
    }
}
