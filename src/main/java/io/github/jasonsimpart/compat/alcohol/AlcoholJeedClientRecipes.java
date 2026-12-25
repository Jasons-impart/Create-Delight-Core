package io.github.jasonsimpart.compat.alcohol;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.compat.kaleidoscopetavern.TavernJeedRecipes;
import io.github.jasonsimpart.compat.util.RecipeJsonFactory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;

import java.util.ArrayList;
import java.util.List;

/** Native JEED recipes also work when only the client has JEED installed. */
@EventBusSubscriber(modid = CreateDelightCore.MODID, value = Dist.CLIENT)
public final class AlcoholJeedClientRecipes {
    private AlcoholJeedClientRecipes() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recipesUpdated(RecipesUpdatedEvent event) {
        var serializerId = id("jeed:effect_provider");
        var serializer = BuiltInRegistries.RECIPE_SERIALIZER.get(serializerId);
        if (serializer == null) {
            // JEED 只装在客户端时，服务端同步过来的配方表里没有它的序列化器。
            return;
        }
        var manager = event.getRecipeManager();
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
        int originalSize = recipes.size();
        if (BuiltInRegistries.MOB_EFFECT.containsKey(id("youkaishomecoming:drunk"))) {
            addAlcoholRecipes(serializer, manager, recipes);
        }
        TavernJeedRecipes.addRecipes(serializer, manager, recipes);
        if (recipes.size() != originalSize) manager.replaceRecipes(recipes);
    }

    private static void addAlcoholRecipes(RecipeSerializer<?> serializer, RecipeManager manager, List<RecipeHolder<?>> recipes) {
        var drunkRecipeId = id("createdelight:jeed/alcohol/drunk");
        if (manager.byKey(drunkRecipeId).isEmpty()) {
            var provider = provider(serializer, drunkRecipeId);
            if (provider != null) recipes.add(provider);
        }
        for (var entry : AlcoholDrinks.tooltipEffectSources().entrySet()) {
            var recipeId = id("createdelight:jeed/alcohol/native/" + entry.getKey().replace(':', '/'));
            if (manager.byKey(recipeId).isPresent()) continue;
            JsonObject json = new JsonObject();
            json.addProperty("type", "jeed:effect_provider");
            json.addProperty("effect", entry.getKey());
            JsonArray providers = new JsonArray();
            entry.getValue().forEach(item -> providers.add(source(item)));
            json.add("providers", providers);
            var created = RecipeJsonFactory.create(serializer, recipeId, json);
            if (created != null) recipes.add(created);
        }
    }

    private static RecipeHolder<?> provider(RecipeSerializer<?> serializer, ResourceLocation id) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "jeed:effect_provider");
        json.addProperty("effect", "youkaishomecoming:drunk");
        JsonArray providers = new JsonArray();
        providers.add(source("#createdelight:order/wine"));
        // Startup profiles also cover standalone Core tests without the pack's order tags.
        for (String source : AlcoholDrinks.sources()) providers.add(source(source));
        JsonArray fluids = new JsonArray();
        for (String fluid : AlcoholDrinks.fluids()) {
            if (BuiltInRegistries.FLUID.containsKey(id(fluid))) fluids.add(fluid);
        }
        json.add("fluid_providers", fluids);
        json.add("providers", providers);
        return RecipeJsonFactory.create(serializer, id, json);
    }

    private static JsonObject source(String value) {
        JsonObject json = new JsonObject();
        json.addProperty(value.startsWith("#") ? "tag" : "item", value.startsWith("#") ? value.substring(1) : value);
        return json;
    }

    private static ResourceLocation id(String id) { return ResourceLocation.parse(id); }
}
