package io.github.jasonsimpart.mixin.neapolitan;

import com.teamabnormals.neapolitan.common.block.StrawberryBushBlock;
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
import de.cadentem.quality_food.core.attachments.LevelData;

@Mixin(StrawberryBushBlock.class)
public class StrawberryBushBlockMixin {
    @Inject(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lcom/teamabnormals/neapolitan/common/block/StrawberryBushBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"))
    public void setCropData(BlockState state, Level worldIn, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        DropData.CURRENT.set(new DropData(LevelData.get(worldIn, pos, true), state, player, worldIn.getBlockState(pos.below()), worldIn, pos));
    }
    @Inject(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lcom/teamabnormals/neapolitan/common/block/StrawberryBushBlock;popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", shift = At.Shift.AFTER))
    public void clearCropData(BlockState state, Level worldIn, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        DropData.CURRENT.remove();
    }
}
