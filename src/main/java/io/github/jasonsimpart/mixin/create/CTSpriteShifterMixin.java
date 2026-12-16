package io.github.jasonsimpart.mixin.create;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(value = CTSpriteShifter.class, remap = false)
public abstract class CTSpriteShifterMixin {
    @Shadow
    @Final
    @Mutable
    private static Map<String, CTSpriteShiftEntry> ENTRY_CACHE;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$concurrentEntryCache(CallbackInfo ci) {
        ENTRY_CACHE = new ConcurrentHashMap<>(ENTRY_CACHE);
    }

    @WrapMethod(method = "getCT")
    private static CTSpriteShiftEntry createdelightcore$syncGetCT(
            CTType type,
            ResourceLocation originalTexture,
            ResourceLocation connectedTexture,
            Operation<CTSpriteShiftEntry> original
    ) {
        synchronized (ENTRY_CACHE) {
            return original.call(type, originalTexture, connectedTexture);
        }
    }
}
