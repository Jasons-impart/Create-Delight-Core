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
        "com.simibubi.create.foundation.blockEntity.behaviour.edgeInteraction.EdgeInteractionRenderer",
        "com.simibubi.create.content.decoration.girder.GirderWrenchBehavior",
        "dev.hail.create_fantasizing.block.sturdy_girder.SturdyGirderWrenchBehavior",
        "com.kipti.bnb.content.weathered_girder.WeatheredGirderWrenchBehaviour",
        "com.jesz.createdieselgenerators.content.andesite_girder.AndesiteGirderWrenchBehaviour",
        "com.simibubi.create.content.contraptions.chassis.ChassisRangeDisplay",
        "com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler",
        "com.simibubi.create.content.logistics.depot.EjectorTargetHandler",
        "com.yision.fluidlogistics.content.equipment.mechanicalFluidGun.client.MechanicalFluidGunWrenchTargetHandler"
})
public abstract class WrenchPreviewMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack cdc$wrench(Player source, Operation<ItemStack> call) {
        ItemStack original = call.call(source);
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
