package io.github.jasonsimpart.mixin.sollimepie;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.jia.sollimepie.tracking.FoodTracker", remap = false)
public abstract class FoodTrackerMixin {
    @Inject(
            method = "updateFoodList(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private static void createdelightcore$skipDyingPlayer(Item food, Player player, CallbackInfo ci) {
        if (player.isDeadOrDying()) {
            ci.cancel();
        }
    }
}
