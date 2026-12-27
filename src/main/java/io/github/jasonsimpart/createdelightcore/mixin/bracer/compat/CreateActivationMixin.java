package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(remap = false, targets = {
        "com.simibubi.create.foundation.blockEntity.behaviour.edgeInteraction.EdgeInteractionHandler",
        "com.simibubi.create.content.redstone.link.LinkHandler",
        "io.github.jasonsimpart.createutilitiesj.voidlink.VoidLinkHandler",
        "fr.lucreeper74.createmetallurgy.content.blocks.light_bulb.network.address.NetworkAddressHandler",
        "com.simibubi.create.content.kinetics.crank.ValveHandleBlock"
})
public abstract class CreateActivationMixin {
    @WrapOperation(method = "onBlockActivated", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack cdc$wrench(Player source, InteractionHand hand, Operation<ItemStack> call) {
        ItemStack original = call.call(source, hand);
        if (hand != InteractionHand.MAIN_HAND) return original;
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
