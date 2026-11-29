package io.github.jasonsimpart.mixin.farmersdelight;

import de.cadentem.quality_food.util.DropData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.block.TomatoBlock;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import de.cadentem.quality_food.core.attachments.LevelData;

/**
 * 1.21.1 的 Farmer's Delight 把番茄藤的右键收获逻辑上移到了父类 TomatoBlock#useWithoutItem，
 * TomatoVineBlock 自身不再有 use 方法，因此这里改为注入父类。
 */
@Mixin(value = TomatoBlock.class, remap = false)
public class TomatoVineBlockMixin {
    @Inject(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/block/TomatoBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"))
    public void setDropData(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        BlockPos blockPos = pos.below();
        while (level.getBlockState(blockPos).is(ModBlocks.TOMATO_CROP.get())) blockPos = blockPos.below();
        DropData.CURRENT.set(new DropData(LevelData.get(level, pos, true), state, player, level.getBlockState(blockPos), level, pos));
    }
    @Inject(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/block/TomatoBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", shift = At.Shift.AFTER))
    public void clearCropData(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        DropData.CURRENT.remove();
    }
}
