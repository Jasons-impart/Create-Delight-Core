package io.github.jasonsimpart.compat.unification;

import com.mojang.logging.LogUtils;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Lightweight OEI item-id subset: exact item ids only, no tags, no multi-hop chaining,
 * no runtime inventory replacement and no KubeJS recipe interception.
 */
public final class ItemUnification {
    public static final String CONFIG_DIRECTORY = "createdelightcore/item_unification";
    private static final String RECIPE_DIRECTORY = "recipe";
    private static final String LOOT_TABLE_DIRECTORY = "loot_table";
    private static final String ITEM_TAG_DIRECTORY = "tags/item";
    private static final Gson GSON = new Gson();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> RECIPE_SKIPPED_KEYS = Set.of(
            "type", "fluid", "block", "tag", "criterion", "criteria", "recipe",
            "condition", "conditions", "neoforge:conditions", "components", "custom_effects",
            "entity_data", "block_entity_data", "custom_data", "base_fluid",
            "fluid_ingredient", "fluid_ingredients", "fluid_result", "fluid_results");
    private static final Set<String> ID_CONTEXT_VETOES = Set.of(
            "fluid", "amount", "type", "condition", "conditions", "tag", "block",
            "criterion", "criteria", "recipe", "neoforge:conditions");
    private static final Set<String> LOOT_SKIPPED_KEYS = Set.of(
            "condition", "conditions", "neoforge:conditions", "components", "custom_data");
    private static final Object LOAD_LOCK = new Object();
    private static WeakReference<ResourceManager> lastResourceManager = new WeakReference<>(null);
    private static volatile Snapshot snapshot = new Snapshot(Map.of(), Set.of());

    private ItemUnification() {
    }

    public static boolean isRecipeOrLootDirectory(String directory) {
        return RECIPE_DIRECTORY.equals(directory) || LOOT_TABLE_DIRECTORY.equals(directory);
    }

    public static boolean isItemTagDirectory(String directory) {
        return ITEM_TAG_DIRECTORY.equals(directory);
    }

    public static Map<ResourceLocation, ResourceLocation> replacements() {
        return snapshot.replacements();
    }

    public static Set<ResourceLocation> removedItems() {
        return snapshot.removedItems();
    }

    public static void clear() {
        synchronized (LOAD_LOCK) {
            snapshot = new Snapshot(Map.of(), Set.of());
            lastResourceManager = new WeakReference<>(null);
        }
    }

    public static boolean shouldHideFromCreative(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && ClientItemUnificationCache.contains(id);
    }

    public static void ensureLoaded(ResourceManager resourceManager) {
        synchronized (LOAD_LOCK) {
            if (lastResourceManager.get() == resourceManager) {
                return;
            }
            Map<ResourceLocation, JsonElement> files = new HashMap<>();
            SimpleJsonResourceReloadListener.scanDirectory(resourceManager, CONFIG_DIRECTORY, GSON, files);
            Map<ResourceLocation, ResourceLocation> parsed = parseRules(files, ItemUnification::isValidTargetItem);
            Map<ResourceLocation, ResourceLocation> loaded = Collections.unmodifiableMap(new LinkedHashMap<>(parsed));
            Set<ResourceLocation> removed = Collections.unmodifiableSet(new LinkedHashSet<>(parsed.keySet()));
            snapshot = new Snapshot(loaded, removed);
            lastResourceManager = new WeakReference<>(resourceManager);
        }
    }

    private static boolean isValidTargetItem(ResourceLocation id) {
        return BuiltInRegistries.ITEM.containsKey(id)
                && !id.equals(BuiltInRegistries.ITEM.getDefaultKey());
    }

    public static void rewriteScannedEntries(String directory, ResourceManager resourceManager,
                                             Map<ResourceLocation, JsonElement> elements) {
        ensureLoaded(resourceManager);
        if (elements.isEmpty()) {
            return;
        }
        Map<ResourceLocation, ResourceLocation> replacements = snapshot.replacements();
        if (replacements.isEmpty()) {
            return;
        }
        if (RECIPE_DIRECTORY.equals(directory)) {
            elements.replaceAll((id, element) -> rewriteRecipeJson(element, replacements));
        } else if (LOOT_TABLE_DIRECTORY.equals(directory)) {
            elements.replaceAll((id, element) -> rewriteLootTableJson(element, replacements));
        }
    }

    static Map<ResourceLocation, ResourceLocation> parseRules(Map<ResourceLocation, JsonElement> files,
                                                              Predicate<ResourceLocation> isValidItem) {
        if (files.isEmpty()) {
            return Map.of();
        }
        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(files.entrySet());
        sorted.sort(Comparator.comparing(entry -> entry.getKey().toString()));
        Map<ResourceLocation, ResourceLocation> rules = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> file : sorted) {
            JsonElement root = file.getValue();
            if (root == null || !root.isJsonArray()) {
                continue;
            }
            for (JsonElement ruleElement : root.getAsJsonArray()) {
                if (!ruleElement.isJsonObject()) {
                    continue;
                }
                JsonObject rule = ruleElement.getAsJsonObject();
                JsonElement matchElement = rule.get("matchItems");
                if (matchElement == null || !matchElement.isJsonArray()) {
                    continue;
                }
                ResourceLocation target = parseResultItem(rule.get("resultItems"), isValidItem);
                if (target == null) {
                    LOGGER.warn("[CDC] item_unification {}: skipped rule with no valid registered item target",
                            file.getKey());
                    continue;
                }
                for (JsonElement match : matchElement.getAsJsonArray()) {
                    ResourceLocation source = parseItemId(match);
                    if (source == null || source.equals(target)) {
                        continue;
                    }
                    rules.putIfAbsent(source, target);
                }
            }
        }
        return rules;
    }

    private static ResourceLocation parseResultItem(JsonElement element, Predicate<ResourceLocation> isValidItem) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            ResourceLocation id = parseItemId(element);
            return id != null && isValidItem.test(id) ? id : null;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                ResourceLocation id = parseItemId(child);
                if (id != null && isValidItem.test(id)) {
                    return id;
                }
            }
        }
        return null;
    }

    private static ResourceLocation parseItemId(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isString()) {
            return null;
        }
        String raw = primitive.getAsString();
        if (raw.isEmpty() || raw.charAt(0) == '#') {
            return null;
        }
        return ResourceLocation.tryParse(raw);
    }

    static JsonElement rewriteRecipeJson(JsonElement element, Map<ResourceLocation, ResourceLocation> replacements) {
        if (replacements.isEmpty() || element == null || element.isJsonNull() || element.isJsonPrimitive()) {
            return element;
        }
        if (element.isJsonArray()) {
            JsonArray rewritten = new JsonArray();
            for (JsonElement child : element.getAsJsonArray()) {
                rewritten.add(rewriteRecipeJson(child, replacements));
            }
            return rewritten;
        }
        JsonObject source = element.getAsJsonObject();
        JsonObject rewritten = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if (RECIPE_SKIPPED_KEYS.contains(key)) {
                rewritten.add(key, value);
            } else if ("item".equals(key) && isStringValue(value)) {
                rewritten.addProperty(key, replacementOrOriginal(value.getAsString(), replacements));
            } else if ("id".equals(key) && isStringValue(value) && isItemIdContext(source)) {
                rewritten.addProperty(key, replacementOrOriginal(value.getAsString(), replacements));
            } else {
                rewritten.add(key, rewriteRecipeJson(value, replacements));
            }
        }
        return rewritten;
    }

    static JsonElement rewriteLootTableJson(JsonElement element, Map<ResourceLocation, ResourceLocation> replacements) {
        if (replacements.isEmpty() || element == null || element.isJsonNull() || element.isJsonPrimitive()) {
            return element;
        }
        if (element.isJsonArray()) {
            JsonArray rewritten = new JsonArray();
            for (JsonElement child : element.getAsJsonArray()) {
                rewritten.add(rewriteLootTableJson(child, replacements));
            }
            return rewritten;
        }
        JsonObject source = element.getAsJsonObject();
        boolean itemEntry = isItemLootEntry(source);
        JsonObject rewritten = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if (LOOT_SKIPPED_KEYS.contains(key) || "type".equals(key)) {
                rewritten.add(key, value);
            } else if ("name".equals(key) && isStringValue(value)) {
                if (itemEntry) {
                    rewritten.addProperty(key, replacementOrOriginal(value.getAsString(), replacements));
                } else {
                    rewritten.add(key, value);
                }
            } else if ("name".equals(key)) {
                rewritten.add(key, value);
            } else if ("item".equals(key) && isStringValue(value)) {
                rewritten.addProperty(key, replacementOrOriginal(value.getAsString(), replacements));
            } else {
                rewritten.add(key, rewriteLootTableJson(value, replacements));
            }
        }
        return rewritten;
    }

    private static boolean isItemIdContext(JsonObject object) {
        for (String veto : ID_CONTEXT_VETOES) {
            if (object.has(veto)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isItemLootEntry(JsonObject object) {
        JsonElement type = object.get("type");
        if (!isStringValue(type)) {
            return false;
        }
        String id = type.getAsString();
        return "minecraft:item".equals(id) || "item".equals(id);
    }

    private static boolean isStringValue(JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString();
    }

    private static String replacementOrOriginal(String raw, Map<ResourceLocation, ResourceLocation> replacements) {
        if (raw.isEmpty() || raw.charAt(0) == '#') {
            return raw;
        }
        ResourceLocation id = ResourceLocation.tryParse(raw);
        ResourceLocation replacement = id == null ? null : replacements.get(id);
        return replacement == null ? raw : replacement.toString();
    }

    static <T> Map<ResourceLocation, Collection<T>> applyTagReplacements(
            Map<ResourceLocation, Collection<T>> tags,
            Map<ResourceLocation, ResourceLocation> replacements,
            Function<? super T, ResourceLocation> idOf,
            Function<ResourceLocation, ? extends T> lookup) {
        if (replacements.isEmpty() || tags.isEmpty()) {
            return tags;
        }
        Map<ResourceLocation, Collection<T>> merged = null;
        for (Map.Entry<ResourceLocation, Collection<T>> entry : tags.entrySet()) {
            Collection<T> values = entry.getValue();
            LinkedHashSet<T> next = null;
            boolean changed = false;
            for (T value : values) {
                ResourceLocation id = idOf.apply(value);
                if (id == null) {
                    continue;
                }
                ResourceLocation targetId = replacements.get(id);
                if (targetId == null) {
                    continue;
                }
                T target = lookup.apply(targetId);
                if (target == null) {
                    continue;
                }
                if (next == null) {
                    next = new LinkedHashSet<>(values);
                }
                if (next.add(target)) {
                    changed = true;
                }
            }
            if (changed) {
                if (merged == null) {
                    merged = new LinkedHashMap<>(tags);
                }
                merged.put(entry.getKey(), List.copyOf(next));
            }
        }
        return merged == null ? tags : merged;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Map<ResourceLocation, Collection<?>> applyToItemTags(
            Map<ResourceLocation, Collection<?>> tags,
            Function<ResourceLocation, Optional<?>> idToValue) {
        Map<ResourceLocation, Collection<Object>> raw = (Map) tags;
        Map<ResourceLocation, Collection<Object>> merged = applyTagReplacements(
                raw, snapshot.replacements(), ItemUnification::itemIdOf,
                id -> idToValue.apply(id).orElse(null));
        return (Map<ResourceLocation, Collection<?>>) (Map) merged;
    }

    private static ResourceLocation itemIdOf(Object value) {
        if (value instanceof Holder<?> holder) {
            return holder.unwrapKey().map(ResourceKey::location).orElse(null);
        }
        if (value instanceof Item item) {
            return BuiltInRegistries.ITEM.getKey(item);
        }
        return null;
    }

    private record Snapshot(Map<ResourceLocation, ResourceLocation> replacements,
                            Set<ResourceLocation> removedItems) {
    }
}
