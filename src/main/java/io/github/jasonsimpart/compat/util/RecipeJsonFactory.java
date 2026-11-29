package io.github.jasonsimpart.compat.util;

import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;

import javax.annotation.Nullable;

/**
 * 1.21.1 的配方序列化只剩 codec，没有 {@code fromJson}；
 * 这里用序列化器自己的 codec 把运行时拼出来的 JSON 解析成配方并套上 {@code RecipeHolder}。
 */
public final class RecipeJsonFactory {
    private RecipeJsonFactory() {
    }

    @Nullable
    public static RecipeHolder<?> create(RecipeSerializer<?> serializer, ResourceLocation id, JsonObject json) {
        DataResult<? extends Recipe<?>> result = serializer.codec().codec().parse(JsonOps.INSTANCE, json);
        Recipe<?> recipe = result.result().orElse(null);
        if (recipe == null) {
            CreateDelightCore.LOGGER.warn("[CDCore] Could not build synthetic recipe {} ({}): {}", id,
                    serializer.getClass().getName(),
                    result.error().map(DataResult.Error::message).orElse("unknown error"));
            return null;
        }
        return new RecipeHolder<>(id, recipe);
    }
}
