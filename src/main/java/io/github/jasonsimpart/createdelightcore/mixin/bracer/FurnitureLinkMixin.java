package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.entity.player.Player;

@Mixin(value = com.mrcrayfish.furniture.refurbished.electricity.LinkManager.class, remap = false)
public abstract class FurnitureLinkMixin {
    @Redirect(method = "onPlayerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc_m_21205_(Player player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }

    @Redirect(method = "onPlayerTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc_getMainHandItem(Player player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }
}
