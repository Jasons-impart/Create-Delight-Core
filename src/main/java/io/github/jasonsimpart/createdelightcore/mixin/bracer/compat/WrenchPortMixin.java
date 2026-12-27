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
        "com.simibubi.create.content.logistics.packagePort.PackagePortTargetSelectionHandler"
})
public abstract class WrenchPortMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;m_21205_()Lnet/minecraft/world/item/ItemStack;", ordinal = 1))
    private static ItemStack cdc$wrench(LocalPlayer source, Operation<ItemStack> call) {
        ItemStack original = call.call(source);
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
