package io.github.jasonsimpart.compat.alexscaves;

import net.minecraft.server.level.ServerLevel;

/**
 * Implemented by the beholder eye mixin so Core can release its forced chunks
 * when the entity leaves a level without importing Alex's Caves types.
 */
public interface BeholderEyeChunkReleaser {
    void createdelightcore$releaseForcedChunks(ServerLevel leavingLevel);
}
