package io.github.jasonsimpart.compat.collectorsreap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Guard Collectors Reap fruit bush interactions against orphaned upper halves.
 *
 * <p>Collectors Reap {@code FruitBushBlock.useBush} replaces the interacted state with the block
 * below for an upper half, then reads {@code AGE} unconditionally. If the lower half is missing or
 * replaced (air, dirt, another block), {@code getValue(AGE)} throws {@link IllegalArgumentException}
 * on right-click. Skip the interaction when the lower block is not the same fruit bush block.
 */
public final class FruitBushBlockGuard {
    private FruitBushBlockGuard() {
    }

    public static boolean shouldBlockOrphanedUpperHalf(boolean hasHalfProperty, boolean isUpperHalf, boolean belowMatchesBlock) {
        return hasHalfProperty && isUpperHalf && !belowMatchesBlock;
    }

    public static boolean shouldBlockOrphanedUpperHalf(Level level, BlockPos pos, BlockState state) {
        if (state == null || !state.hasProperty(DoublePlantBlock.HALF)) {
            return false;
        }
        boolean isUpperHalf = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
        if (!isUpperHalf) {
            return false;
        }
        BlockState belowState = level.getBlockState(pos.below());
        boolean belowMatchesBlock = belowState != null && belowState.is(state.getBlock());
        return shouldBlockOrphanedUpperHalf(true, true, belowMatchesBlock);
    }
}
