package io.github.jasonsimpart.mixin.mynethersdelight;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.soytutta.mynethersdelight.common.block.crops.PowderyCannonBlock;
import com.soytutta.mynethersdelight.common.registry.MNDBlocks;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.util.DropData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PowderyCannonBlock.class, remap = false)
public abstract class PowderyCannonBlockMixin {
    @Inject(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/soytutta/mynethersdelight/common/block/crops/PowderyCannonBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"
            )
    )
    private void createdelightcore$pushDropData(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult result,
            CallbackInfoReturnable<ItemInteractionResult> cir,
            @Share("createdelightcore$dropData") LocalRef<DropData> previous
    ) {
        BlockPos farmlandPos = pos.below();
        while (level.getBlockState(farmlandPos).is(MNDBlocks.POWDERY_CANNON.get())) {
            farmlandPos = farmlandPos.below();
        }
        previous.set(DropData.push(DropData.create(
                LevelData.get(level, pos, true), state, player,
                level.getBlockState(farmlandPos), level, pos)));
    }

    @Inject(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/soytutta/mynethersdelight/common/block/crops/PowderyCannonBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void createdelightcore$popDropData(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult result,
            CallbackInfoReturnable<ItemInteractionResult> cir,
            @Share("createdelightcore$dropData") LocalRef<DropData> previous
    ) {
        DropData.pop(previous.get());
    }
}
