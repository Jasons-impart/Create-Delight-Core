package io.github.jasonsimpart.createdelightcore.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Pure JSON, resource ID, range, and duplicate-key validation helpers for datapack reload listeners.
 * Deliberately avoids referencing CreateDelightCore, tags, or Forge registries so it can be unit tested
 * on a plain JVM without Minecraft bootstrap.
 */
public final class DatapackJsonValidation {
    private DatapackJsonValidation() {
    }

    public static JsonObject requireJsonObject(@Nullable JsonElement element, String context) {
        if (element == null || !element.isJsonObject()) {
            throw new JsonParseException("Expected " + context + " to be a JSON object");
        }
        return element.getAsJsonObject();
    }

    public static ResourceLocation requireResourceLocation(JsonObject json, String memberName) {
        return ResourceLocation.parse(GsonHelper.getAsString(json, memberName));
    }

    @Nullable
    public static ResourceLocation optionalResourceLocation(JsonObject json, String memberName) {
        if (!json.has(memberName)) {
            return null;
        }
        return requireResourceLocation(json, memberName);
    }

    public static int requirePositiveInt(int value, String message) {
        if (value <= 0) {
            throw new JsonParseException(message);
        }
        return value;
    }

    public static int requireIntInRange(int value, int min, int max, String message) {
        if (value < min || value > max) {
            throw new JsonParseException(message);
        }
        return value;
    }

    @Nullable
    public static <T> T resolveRegistered(Function<ResourceLocation, T> lookup,
                                          ResourceLocation id,
                                          @Nullable T emptySentinel) {
        T value = lookup.apply(id);
        if (value == null || value == emptySentinel) {
            return null;
        }
        return value;
    }

    @Nullable
    public static <K, V> V putWithDuplicateCheck(Map<K, V> target,
                                                 K key,
                                                 V value,
                                                 @Nullable BiConsumer<V, V> onDuplicate) {
        V previous = target.put(key, value);
        if (previous != null && onDuplicate != null) {
            onDuplicate.accept(previous, value);
        }
        return previous;
    }
}
