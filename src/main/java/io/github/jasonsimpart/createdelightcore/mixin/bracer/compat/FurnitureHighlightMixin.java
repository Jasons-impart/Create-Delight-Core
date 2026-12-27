package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.client.player.LocalPlayer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(remap = false, targets = {
        "com.mrcrayfish.furniture.refurbished.client.ForgeClientEvents"
})
public abstract class FurnitureHighlightMixin {
    @WrapOperation(method = "onDrawHighlight", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack cdc$wrench(LocalPlayer source, InteractionHand hand, Operation<ItemStack> call) {
        ItemStack original = call.call(source, hand);
        if (hand != InteractionHand.MAIN_HAND) return original;
        return BracerWrenches.substitute(source, BracerWrenches.CFMR, original);
    }
}
