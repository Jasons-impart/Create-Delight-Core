package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorInteractionHandler", remap = false)
public abstract class WrenchChainMixin {
    @ModifyExpressionValue(method = "clientTick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/player/LocalPlayer;m_21093_(Ljava/util/function/Predicate;)Z"))
    private static boolean cdc$chain(boolean original) {
        return original || !BracerWrenches.substitute(Minecraft.getInstance().player,
                BracerWrenches.CREATE, ItemStack.EMPTY).isEmpty();
    }
}
