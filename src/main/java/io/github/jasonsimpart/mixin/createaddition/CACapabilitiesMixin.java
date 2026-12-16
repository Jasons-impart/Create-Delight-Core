package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.index.CACapabilities;
import io.github.jasonsimpart.compat.createaddition.SuperconductingConnectorBlockEntity;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CACapabilities.class, remap = false)
public abstract class CACapabilitiesMixin {
    @Inject(method = "register", at = @At("TAIL"))
    private static void createdelightcore$registerSuperconductingCapabilities(
            RegisterCapabilitiesEvent event,
            CallbackInfo ci
    ) {
        SuperconductingConnectorBlockEntity.registerCapabilities(event);
    }
}
