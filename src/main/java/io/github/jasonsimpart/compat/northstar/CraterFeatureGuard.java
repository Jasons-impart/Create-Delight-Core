package io.github.jasonsimpart.compat.northstar;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Skip crater floor blocks that would immediately fall during worldgen.
 *
 * <p>Northstar {@code CraterFeature.placeColumnBelow} writes {@code blockProvider}
 * states (including {@code moon_sand}) without checking support. Unsupported
 * falling blocks then tick as entities and can crash or stall generation.
 */
public final class CraterFeatureGuard {
    private CraterFeatureGuard() {
    }

    public static boolean shouldSkipUnsupportedFallingPlacement(boolean isFallingBlock, boolean belowIsFree) {
        return isFallingBlock && belowIsFree;
    }

    public static boolean shouldSkipUnsupportedFallingBlock(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof FallingBlock)) {
            return false;
        }
        return shouldSkipUnsupportedFallingPlacement(true, FallingBlock.isFree(level.getBlockState(pos.below())));
    }
}
