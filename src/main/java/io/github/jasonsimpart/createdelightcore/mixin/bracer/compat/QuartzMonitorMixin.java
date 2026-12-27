package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.player.Inventory;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(remap = false, targets = {
        "appeng.parts.reporting.AbstractReportingPart"
})
public abstract class QuartzMonitorMixin {
    @WrapOperation(method = "onPartActivate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;m_36056_()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cdc$wrench(Inventory source, Operation<ItemStack> call,
                                  @Local(argsOnly = true) InteractionHand hand) {
        ItemStack original = call.call(source);
        if (hand != InteractionHand.MAIN_HAND) return original;
        return BracerWrenches.substitute(source.player, BracerWrenches.AE, original);
    }
}
