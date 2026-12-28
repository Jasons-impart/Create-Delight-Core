package io.github.jasonsimpart.compat.unification;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Offline-safe tests for the lightweight OEI item unification feature and its mixin targets.
 * Does not start Minecraft.
 */
public final class ItemUnificationTest {
    private static final String SCAN_DIRECTORY =
            "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/lang/String;Lcom/google/gson/Gson;Ljava/util/Map;)V";
    private static final String LOAD_AND_BUILD_TAG_LOADER =
            "loadAndBuild(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;";
    private static int checks;

    private ItemUnificationTest() {
    }

    public static void main(String[] args) throws IOException {
        oeiRulesParsingAndFiltering();
        crossFilePrecedence();
        unregisteredTargetFiltering();
        recipeJsonRewriting();
        lootTableJsonRewriting();
        tagCollectionMigration();
        directoryPredicates();
        clientCacheCallbacks();
        injectCallbackContract();
        mixinContract(System.getProperty("itemUnification.resourcesDir"));
        System.out.println("Item unification: " + checks + " checks passed");
    }

    private static void oeiRulesParsingAndFiltering() {
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        files.put(id("test:alpha"), JsonParser.parseString("""
                [
                  {"matchItems": ["mod:source_a", "mod:source_b"], "resultItems": "mod:target"},
                  {"matchItems": ["mod:source_c", "#c:ignored"], "resultItems": ["mod:target_c"]},
                  {"matchItems": ["mod:source_d", "invalid id !!"], "resultItems": ["#tag", "mod:target_d"]},
                  {"matchItems": ["mod:self"], "resultItems": "mod:self"},
                  {"matchItems": ["mod:bad"], "resultItems": "#tag"},
                  {"matchItems": ["mod:bad2"]},
                  {"matchItems": "mod:not_an_array", "resultItems": "mod:target"},
                  "not-a-rule",
                  {"matchItems": ["mod:source_e"], "resultItems": ["mod:first_valid", "mod:second"]}
                ]
                """));
        files.put(id("test:not_array"), JsonParser.parseString("""
                {"matchItems": ["mod:ignored"], "resultItems": "mod:target"}
                """));
        Set<ResourceLocation> validTargets = Set.of(
                id("mod:target"), id("mod:target_c"), id("mod:target_d"),
                id("mod:first_valid"), id("mod:second"), id("mod:source"));
        Map<ResourceLocation, ResourceLocation> rules = ItemUnification.parseRules(files, validTargets::contains);
        Map<ResourceLocation, ResourceLocation> expected = new LinkedHashMap<>();
        expected.put(id("mod:source_a"), id("mod:target"));
        expected.put(id("mod:source_b"), id("mod:target"));
        expected.put(id("mod:source_c"), id("mod:target_c"));
        expected.put(id("mod:source_d"), id("mod:target_d"));
        expected.put(id("mod:source_e"), id("mod:first_valid"));
        equal(expected, rules, "OEI rules should support string and array resultItems, ignore tags/invalid ids/self maps");
        equal(new ArrayList<>(expected.keySet()), new ArrayList<>(rules.keySet()),
                "OEI rules should preserve deterministic first-seen order");
        check(!rules.containsKey(id("mod:self")), "self-map must be ignored");
        check(!rules.containsKey(id("mod:bad")) && !rules.containsKey(id("mod:bad2")),
                "missing/tag-only resultItems must be ignored");
    }

    private static void crossFilePrecedence() {
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        files.put(id("test:zeta"), JsonParser.parseString("""
                [{"matchItems": ["mod:source"], "resultItems": "mod:zeta_target"}]
                """));
        files.put(id("test:alpha"), JsonParser.parseString("""
                [{"matchItems": ["mod:source"], "resultItems": "mod:alpha_target"}]
                """));
        Map<ResourceLocation, ResourceLocation> rules = ItemUnification.parseRules(files, id -> true);
        equal(id("mod:alpha_target"), rules.get(id("mod:source")),
                "cross-file precedence should be the lexicographically first file id winning");
        equal(1, rules.size(), "cross-file duplicate source should produce one mapping");
    }

    private static void unregisteredTargetFiltering() {
        Set<ResourceLocation> registered = Set.of(
                id("mod:registered_target"), id("mod:registered_target2"), id("mod:registered_b"));
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        files.put(id("test:targets"), JsonParser.parseString("""
                [
                  {"matchItems": ["mod:source_x"], "resultItems": ["mod:unregistered_target", "mod:registered_target"]},
                  {"matchItems": ["mod:source_y"], "resultItems": "mod:unregistered_only"},
                  {"matchItems": ["mod:source_z"], "resultItems": ["mod:unregistered_alt", "#tag", "mod:registered_target2", "mod:registered_b"]},
                  {"matchItems": ["mod:source_w"], "resultItems": "mod:registered_target"},
                  {"matchItems": ["mod:source_self"], "resultItems": "mod:source_self"}
                ]
                """));
        Map<ResourceLocation, ResourceLocation> rules = ItemUnification.parseRules(files, registered::contains);
        equal(id("mod:registered_target"), rules.get(id("mod:source_x")),
                "resultItems arrays should skip unregistered targets and take the first registered target");
        check(!rules.containsKey(id("mod:source_y")),
                "rule with no registered resultItems target should be skipped");
        equal(id("mod:registered_target2"), rules.get(id("mod:source_z")),
                "resultItems array should skip tag and unregistered entries before the first registered target");
        equal(id("mod:registered_target"), rules.get(id("mod:source_w")),
                "registered single resultItems target should be kept");
        equal(3, rules.size(), "only rules with valid registered targets should remain");
    }

    private static void recipeJsonRewriting() {
        Map<ResourceLocation, ResourceLocation> replacements = new LinkedHashMap<>();
        replacements.put(id("mod:source"), id("mod:target"));
        replacements.put(id("mod:fluid"), id("mod:fluid_target"));
        replacements.put(id("mod:block"), id("mod:block_target"));

        assertRecipeRewrite("""
                {
                  "type": "minecraft:crafting_shaped",
                  "key": {
                    "A": {"item": "mod:source"},
                    "C": {"tag": "mod:source"}
                  },
                  "pattern": ["AC"],
                  "result": {"id": "mod:source", "count": 2},
                  "group": "mod:source"
                }
                """, replacements, """
                {
                  "type": "minecraft:crafting_shaped",
                  "key": {
                    "A": {"item": "mod:target"},
                    "C": {"tag": "mod:source"}
                  },
                  "pattern": ["AC"],
                  "result": {"id": "mod:target", "count": 2},
                  "group": "mod:source"
                }
                """);

        assertRecipeRewrite("""
                {
                  "type": "minecraft:crafting_shapeless",
                  "ingredients": [{"item": "mod:source"}, {"tag": "mod:source"}],
                  "result": {"id": "mod:source"}
                }
                """, replacements, """
                {
                  "type": "minecraft:crafting_shapeless",
                  "ingredients": [{"item": "mod:target"}, {"tag": "mod:source"}],
                  "result": {"id": "mod:target"}
                }
                """);

        assertRecipeRewrite("""
                {
                  "type": "minecraft:smelting",
                  "ingredient": {"item": "mod:source"},
                  "result": {"id": "mod:source"},
                  "cookingtime": 200,
                  "experience": 0.7
                }
                """, replacements, """
                {
                  "type": "minecraft:smelting",
                  "ingredient": {"item": "mod:target"},
                  "result": {"id": "mod:target"},
                  "cookingtime": 200,
                  "experience": 0.7
                }
                """);

        assertRecipeRewrite("""
                {
                  "neoforge:conditions": [
                    {"type": "neoforge:mod_loaded", "modid": "create"},
                    {"type": "neoforge:item_exists", "item": "mod:source"}
                  ],
                  "type": "create:mixing",
                  "ingredients": [
                    {"item": "mod:source"},
                    {"type": "neoforge:single", "amount": 250, "fluid": "mod:fluid"},
                    {"fluid": "mod:source", "amount": 100}
                  ],
                  "results": [
                    {"amount": 250, "id": "mod:fluid"},
                    {"count": 2, "id": "mod:source"},
                    {"id": "mod:source"}
                  ]
                }
                """, replacements, """
                {
                  "neoforge:conditions": [
                    {"type": "neoforge:mod_loaded", "modid": "create"},
                    {"type": "neoforge:item_exists", "item": "mod:source"}
                  ],
                  "type": "create:mixing",
                  "ingredients": [
                    {"item": "mod:target"},
                    {"type": "neoforge:single", "amount": 250, "fluid": "mod:fluid"},
                    {"fluid": "mod:source", "amount": 100}
                  ],
                  "results": [
                    {"amount": 250, "id": "mod:fluid"},
                    {"count": 2, "id": "mod:target"},
                    {"id": "mod:target"}
                  ]
                }
                """);

        assertRecipeRewrite("""
                {
                  "type": "create:sequenced_assembly",
                  "ingredient": {"item": "mod:source"},
                  "transitional_item": {"id": "mod:source"},
                  "sequence": [
                    {
                      "type": "create:pressing",
                      "ingredients": [{"item": "mod:source"}],
                      "results": [{"id": "mod:source"}]
                    },
                    {
                      "type": "create:deploying",
                      "ingredients": [
                        {"item": "mod:source"},
                        [{"item": "mod:source"}, {"item": "mod:block"}]
                      ],
                      "results": [{"id": "mod:source"}]
                    }
                  ],
                  "results": [{"id": "mod:source"}]
                }
                """, replacements, """
                {
                  "type": "create:sequenced_assembly",
                  "ingredient": {"item": "mod:target"},
                  "transitional_item": {"id": "mod:target"},
                  "sequence": [
                    {
                      "type": "create:pressing",
                      "ingredients": [{"item": "mod:target"}],
                      "results": [{"id": "mod:target"}]
                    },
                    {
                      "type": "create:deploying",
                      "ingredients": [
                        {"item": "mod:target"},
                        [{"item": "mod:target"}, {"item": "mod:block_target"}]
                      ],
                      "results": [{"id": "mod:target"}]
                    }
                  ],
                  "results": [{"id": "mod:target"}]
                }
                """);

        assertRecipeRewrite("""
                {
                  "type": "mod:source",
                  "tag": "mod:source",
                  "fluid": "mod:source",
                  "block": "mod:source",
                  "criterion": {"item": "mod:source"},
                  "criteria": {"item": "mod:source"},
                  "recipe": {"item": "mod:source"},
                  "condition": {"item": "mod:source"},
                  "conditions": [{"item": "mod:source"}]
                }
                """, replacements, """
                {
                  "type": "mod:source",
                  "tag": "mod:source",
                  "fluid": "mod:source",
                  "block": "mod:source",
                  "criterion": {"item": "mod:source"},
                  "criteria": {"item": "mod:source"},
                  "recipe": {"item": "mod:source"},
                  "condition": {"item": "mod:source"},
                  "conditions": [{"item": "mod:source"}]
                }
                """);

        assertRecipeRewrite("""
                {
                  "type": "minecraft:crafting_shapeless",
                  "ingredients": [{"item": "mod:source"}],
                  "result": {"id": "mod:source"},
                  "components": {"minecraft:custom_data": {"id": "mod:source", "item": "mod:source"}},
                  "custom_effects": [{"id": "mod:source", "item": "mod:source"}],
                  "entity_data": {"id": "mod:source", "item": "mod:source"},
                  "block_entity_data": {"id": "mod:source", "item": "mod:source"},
                  "custom_data": {"id": "mod:source", "item": "mod:source"},
                  "base_fluid": {"id": "mod:source", "item": "mod:source"},
                  "fluid_ingredient": {"id": "mod:source", "item": "mod:source"},
                  "fluid_ingredients": [{"id": "mod:source", "item": "mod:source"}],
                  "fluid_result": {"id": "mod:source", "item": "mod:source"},
                  "fluid_results": [{"id": "mod:source", "item": "mod:source"}]
                }
                """, replacements, """
                {
                  "type": "minecraft:crafting_shapeless",
                  "ingredients": [{"item": "mod:target"}],
                  "result": {"id": "mod:target"},
                  "components": {"minecraft:custom_data": {"id": "mod:source", "item": "mod:source"}},
                  "custom_effects": [{"id": "mod:source", "item": "mod:source"}],
                  "entity_data": {"id": "mod:source", "item": "mod:source"},
                  "block_entity_data": {"id": "mod:source", "item": "mod:source"},
                  "custom_data": {"id": "mod:source", "item": "mod:source"},
                  "base_fluid": {"id": "mod:source", "item": "mod:source"},
                  "fluid_ingredient": {"id": "mod:source", "item": "mod:source"},
                  "fluid_ingredients": [{"id": "mod:source", "item": "mod:source"}],
                  "fluid_result": {"id": "mod:source", "item": "mod:source"},
                  "fluid_results": [{"id": "mod:source", "item": "mod:source"}]
                }
                """);

        assertRecipeRewrite("""
                {
                  "a": {"type": "neoforge:fluid_stack", "id": "mod:source", "amount": 250},
                  "b": {"fluid": "mod:source", "id": "mod:source"},
                  "c": {"type": "create:fluid", "id": "mod:source"},
                  "d": {"id": "mod:source"},
                  "e": {"id": "mod:source", "count": 1},
                  "f": {"item": "mod:source", "count": 1},
                  "g": {"item": {"id": "mod:source", "count": 1}}
                }
                """, replacements, """
                {
                  "a": {"type": "neoforge:fluid_stack", "id": "mod:source", "amount": 250},
                  "b": {"fluid": "mod:source", "id": "mod:source"},
                  "c": {"type": "create:fluid", "id": "mod:source"},
                  "d": {"id": "mod:target"},
                  "e": {"id": "mod:target", "count": 1},
                  "f": {"item": "mod:target", "count": 1},
                  "g": {"item": {"id": "mod:target", "count": 1}}
                }
                """);
    }

    private static void lootTableJsonRewriting() {
        Map<ResourceLocation, ResourceLocation> replacements = Map.of(id("mod:source"), id("mod:target"));
        assertLootRewrite("""
                {
                  "type": "minecraft:block",
                  "pools": [
                    {
                      "entries": [
                        {
                          "type": "minecraft:item",
                          "name": "mod:source",
                          "weight": 5,
                          "components": {"minecraft:custom_data": {"id": "mod:source", "item": "mod:source"}},
                          "custom_data": {"id": "mod:source", "item": "mod:source"},
                          "conditions": [
                            {"condition": "minecraft:match_tool", "predicate": {"items": "mod:source"}}
                          ],
                          "functions": [{"function": "minecraft:set_item", "item": "mod:source"}]
                        },
                        {
                          "type": "minecraft:alternatives",
                          "children": [
                            {"type": "minecraft:item", "name": "mod:source"},
                            {"type": "minecraft:loot_table", "name": "mod:source"},
                            {"type": "minecraft:tag", "name": "mod:source"},
                            {"type": "minecraft:block", "name": "mod:source"}
                          ]
                        },
                        {"function": "minecraft:set_name", "name": "mod:source"},
                        {"function": "minecraft:set_potion", "id": "mod:source"},
                        {"type": "item", "name": "mod:source"},
                        {"type": "minecraft:group", "children": [{"type": "minecraft:item", "name": "mod:source"}]}
                      ]
                    }
                  ],
                  "random_sequence": "mod:source"
                }
                """, replacements, """
                {
                  "type": "minecraft:block",
                  "pools": [
                    {
                      "entries": [
                        {
                          "type": "minecraft:item",
                          "name": "mod:target",
                          "weight": 5,
                          "components": {"minecraft:custom_data": {"id": "mod:source", "item": "mod:source"}},
                          "custom_data": {"id": "mod:source", "item": "mod:source"},
                          "conditions": [
                            {"condition": "minecraft:match_tool", "predicate": {"items": "mod:source"}}
                          ],
                          "functions": [{"function": "minecraft:set_item", "item": "mod:target"}]
                        },
                        {
                          "type": "minecraft:alternatives",
                          "children": [
                            {"type": "minecraft:item", "name": "mod:target"},
                            {"type": "minecraft:loot_table", "name": "mod:source"},
                            {"type": "minecraft:tag", "name": "mod:source"},
                            {"type": "minecraft:block", "name": "mod:source"}
                          ]
                        },
                        {"function": "minecraft:set_name", "name": "mod:source"},
                        {"function": "minecraft:set_potion", "id": "mod:source"},
                        {"type": "item", "name": "mod:target"},
                        {"type": "minecraft:group", "children": [{"type": "minecraft:item", "name": "mod:target"}]}
                      ]
                    }
                  ],
                  "random_sequence": "mod:source"
                }
                """);
    }

    private static void tagCollectionMigration() {
        Map<ResourceLocation, ResourceLocation> replacements = new LinkedHashMap<>();
        replacements.put(id("mod:source"), id("mod:target"));
        replacements.put(id("mod:source_a"), id("mod:target_shared"));
        replacements.put(id("mod:source_b"), id("mod:target_shared"));
        replacements.put(id("mod:a"), id("mod:b"));
        replacements.put(id("mod:b"), id("mod:c"));
        replacements.put(id("mod:missing"), id("mod:absent"));

        Map<ResourceLocation, Collection<String>> tags = new LinkedHashMap<>();
        tags.put(id("test:base"), List.of("mod:source", "mod:other"));
        tags.put(id("test:already"), List.of("mod:source", "mod:target"));
        tags.put(id("test:multi"), List.of("mod:source_a", "mod:source_b"));
        tags.put(id("test:clean"), List.of("mod:other"));
        tags.put(id("test:missing"), List.of("mod:missing"));
        tags.put(id("test:chain"), List.of("mod:a"));

        Map<ResourceLocation, Collection<String>> merged = ItemUnification.applyTagReplacements(
                tags, replacements, value -> ResourceLocation.tryParse(value),
                value -> "mod:absent".equals(value.toString()) ? null : value.toString());
        equal(List.of("mod:source", "mod:other", "mod:target"), new ArrayList<>(merged.get(id("test:base"))),
                "source tag should append target after existing entries");
        equal(List.of("mod:source", "mod:target"), new ArrayList<>(merged.get(id("test:already"))),
                "target already present in tag should not be duplicated");
        equal(List.of("mod:source_a", "mod:source_b", "mod:target_shared"), new ArrayList<>(merged.get(id("test:multi"))),
                "multiple sources sharing a target should add the target once");
        equal(List.of("mod:other"), new ArrayList<>(merged.get(id("test:clean"))),
                "untouched tags should keep their content");
        equal(List.of("mod:missing"), new ArrayList<>(merged.get(id("test:missing"))),
                "unresolvable target should leave tag unchanged");
        equal(List.of("mod:a", "mod:b"), new ArrayList<>(merged.get(id("test:chain"))),
                "tag migration must not follow multi-hop chains");
        equal(List.of("mod:source", "mod:other"), new ArrayList<>(tags.get(id("test:base"))),
                "original tag collection must not be mutated");
        check(merged != tags, "changed tags should return a new map");
        try {
            ((Collection<String>) merged.get(id("test:base"))).add("mod:illegal");
            throw new AssertionError("merged tag collection should be immutable");
        } catch (UnsupportedOperationException expected) {
            checks++;
        }
    }

    private static void directoryPredicates() {
        check(ItemUnification.isRecipeOrLootDirectory("recipe"), "recipe directory must be recognized");
        check(ItemUnification.isRecipeOrLootDirectory("loot_table"), "loot_table directory must be recognized");
        check(!ItemUnification.isRecipeOrLootDirectory("tags/item"), "tags/item must not be treated as recipe/loot");
        check(ItemUnification.isItemTagDirectory("tags/item"), "tags/item directory must be recognized");
        check(!ItemUnification.isItemTagDirectory("tags/block"), "tags/block must not be treated as item tags");
    }

    private static void clientCacheCallbacks() {
        ClientItemUnificationCache.onUpdate = null;
        ClientItemUnificationCache.onClear = null;
        ClientItemUnificationCache.clear();
        AtomicInteger updates = new AtomicInteger();
        AtomicInteger clears = new AtomicInteger();
        Runnable previous = ClientItemUnificationCache.onUpdate;
        Runnable previousClear = ClientItemUnificationCache.onClear;
        ClientItemUnificationCache.onUpdate = updates::incrementAndGet;
        ClientItemUnificationCache.onClear = clears::incrementAndGet;
        try {
            ClientItemUnificationCache.replace(Set.of(id("mod:source")));
            equal(1, updates.get(), "replace with changed set should fire onUpdate");
            equal(0, clears.get(), "replace must not fire onClear");
            ClientItemUnificationCache.replace(Set.of(id("mod:source")));
            equal(1, updates.get(), "replace with same set should not fire onUpdate");
            ClientItemUnificationCache.replace(Set.of(id("mod:source"), id("mod:other")));
            equal(2, updates.get(), "replace with another set should fire onUpdate");
            equal(0, clears.get(), "replace must not fire onClear");
            ClientItemUnificationCache.clear();
            equal(2, updates.get(), "clear must not fire onUpdate");
            equal(1, clears.get(), "clear should fire onClear invalidation");
            check(ClientItemUnificationCache.removedItems().isEmpty(), "clear should empty the client cache");
            ClientItemUnificationCache.clear();
            equal(2, updates.get(), "repeated clear must not fire onUpdate");
            equal(2, clears.get(), "repeated clear should still invoke onClear");
            for (String fieldName : List.of("removedItems", "onUpdate", "onClear")) {
                Field field = ClientItemUnificationCache.class.getDeclaredField(fieldName);
                check(Modifier.isVolatile(field.getModifiers()), fieldName + " must be volatile");
            }
        } catch (NoSuchFieldException e) {
            throw new AssertionError("Missing ClientItemUnificationCache field", e);
        } finally {
            ClientItemUnificationCache.onUpdate = previous;
            ClientItemUnificationCache.onClear = previousClear;
            ClientItemUnificationCache.clear();
        }
    }

    private static void injectCallbackContract() throws IOException {
        Map<String, String> targets = Map.of(
                "io/github/jasonsimpart/mixin/minecraft/TagLoaderMixin",
                "net/minecraft/tags/TagLoader",
                "io/github/jasonsimpart/mixin/minecraft/SimpleJsonResourceReloadListenerMixin",
                "net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener"
        );
        for (Map.Entry<String, String> entry : targets.entrySet()) {
            List<InjectHandler> handlers = readInjectHandlers(entry.getKey());
            check(!handlers.isEmpty(), entry.getKey() + " should declare @Inject handlers");
            if (entry.getKey().endsWith("TagLoaderMixin")) {
                equal(1, handlers.size(), "TagLoaderMixin must have a single RETURN injector");
                check(handlers.get(0).targetMethods.contains("loadAndBuild"),
                        "TagLoaderMixin injector must target loadAndBuild");
            }
            Set<String> targetMethods = readMethods(entry.getValue());
            for (InjectHandler handler : handlers) {
                Type[] args = Type.getArgumentTypes(handler.descriptor);
                check(args.length > 0, handler.name + " should declare a callback info parameter");
                String callback = args[args.length - 1].getInternalName();
                boolean returnable = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable".equals(callback);
                boolean voidCallback = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo".equals(callback);
                check(returnable || voidCallback, handler.name + " has invalid callback type " + callback);
                check(!handler.targetMethods.isEmpty(), handler.name + " should declare target method(s)");
                for (String targetMethod : handler.targetMethods) {
                    List<String> matches = targetMethods.stream()
                            .filter(method -> method.startsWith(targetMethod + "(")).toList();
                    check(!matches.isEmpty(), entry.getValue() + " is missing target method " + targetMethod);
                    for (String match : matches) {
                        Type returnType = Type.getReturnType(match.substring(match.indexOf('(')));
                        boolean targetReturns = returnType.getSort() != Type.VOID;
                        if (targetReturns) {
                            check(returnable && !voidCallback,
                                    handler.name + " targets non-void " + targetMethod
                                            + " and must use CallbackInfoReturnable");
                        } else {
                            check(voidCallback && !returnable,
                                    handler.name + " targets void " + targetMethod + " and must use CallbackInfo");
                        }
                    }
                }
            }
        }
    }

    private static void mixinContract(String resourcesDir) throws IOException {
        Set<String> listenerMethods = readMethods("net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener");
        check(listenerMethods.contains(SCAN_DIRECTORY), "SimpleJsonResourceReloadListener.scanDirectory signature changed");

        Set<String> tagLoaderMethods = readMethods("net/minecraft/tags/TagLoader");
        check(tagLoaderMethods.contains(LOAD_AND_BUILD_TAG_LOADER), "TagLoader.loadAndBuild signature changed");
        Map<String, String> tagLoaderFields = readFields("net/minecraft/tags/TagLoader");
        check("Ljava/lang/String;".equals(tagLoaderFields.get("directory")), "TagLoader.directory field changed");
        check("Ljava/util/function/Function;".equals(tagLoaderFields.get("idToValue")),
                "TagLoader.idToValue field changed");

        check("net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener"
                        .equals(readSuperName("net/minecraft/world/item/crafting/RecipeManager")),
                "RecipeManager must still extend SimpleJsonResourceReloadListener");
        check(readMethodCalls("net/minecraft/world/item/crafting/RecipeManager")
                        .contains("net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener.<init>(Lcom/google/gson/Gson;Ljava/lang/String;)V"),
                "RecipeManager constructor must still select a JSON directory");
        check(readMethodCalls("net/minecraft/server/ReloadableServerRegistries")
                        .contains("net/minecraft/server/packs/resources/SimpleJsonResourceReloadListener." + SCAN_DIRECTORY),
                "ReloadableServerRegistries must still scan loot directories via scanDirectory");

        Set<String> reloadListenerMixinCalls = readMethodCalls(
                "io/github/jasonsimpart/mixin/minecraft/SimpleJsonResourceReloadListenerMixin");
        check(reloadListenerMixinCalls.contains("io/github/jasonsimpart/compat/unification/ItemUnification.isRecipeOrLootDirectory(Ljava/lang/String;)Z"),
                "SimpleJsonResourceReloadListenerMixin must gate on recipe/loot directories");
        check(reloadListenerMixinCalls.contains(
                        "io/github/jasonsimpart/compat/unification/ItemUnification.rewriteScannedEntries(Ljava/lang/String;Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/Map;)V"),
                "SimpleJsonResourceReloadListenerMixin must rewrite scanned recipe/loot JSON");

        Set<String> tagLoaderMixinCalls = readMethodCalls("io/github/jasonsimpart/mixin/minecraft/TagLoaderMixin");
        check(tagLoaderMixinCalls.contains("io/github/jasonsimpart/compat/unification/ItemUnification.isItemTagDirectory(Ljava/lang/String;)Z"),
                "TagLoaderMixin must gate on tags/item");
        check(tagLoaderMixinCalls.contains("io/github/jasonsimpart/compat/unification/ItemUnification.ensureLoaded(Lnet/minecraft/server/packs/resources/ResourceManager;)V"),
                "TagLoaderMixin must load the unification map from the resource manager");
        check(tagLoaderMixinCalls.contains(
                        "io/github/jasonsimpart/compat/unification/ItemUnification.applyToItemTags(Ljava/util/Map;Ljava/util/function/Function;)Ljava/util/Map;"),
                "TagLoaderMixin must migrate tag collections with TagLoader.idToValue");

        Set<String> itemUnificationCalls = readMethodCalls(
                "io/github/jasonsimpart/compat/unification/ItemUnification");
        check(itemUnificationCalls.contains("net/minecraft/core/Registry.containsKey(Lnet/minecraft/resources/ResourceLocation;)Z")
                        || itemUnificationCalls.stream().anyMatch(call -> call.contains(".containsKey(Lnet/minecraft/resources/ResourceLocation;)Z")),
                "target validation must check registered item ids");
        check(itemUnificationCalls.stream().anyMatch(call -> call.contains(".getDefaultKey()")),
                "target validation must exclude the default item (minecraft:air)");
        Map<String, Set<String>> itemUnificationByName = readMethodCallsByName(
                "io/github/jasonsimpart/compat/unification/ItemUnification");
        Set<String> ensureLoadedCalls = itemUnificationByName.get(
                "ensureLoaded(Lnet/minecraft/server/packs/resources/ResourceManager;)V");
        check(ensureLoadedCalls != null && ensureLoadedCalls.stream()
                        .noneMatch(call -> call.contains("ClientItemUnificationCache")),
                "server ensureLoaded must not mutate ClientItemUnificationCache");
        Set<String> hideCalls = itemUnificationByName.get(
                "shouldHideFromCreative(Lnet/minecraft/world/item/ItemStack;)Z");
        check(hideCalls != null && hideCalls.contains(
                        "io/github/jasonsimpart/compat/unification/ClientItemUnificationCache.contains(Lnet/minecraft/resources/ResourceLocation;)Z"),
                "shouldHideFromCreative must check ClientItemUnificationCache");
        check(hideCalls != null && hideCalls.stream().noneMatch(call -> call.contains("Snapshot")),
                "shouldHideFromCreative must not read the server snapshot");

        Set<String> eventFieldRefs = readFieldRefs(
                "io/github/jasonsimpart/compat/unification/ItemUnificationEvents");
        check(eventFieldRefs.contains(
                        "net/neoforged/bus/api/EventPriority.LOWEST:Lnet/neoforged/bus/api/EventPriority;"),
                "ItemUnificationEvents must register with EventPriority.LOWEST");
        check(readMethodCalls("io/github/jasonsimpart/compat/unification/ItemUnificationEvents")
                        .stream().anyMatch(call -> call.startsWith("net/neoforged/bus/api/IEventBus.addListener(")
                                && call.contains("Lnet/neoforged/bus/api/EventPriority;")),
                "ItemUnificationEvents must pass EventPriority to addListener");

        check(readMethodCalls("io/github/jasonsimpart/compat/unification/ItemUnificationSyncPayload")
                        .stream().anyMatch(call -> call.startsWith("net/minecraft/network/codec/ByteBufCodecs.list(")
                                && call.contains("(I)")),
                "ItemUnificationSyncPayload must use a capped list codec");

        String itemUnificationClient = "io/github/jasonsimpart/client/ItemUnificationClient";
        String setCachedParameters =
                "io/github/jasonsimpart/mixin/minecraft/CreativeModeTabsAccessor.createdelightcore$setCachedParameters(Lnet/minecraft/world/item/CreativeModeTab$ItemDisplayParameters;)V";
        String containerTick = "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen.containerTick()V";
        String screenInit = "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen.init(Lnet/minecraft/client/Minecraft;II)V";
        Map<String, Set<String>> clientCallsByName = readMethodCallsByName(itemUnificationClient);
        Set<String> clientCalls = new LinkedHashSet<>();
        clientCallsByName.values().forEach(clientCalls::addAll);
        check(clientCalls.contains(setCachedParameters),
                "ItemUnificationClient must invalidate CreativeModeTabs.CACHED_PARAMETERS");
        check(clientCalls.stream().noneMatch(call -> call.contains("tryRebuildTabContents")),
                "ItemUnificationClient must not eagerly rebuild creative tabs outside the screen refresh path");
        check(clientCalls.stream().noneMatch(call -> call.equals(screenInit)),
                "ItemUnificationClient must not call screen.init; containerTick() alone refreshes tabs and SessionSearchTrees");
        Set<String> cacheUpdateCalls = clientCallsByName.get("onCacheUpdate()V");
        check(cacheUpdateCalls != null, "ItemUnificationClient must declare onCacheUpdate()");
        check(cacheUpdateCalls.contains(containerTick),
                "onCacheUpdate must refresh an open creative screen through containerTick");
        check(!cacheUpdateCalls.contains(screenInit),
                "onCacheUpdate must not rely on screen.init to rebuild pages");
        check(reachableClientCalls(itemUnificationClient, clientCallsByName, "onCacheUpdate()V").contains(containerTick),
                "onCacheUpdate must reach CreativeModeInventoryScreen.containerTick");
        Set<String> cacheClearCalls = clientCallsByName.get("onCacheClear()V");
        check(cacheClearCalls != null, "ItemUnificationClient must declare onCacheClear()");
        check(cacheClearCalls.contains(itemUnificationClient + ".invalidateCreativeTabs()V"),
                "onCacheClear must invalidate CreativeModeTabs through invalidateCreativeTabs");
        check(reachableClientCalls(itemUnificationClient, clientCallsByName, "onCacheClear()V")
                        .contains(setCachedParameters),
                "onCacheClear must invalidate CreativeModeTabs.CACHED_PARAMETERS via createdelightcore$setCachedParameters");
        check(cacheClearCalls.stream().noneMatch(call -> call.contains("containerTick")),
                "onCacheClear must not invoke containerTick");
        check(cacheClearCalls.stream().noneMatch(call -> call.contains("tryRebuildTabContents")),
                "onCacheClear must not invoke tryRebuildTabContents");
        check(reachableClientCalls(itemUnificationClient, clientCallsByName, "onCacheClear()V").stream()
                        .noneMatch(call -> call.contains("containerTick") || call.contains("tryRebuildTabContents")
                                || call.equals(screenInit)),
                "onCacheClear must only invalidate cached parameters and never rebuild the creative screen");
        Set<String> clientFieldRefs = readFieldRefs("io/github/jasonsimpart/client/ItemUnificationClient");
        check(clientFieldRefs.contains(
                        "io/github/jasonsimpart/compat/unification/ClientItemUnificationCache.onUpdate:Ljava/lang/Runnable;"),
                "ItemUnificationClient must register ClientItemUnificationCache.onUpdate");
        check(clientFieldRefs.contains(
                        "io/github/jasonsimpart/compat/unification/ClientItemUnificationCache.onClear:Ljava/lang/Runnable;"),
                "ItemUnificationClient must register ClientItemUnificationCache.onClear");
        check(readMethodCalls("io/github/jasonsimpart/client/ClientModEvents").contains(
                        "io/github/jasonsimpart/client/ItemUnificationClient.register()V"),
                "ClientModEvents must register the client item unification handler");
        check(readMethodCalls("io/github/jasonsimpart/client/ClientModEvents").contains(
                        "io/github/jasonsimpart/compat/unification/ClientItemUnificationCache.clear()V"),
                "ClientModEvents logout must clear ClientItemUnificationCache");
        check(readMethodCalls("io/github/jasonsimpart/network/ModNetwork").stream()
                        .noneMatch(call -> call.contains("ClientItemUnificationCache")),
                "ModNetwork server-stop cleanup must not clear the client cache");
        check("Lnet/minecraft/world/item/CreativeModeTab$ItemDisplayParameters;".equals(
                        readFields("net/minecraft/world/item/CreativeModeTabs").get("CACHED_PARAMETERS")),
                "CreativeModeTabs.CACHED_PARAMETERS field changed");
        check(readMethods("net/minecraft/world/item/CreativeModeTabs").contains(
                        "tryRebuildTabContents(Lnet/minecraft/world/flag/FeatureFlagSet;ZLnet/minecraft/core/HolderLookup$Provider;)Z"),
                "CreativeModeTabs.tryRebuildTabContents signature changed");
        Set<String> screenCalls = readMethodCalls("net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen");
        check(readMethods("net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen")
                        .contains("containerTick()V"),
                "CreativeModeInventoryScreen.containerTick signature changed");
        check(screenCalls.contains(
                        "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen.tryRefreshInvalidatedTabs(Lnet/minecraft/world/flag/FeatureFlagSet;ZLnet/minecraft/core/HolderLookup$Provider;)V"),
                "CreativeModeInventoryScreen.containerTick must call tryRefreshInvalidatedTabs");
        check(screenCalls.contains(
                        "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen.tryRebuildTabContents(Lnet/minecraft/client/multiplayer/SessionSearchTrees;Lnet/minecraft/world/flag/FeatureFlagSet;ZLnet/minecraft/core/HolderLookup$Provider;)Z"),
                "CreativeModeInventoryScreen.tryRefreshInvalidatedTabs must call the search-tree-aware tryRebuildTabContents");
        check(screenCalls.stream().anyMatch(call ->
                        call.startsWith("net/minecraft/client/multiplayer/SessionSearchTrees.updateCreativeTooltips(")),
                "CreativeModeInventoryScreen tab rebuild must update SessionSearchTrees tooltips");
        check(screenCalls.stream().anyMatch(call ->
                        call.startsWith("net/minecraft/client/multiplayer/SessionSearchTrees.updateCreativeTags(")),
                "CreativeModeInventoryScreen tab rebuild must update SessionSearchTrees tags");

        Map<String, String> accessorValues = readAccessorValues(
                "io/github/jasonsimpart/mixin/minecraft/CreativeModeTabsAccessor");
        String accessorDescriptor =
                "createdelightcore$setCachedParameters(Lnet/minecraft/world/item/CreativeModeTab$ItemDisplayParameters;)V";
        check(accessorValues.containsKey(accessorDescriptor),
                "CreativeModeTabsAccessor must declare the CACHED_PARAMETERS setter descriptor");
        check("CACHED_PARAMETERS".equals(accessorValues.get(accessorDescriptor)),
                "CreativeModeTabsAccessor must target the CACHED_PARAMETERS annotation value");
        check(!readMethods("io/github/jasonsimpart/compat/unification/ItemUnificationSyncPayload").isEmpty(),
                "ItemUnificationSyncPayload class should exist");

        if (resourcesDir == null || resourcesDir.isBlank()) {
            throw new AssertionError(
                    "itemUnification.resourcesDir system property is required (build.gradle wires it to src/main/resources)");
        }
        JsonObject mixinConfig = JsonParser.parseString(
                Files.readString(Path.of(resourcesDir, "createdelightcore.mixins.json"))).getAsJsonObject();
        JsonArray commonMixins = mixinConfig.getAsJsonArray("mixins");
        JsonArray clientMixins = mixinConfig.getAsJsonArray("client");
        check(containsString(commonMixins, "minecraft.SimpleJsonResourceReloadListenerMixin"),
                "SimpleJsonResourceReloadListenerMixin is not registered in createdelightcore.mixins.json");
        check(containsString(commonMixins, "minecraft.TagLoaderMixin"),
                "TagLoaderMixin is not registered in createdelightcore.mixins.json");
        check(containsString(clientMixins, "minecraft.CreativeModeTabsAccessor"),
                "CreativeModeTabsAccessor is not registered in the client mixin list");
        check(!containsString(commonMixins, "minecraft.CreativeModeTabsAccessor"),
                "CreativeModeTabsAccessor must not be registered in the common mixin list");
        check(readMethodCalls("io/github/jasonsimpart/network/ModNetwork").stream()
                        .anyMatch(call -> call.contains("ItemUnificationSyncPayload")),
                "ModNetwork must register the item unification sync payload");
    }

    private static void assertRecipeRewrite(String input, Map<ResourceLocation, ResourceLocation> replacements,
                                            String expected) {
        JsonElement actual = ItemUnification.rewriteRecipeJson(JsonParser.parseString(input), replacements);
        JsonElement want = JsonParser.parseString(expected);
        if (!want.equals(actual)) {
            throw new AssertionError("Recipe rewrite mismatch\nexpected: " + want + "\nactual:   " + actual);
        }
        checks++;
    }

    private static void assertLootRewrite(String input, Map<ResourceLocation, ResourceLocation> replacements,
                                          String expected) {
        JsonElement actual = ItemUnification.rewriteLootTableJson(JsonParser.parseString(input), replacements);
        JsonElement want = JsonParser.parseString(expected);
        if (!want.equals(actual)) {
            throw new AssertionError("Loot table rewrite mismatch\nexpected: " + want + "\nactual:   " + actual);
        }
        checks++;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static void equal(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + "\nexpected: " + expected + "\nactual:   " + actual);
        }
        checks++;
    }

    private static ResourceLocation id(String value) {
        return ResourceLocation.parse(value);
    }

    private static Set<String> readMethods(String internalName) throws IOException {
        Set<String> methods = new LinkedHashSet<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                methods.add(name + descriptor);
                return null;
            }
        });
        return methods;
    }

    private static Map<String, String> readFields(String internalName) throws IOException {
        Map<String, String> fields = new LinkedHashMap<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                fields.put(name, descriptor);
                return null;
            }
        });
        return fields;
    }

    private static String readSuperName(String internalName) throws IOException {
        final String[] superName = new String[1];
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature,
                              String parent, String[] interfaces) {
                superName[0] = parent;
            }
        });
        return superName[0];
    }

    private static Set<String> readMethodCalls(String internalName) throws IOException {
        Set<String> calls = new LinkedHashSet<>();
        for (Set<String> methodCalls : readMethodCallsByName(internalName).values()) {
            calls.addAll(methodCalls);
        }
        return calls;
    }

    private static Map<String, Set<String>> readMethodCallsByName(String internalName) throws IOException {
        Map<String, Set<String>> callsByName = new LinkedHashMap<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                Set<String> calls = callsByName.computeIfAbsent(name + descriptor, ignored -> new LinkedHashSet<>());
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName,
                                                String methodDescriptor, boolean isInterface) {
                        calls.add(owner + "." + methodName + methodDescriptor);
                    }
                };
            }
        });
        return callsByName;
    }

    private static Set<String> reachableClientCalls(String internalName, Map<String, Set<String>> callsByName,
                                                    String rootMethod) {
        Set<String> reachable = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        List<String> pending = new ArrayList<>();
        pending.add(rootMethod);
        String ownPrefix = internalName + ".";
        while (!pending.isEmpty()) {
            String method = pending.remove(pending.size() - 1);
            if (!visited.add(method)) {
                continue;
            }
            Set<String> calls = callsByName.get(method);
            if (calls == null) {
                continue;
            }
            for (String call : calls) {
                reachable.add(call);
                if (call.startsWith(ownPrefix)) {
                    pending.add(call.substring(ownPrefix.length()));
                }
            }
        }
        return reachable;
    }

    private static Set<String> readFieldRefs(String internalName) throws IOException {
        Set<String> fields = new LinkedHashSet<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                        fields.add(owner + "." + fieldName + ":" + fieldDescriptor);
                    }
                };
            }
        });
        return fields;
    }

    private static List<InjectHandler> readInjectHandlers(String internalName) throws IOException {
        List<InjectHandler> handlers = new ArrayList<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                List<String> targetMethods = new ArrayList<>();
                boolean[] isInject = new boolean[1];
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                        if (!"Lorg/spongepowered/asm/mixin/injection/Inject;".equals(annotationDescriptor)) {
                            return null;
                        }
                        isInject[0] = true;
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String key, Object value) {
                                if ("method".equals(key)) {
                                    collectStrings(value, targetMethods);
                                }
                            }

                            @Override
                            public AnnotationVisitor visitArray(String key) {
                                if ("method".equals(key)) {
                                    return new AnnotationVisitor(Opcodes.ASM9) {
                                        @Override
                                        public void visit(String ignored, Object value) {
                                            collectStrings(value, targetMethods);
                                        }
                                    };
                                }
                                return null;
                            }
                        };
                    }

                    @Override
                    public void visitEnd() {
                        if (isInject[0]) {
                            handlers.add(new InjectHandler(name, descriptor, List.copyOf(targetMethods)));
                        }
                    }
                };
            }
        });
        return handlers;
    }

    private static void collectStrings(Object value, List<String> target) {
        if (value instanceof String string) {
            target.add(string);
        } else if (value instanceof String[] strings) {
            target.addAll(List.of(strings));
        }
    }

    private static boolean containsString(JsonArray array, String value) {
        for (JsonElement element : array) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
                    && value.equals(element.getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> readAccessorValues(String internalName) throws IOException {
        Map<String, String> accessors = new LinkedHashMap<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                String[] value = new String[1];
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                        if (!"Lorg/spongepowered/asm/mixin/gen/Accessor;".equals(annotationDescriptor)) {
                            return null;
                        }
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String key, Object annotationValue) {
                                if ("value".equals(key) && annotationValue instanceof String string) {
                                    value[0] = string;
                                }
                            }
                        };
                    }

                    @Override
                    public void visitEnd() {
                        if (value[0] != null) {
                            accessors.put(name + descriptor, value[0]);
                        }
                    }
                };
            }
        });
        return accessors;
    }

    private static void readClass(String internalName, ClassVisitor visitor) throws IOException {
        String resource = internalName + ".class";
        try (InputStream stream = ItemUnificationTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + internalName);
            }
            new ClassReader(stream).accept(visitor, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
    }

    private record InjectHandler(String name, String descriptor, List<String> targetMethods) {
    }
}
