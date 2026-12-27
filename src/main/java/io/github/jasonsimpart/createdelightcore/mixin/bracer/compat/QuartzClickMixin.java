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
        "com.extendedae_plus.hooks.WrenchHook"
})
public abstract class QuartzClickMixin {
    @WrapOperation(method = "onPlayerLeftClickBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21205_()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack cdc$wrench(Player source, Operation<ItemStack> call) {
        ItemStack original = call.call(source);
        return BracerWrenches.substitute(source, BracerWrenches.AE, original);
    }
}
