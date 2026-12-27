package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.player.LocalPlayer;

@Mixin(value = com.mrcrayfish.furniture.refurbished.client.LinkHandler.class, remap = false)
public abstract class FurnitureTargetMixin {
    @Redirect(method = "updateHitResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;m_21205_()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc_m_21205_(LocalPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }

    @Redirect(method = "updateHitResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc_getMainHandItem(LocalPlayer player) {
        return BracerWrenches.substitute(player, BracerWrenches.CFMR, player.getMainHandItem());
    }
    @org.spongepowered.asm.mixin.injection.Inject(method = "isHoldingWrench", at = @At("RETURN"), cancellable = true)
    private static void cdc$holding(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && !BracerWrenches.substitute(net.minecraft.client.Minecraft.getInstance().player,
                BracerWrenches.CFMR, ItemStack.EMPTY).isEmpty()) cir.setReturnValue(true);
    }
}
