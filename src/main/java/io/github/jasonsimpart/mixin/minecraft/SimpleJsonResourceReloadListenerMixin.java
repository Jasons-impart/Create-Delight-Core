package io.github.jasonsimpart.mixin.minecraft;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import io.github.jasonsimpart.compat.unification.ItemUnification;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SimpleJsonResourceReloadListener.class)
public class SimpleJsonResourceReloadListenerMixin {
    private static final Gson CDC_FALLBACK_GSON = new Gson();

    @ModifyVariable(method = "scanDirectory", at = @At("HEAD"), argsOnly = true, index = 2)
    private static Gson createdelightcore$useFallbackGson(Gson gson) {
        return gson == null ? CDC_FALLBACK_GSON : gson;
    }

    @Inject(method = "scanDirectory", at = @At("TAIL"))
    private static void createdelightcore$rewriteUnifiedEntries(ResourceManager resourceManager, String directory,
                                                                Gson gson,
                                                                Map<ResourceLocation, JsonElement> elements,
                                                                CallbackInfo ci) {
        if (ItemUnification.isRecipeOrLootDirectory(directory)) {
            ItemUnification.rewriteScannedEntries(directory, resourceManager, elements);
        }
    }
}
