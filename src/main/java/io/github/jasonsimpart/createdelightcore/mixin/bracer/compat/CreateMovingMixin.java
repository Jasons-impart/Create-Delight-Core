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
        "com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour",
        "com.simibubi.create.content.kinetics.deployer.DeployerMovingInteraction",
        "com.railwayteam.railways.content.handcar.HandcarControlsInteractionBehaviour",
        "de.mrjulsen.crn.block.blockentity.AdvancedDisplayInteractionBehaviour",
        "com.simibubi.create.content.contraptions.AbstractContraptionEntity"
})
public abstract class CreateMovingMixin {
    @WrapOperation(method = "handlePlayerInteraction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cdc$wrench(Player source, InteractionHand hand, Operation<ItemStack> call) {
        ItemStack original = call.call(source, hand);
        if (hand != InteractionHand.MAIN_HAND) return original;
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
