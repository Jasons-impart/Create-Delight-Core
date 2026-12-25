package io.github.jasonsimpart.compat.create;

import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.foundation.utility.BlockHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.util.DropData;
import io.github.jasonsimpart.content.quality.harvest.QualityHarvestAutomationContext;
import net.brdle.collectorsreap.common.block.FruitBushBlock;
import net.brdle.collectorsreap.common.block.LimeBushBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * 让动力收割机可以收 Collectors' Reap 的双格果丛（青柠、石榴），
 * 对应 1.20.1 的 CreateDelightCoreHarvesterMovementBehaviorExtensions#harvestCollectorsReapFruitBush。
 */
public class FruitBushHarvesterBehaviour extends HarvesterMovementBehaviour {
    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        Level level = context.world;
        if (level.isClientSide()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof FruitBushBlock fruitBush) || state.getValue(FruitBushBlock.STUNTED)) {
            return;
        }

        BlockPos lowerPos = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        BlockPos upperPos = lowerPos.above();
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!lowerState.is(state.getBlock())
                || lowerState.getValue(DoublePlantBlock.HALF) != DoubleBlockHalf.LOWER
                || lowerState.getValue(FruitBushBlock.STUNTED)) {
            return;
        }

        boolean replant = AllConfigs.server().kinetics.harvesterReplants.get();
        boolean partial = AllConfigs.server().kinetics.harvestPartiallyGrown.get();
        int age = lowerState.getValue(FruitBushBlock.AGE);
        int maxAge = fruitBush.getMaxAge();
        if (age <= 0 || (!partial && age < maxAge)) {
            return;
        }

        QualityHarvestAutomationContext.HarvestData previousHarvest =
                QualityHarvestAutomationContext.push(context, lowerPos, lowerState);
        DropData previousDropData = DropData.CURRENT.get();
        DropData.CURRENT.set(new DropData(
                LevelData.get(level, lowerPos, true),
                lowerState,
                null,
                level.getBlockState(lowerPos.below()),
                level,
                lowerPos));
        try {
            if (age >= maxAge) {
                int baseCount = fruitBush instanceof LimeBushBlock ? 2 : 1;
                ItemStack fruit = new ItemStack(fruitBush.getFruit(), baseCount + level.random.nextInt(2));
                dropWithQuality(context, fruit);

                if (replant) {
                    BlockState upperState = level.getBlockState(upperPos);
                    if (!upperState.is(lowerState.getBlock())) {
                        upperState = lowerState.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
                    }

                    level.setBlock(lowerPos, lowerState
                            .setValue(FruitBushBlock.AGE, 2)
                            .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 2);
                    level.setBlock(upperPos, upperState
                            .setValue(FruitBushBlock.AGE, 2)
                            .setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 2);
                    level.playSound(null, lowerPos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                            SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
                    return;
                }
            }

            if (partial || age >= maxAge) {
                BlockHelper.destroyBlock(level, upperPos, 1, stack -> dropWithQuality(context, stack));
                BlockHelper.destroyBlock(level, lowerPos, 1, stack -> dropWithQuality(context, stack));
            }
        } finally {
            if (previousDropData == null) {
                DropData.CURRENT.remove();
            } else {
                DropData.CURRENT.set(previousDropData);
            }
            QualityHarvestAutomationContext.pop(previousHarvest);
        }
    }

    private void dropWithQuality(MovementContext context, ItemStack stack) {
        QualityHarvestAutomationContext.applyQuality(stack);
        dropItem(context, stack);
    }
}
