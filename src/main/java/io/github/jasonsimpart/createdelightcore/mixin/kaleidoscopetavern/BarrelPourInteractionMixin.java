package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.BarrelBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelPour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = BarrelBlock.class, remap = false)
public abstract class BarrelPourInteractionMixin {
    @Inject(method = "use", remap = true, cancellable = true,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/blockentity/brew/BarrelBlockEntity;addIngredient(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"))
    private void createdelightcore$pourBeforeAddingIngredient(BlockState state, Level level, BlockPos pos, Player player,
                                                             InteractionHand hand, BlockHitResult hit,
                                                             CallbackInfoReturnable<InteractionResult> cir,
                                                             @Local BarrelBlockEntity barrel, @Local ItemStack held) {
        if (TavernBarrelPour.findRecipe(level, held) == null) return;

        if (level.isClientSide || barrel.addFluid(player, held)) {
            cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
        } else {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
