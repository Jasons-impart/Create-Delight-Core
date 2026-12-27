package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(remap = false, targets = {
        "gripe._90.megacells.block.MEGAPatternProviderBlock",
        "com.extendedae_plus.content.ae2.MirrorPatternProviderBlock"
})
public abstract class QuartzPatternsMixin {
    @ModifyVariable(method = "onActivated", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack cdc$side(ItemStack original, @Local(argsOnly = true) Player player,
                               @Local(argsOnly = true) InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND
                ? BracerWrenches.substitute(player, BracerWrenches.AE, original) : original;
    }
}
