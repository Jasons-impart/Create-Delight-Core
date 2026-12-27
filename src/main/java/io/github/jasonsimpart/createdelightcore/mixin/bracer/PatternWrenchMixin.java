package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = appeng.block.crafting.PatternProviderBlock.class, remap = false)
public abstract class PatternWrenchMixin {
    @ModifyVariable(method = "onActivated", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack cdc$side(ItemStack original, @Local(argsOnly = true) Player player,
                               @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND
                ? BracerWrenches.substitute(player, BracerWrenches.AE, original) : original;
    }
}
