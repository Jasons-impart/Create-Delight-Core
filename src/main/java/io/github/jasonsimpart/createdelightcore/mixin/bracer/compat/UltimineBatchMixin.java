package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(remap = false, targets = {
        "io.github.chaosunity.createultimine.RightClickHandlers"
})
public abstract class UltimineBatchMixin {
    @WrapOperation(method = "onWrenchUse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cdc$wrench(ServerPlayer source, InteractionHand hand, Operation<ItemStack> call) {
        ItemStack original = call.call(source, hand);
        if (hand != InteractionHand.MAIN_HAND) return original;
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
