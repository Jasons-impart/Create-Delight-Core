package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.index.CAItems;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CAItems.class, remap = false)
public abstract class CAItemsMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$registerSuperconductingItems(CallbackInfo ci) {
        SuperconductingCompat.registerItems();
    }
}
