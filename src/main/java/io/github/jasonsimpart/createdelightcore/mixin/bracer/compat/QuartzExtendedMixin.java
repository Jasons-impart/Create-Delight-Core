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
        "com.glodblock.github.extendedae.common.blocks.BlockExPatternProvider"
})
public abstract class QuartzExtendedMixin {
    @ModifyVariable(method = "check", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack cdc$side(ItemStack original, @Local(argsOnly = true) Player player) {
        return original == player.getMainHandItem()
                ? BracerWrenches.substitute(player, BracerWrenches.AE, original) : original;
    }
}
