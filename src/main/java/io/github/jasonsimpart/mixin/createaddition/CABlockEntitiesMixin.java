package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.index.CABlockEntities;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CABlockEntities.class, remap = false)
public abstract class CABlockEntitiesMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$registerSuperconductingConnector(CallbackInfo ci) {
        SuperconductingCompat.registerBlockEntities();
    }
}
