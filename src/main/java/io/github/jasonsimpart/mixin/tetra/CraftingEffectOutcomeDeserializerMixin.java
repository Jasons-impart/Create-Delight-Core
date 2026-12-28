package io.github.jasonsimpart.mixin.tetra;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.jasonsimpart.compat.tetra.DeferredApplyEnchantmentOutcome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import se.mickelus.tetra.craftingeffect.outcome.CraftingEffectOutcome;

import java.lang.reflect.Type;

@Mixin(value = CraftingEffectOutcome.Deserializer.class, remap = false)
public abstract class CraftingEffectOutcomeDeserializerMixin {
    @Inject(
            method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lse/mickelus/tetra/craftingeffect/outcome/CraftingEffectOutcome;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void createdelightcore$deferApplyEnchantments(JsonElement json, Type typeOfT, JsonDeserializationContext context,
                                                         CallbackInfoReturnable<CraftingEffectOutcome> cir) {
        if (json == null || !json.isJsonObject()) {
            return;
        }
        JsonObject object = json.getAsJsonObject();
        JsonElement typeElement = object.get("type");
        if (typeElement == null || !typeElement.isJsonPrimitive()) {
            return;
        }
        if (!"tetra:apply_enchantments".equals(typeElement.getAsString())) {
            return;
        }
        cir.setReturnValue(DeferredApplyEnchantmentOutcome.fromJson(object));
    }
}
