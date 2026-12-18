package io.github.jasonsimpart.mixin.gateways;

import io.github.jasonsimpart.compat.iceandfire.IceAndFireDimensionSpawnGuard;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.shadowsoffire.gateways.item.GatePearlItem", remap = false)
public abstract class GatePearlItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true, remap = false)
    private void createdelightcore$restrictEternalColdGate(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (IceAndFireDimensionSpawnGuard.shouldBlockGatePearlUse(context.getLevel(), context.getItemInHand())) {
            if (!context.getLevel().isClientSide() && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(
                        Component.translatable("message.createdelightcore.gate_of_eternal_cold.mars_only")
                                .withStyle(ChatFormatting.RED),
                        true);
            }
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
