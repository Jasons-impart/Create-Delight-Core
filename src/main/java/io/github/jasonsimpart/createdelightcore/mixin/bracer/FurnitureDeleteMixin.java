package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.server.level.ServerPlayer;

@Mixin(value = com.mrcrayfish.furniture.refurbished.network.play.ServerPlayHandler.class, remap = false)
public abstract class FurnitureDeleteMixin {
    @Redirect(method = "handleMessageDeleteLink", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;m_21205_()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_m_21205_(ServerPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }

    @Redirect(method = "handleMessageDeleteLink", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_getMainHandItem(ServerPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }
}
