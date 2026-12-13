package io.github.jasonsimpart.createdelightcore.mixin.lightmanscurrency;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(MerchantScreen.class)
public abstract class MerchantScreenMixin {
    // Vanilla draws both counts on the current icon. Never label an old copper amount as gold.
    @ModifyArgs(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/MerchantScreen;renderAndDecorateCostA(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;II)V"),
            require = 1)
    private void createdelightcore$avoidMixedDenominations(Args args) {
        ItemStack current = args.get(1);
        ItemStack base = args.get(2);
        if (current.getItem() != base.getItem()) {
            args.set(2, current);
        }
    }
}
