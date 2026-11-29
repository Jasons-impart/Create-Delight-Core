package io.github.jasonsimpart.mixin.mynethersdelight;

import com.soytutta.mynethersdelight.common.block.crops.PowderyCaneBlock;
import com.soytutta.mynethersdelight.common.registry.MNDBlocks;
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
import de.cadentem.quality_food.core.attachments.LevelData;

@Mixin(PowderyCaneBlock.class)
public class PowderyCaneBlockMixin {
    // 1.21.1 的 useItemOn 里 popResource 的常量池 owner 虽然还是 PowderyCaneBlock，
    // 但 @At(target=...) 解析不到（Mixin 报 Scanned 0 target(s)）。
    // 方法体内只有这一处掉落，改成整方法包夹，语义等价且不依赖调用点。
    @Inject(method = "useItemOn", at = @At("HEAD"))
    public void setDropData(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult result, CallbackInfoReturnable<ItemInteractionResult> cir) {
        BlockPos farmlandPos = pos.below();
        while (level.getBlockState(farmlandPos).is(MNDBlocks.POWDERY_CANE.get()))
            farmlandPos = farmlandPos.below();
        DropData.CURRENT.set(new DropData(LevelData.get(level, pos, true), state, player, level.getBlockState(farmlandPos), level, pos));
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    public void clearCropData(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        DropData.CURRENT.remove();
    }
}
