package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.player.LocalPlayer;

@Mixin(value = com.mrcrayfish.furniture.refurbished.client.ForgeClientEvents.class, remap = false)
public abstract class FurnitureClickMixin {
    @Redirect(method = "onKeyTriggered", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;m_21205_()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_m_21205_(LocalPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }

    @Redirect(method = "onKeyTriggered", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_getMainHandItem(LocalPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }
}
