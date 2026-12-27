package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.entity.player.Player;

@Mixin(value = com.simibubi.create.content.equipment.wrench.WrenchItem.class, remap = false)
public abstract class CartAttackMixin {
    @Redirect(method = "wrenchInstaKillsMinecarts", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_m_21205_(Player player) {
        return BracerWrenches.substitute(player, BracerWrenches.CREATE, player.getMainHandItem());
    }

    @Redirect(method = "wrenchInstaKillsMinecarts", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private static ItemStack cdc_getMainHandItem(Player player) {
        return BracerWrenches.substitute(player, BracerWrenches.CREATE, player.getMainHandItem());
    }
}
