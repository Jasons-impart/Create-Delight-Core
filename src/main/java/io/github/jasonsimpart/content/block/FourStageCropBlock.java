package io.github.jasonsimpart.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Four-stage crop (ages 0-3) used by the gray cotton and artemisia argyi crops.
 * Bonemeal always advances the crop by one or two stages instead of rolling a zero-step dud.
 */
public class FourStageCropBlock extends CropBlock {
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    private final Supplier<? extends ItemLike> seedSupplier;
    private final VoxelShape[] shapes;

    public FourStageCropBlock(BlockBehaviour.Properties properties, Supplier<? extends ItemLike> seedSupplier, VoxelShape[] shapes) {
        super(properties);
        this.seedSupplier = Objects.requireNonNull(seedSupplier, "seedSupplier");
        this.shapes = Objects.requireNonNull(shapes, "shapes").clone();
        if (this.shapes.length != MAX_AGE + 1) {
            throw new IllegalArgumentException("FourStageCropBlock requires " + (MAX_AGE + 1) + " shapes, got " + this.shapes.length);
        }
        for (VoxelShape shape : this.shapes) {
            Objects.requireNonNull(shape, "shapes element");
        }
    }

    @Override
    public IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    public ItemLike getBaseSeedId() {
        return seedSupplier.get();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[getAge(state)];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return Mth.nextInt(level.random, 1, 2);
    }
}
