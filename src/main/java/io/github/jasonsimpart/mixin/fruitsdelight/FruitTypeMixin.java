package io.github.jasonsimpart.mixin.fruitsdelight;

import dev.xkmc.fruitsdelight.init.food.FruitType;
import io.github.jasonsimpart.compat.fruitsdelight.CustomFDFruits;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FruitType.class, remap = false)
public abstract class FruitTypeMixin {
    // 1.21.1 的 fruitsdelight 只剩 getJello，getJelly 已被上游删除。
    @Inject(method = "getJello()Lnet/minecraft/world/item/Item;", at = @At("HEAD"), cancellable = true, require = 0)
    private void createdelightcore$getCustomJello(CallbackInfoReturnable<Item> cir) {
        CustomFDFruits.getJello((FruitType) (Object) this).ifPresent(cir::setReturnValue);
    }
}
