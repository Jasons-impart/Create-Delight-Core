package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;

@Mixin(value = com.simibubi.create.content.contraptions.mounted.MinecartContraptionItem.class, remap = false)
public abstract class CartPickupMixin {
    @Redirect(method = "wrenchCanBeUsedToPickUpMinecartContraptions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_m_21120_(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return player.getItemInHand(hand);
        return BracerWrenches.substitute(player, BracerWrenches.CREATE, player.getItemInHand(hand));
    }

    @Redirect(method = "wrenchCanBeUsedToPickUpMinecartContraptions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_getItemInHand(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return player.getItemInHand(hand);
        return BracerWrenches.substitute(player, BracerWrenches.CREATE, player.getItemInHand(hand));
    }
}
