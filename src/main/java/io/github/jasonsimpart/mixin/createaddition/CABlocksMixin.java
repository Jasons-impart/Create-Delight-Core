package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.index.CABlocks;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CABlocks.class, remap = false)
public abstract class CABlocksMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$registerSuperconductingConnector(CallbackInfo ci) {
        SuperconductingCompat.registerBlocks();
    }
}
