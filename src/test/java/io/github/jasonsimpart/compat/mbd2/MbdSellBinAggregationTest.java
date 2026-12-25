package io.github.jasonsimpart.compat.mbd2;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Plain Java checks for sell-bin settlement aggregation and economy values.json.
 * Does not start Minecraft.
 */
public final class MbdSellBinAggregationTest {
    private MbdSellBinAggregationTest() {
    }

    public static void main(String[] args) {
        samePlayerAggregatesValueAndLines();
        distinctPlayersStayIsolated();
        invalidRecordsAreIgnored();
        saturatingAddDoesNotOverflow();
        drainEmptiesAndClearDiscards();
        valuesJsonContainsFrostedGingerbreadAndDropsBabyDragonEgg();
        recipeMultiplierUsesCraftingType();
        recipeMultiplierFallsBackForUnregisteredFermenting();
        recipeMultiplierUsesCraftingSerializerWhenTypeMissing();
        recipeMultiplierUsesDefaultWhenBothKeysNull();
        System.out.println("Sell-bin aggregation: 10 scenarios passed");
    }

    private static void samePlayerAggregatesValueAndLines() {
        var aggregator = new MbdSellBin.SettlementAggregator<String>();
        UUID player = UUID.fromString("11111111-1111-1111-1111-111111111111");
        aggregator.record(player, 10L, List.of("line-a", "line-b"));
        aggregator.record(player, 5L, List.of("line-c"));
        Map<UUID, MbdSellBin.SettlementEntry<String>> batch = aggregator.drain();
        equal(1, batch.size(), "same player should produce one summary");
        MbdSellBin.SettlementEntry<String> summary = batch.get(player);
        equal(15L, summary.totalValue(), "same-player totals should combine");
        equal(List.of("line-a", "line-b", "line-c"), summary.lines(), "receipt lines should keep insertion order");
    }

    private static void distinctPlayersStayIsolated() {
        var aggregator = new MbdSellBin.SettlementAggregator<String>();
        UUID first = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID second = UUID.fromString("33333333-3333-3333-3333-333333333333");
        aggregator.record(first, 1L, List.of("first-1"));
        aggregator.record(second, 2L, List.of("second-1"));
        aggregator.record(first, 3L, List.of("first-2"));
        Map<UUID, MbdSellBin.SettlementEntry<String>> batch = aggregator.drain();
        equal(List.of(first, second), new ArrayList<>(batch.keySet()), "player insertion order should be preserved");
        equal(4L, batch.get(first).totalValue(), "first player total should stay isolated");
        equal(2L, batch.get(second).totalValue(), "second player total should stay isolated");
        equal(List.of("first-1", "first-2"), batch.get(first).lines(), "first player lines should stay isolated");
        equal(List.of("second-1"), batch.get(second).lines(), "second player lines should stay isolated");
    }

    private static void invalidRecordsAreIgnored() {
        var aggregator = new MbdSellBin.SettlementAggregator<String>();
        UUID player = UUID.fromString("44444444-4444-4444-4444-444444444444");
        aggregator.record(null, 10L, List.of("null-player"));
        aggregator.record(player, 0L, List.of("zero"));
        aggregator.record(player, -5L, List.of("negative"));
        if (!aggregator.isEmpty()) {
            throw new AssertionError("zero/negative value or null player UUID must not create entries");
        }
        equal(0, aggregator.drain().size(), "ignored records should leave drain empty");
    }

    private static void saturatingAddDoesNotOverflow() {
        var aggregator = new MbdSellBin.SettlementAggregator<String>();
        UUID player = UUID.fromString("55555555-5555-5555-5555-555555555555");
        aggregator.record(player, Long.MAX_VALUE - 5L, List.of());
        aggregator.record(player, 100L, List.of());
        equal(Long.MAX_VALUE, aggregator.drain().get(player).totalValue(), "addition should saturate at Long.MAX_VALUE");
    }

    private static void drainEmptiesAndClearDiscards() {
        var aggregator = new MbdSellBin.SettlementAggregator<String>();
        UUID player = UUID.fromString("66666666-6666-6666-6666-666666666666");
        aggregator.record(player, 7L, List.of("queued"));
        Map<UUID, MbdSellBin.SettlementEntry<String>> first = aggregator.drain();
        equal(1, first.size(), "first drain should return queued entries");
        if (!aggregator.drain().isEmpty()) {
            throw new AssertionError("subsequent drain should be empty");
        }
        aggregator.record(player, 9L, List.of("discard-me"));
        aggregator.clear();
        if (!aggregator.isEmpty() || !aggregator.drain().isEmpty()) {
            throw new AssertionError("clear should discard queued entries");
        }
    }

    private static void valuesJsonContainsFrostedGingerbreadAndDropsBabyDragonEgg() {
        String resourcesDir = System.getProperty("sellbin.resourcesDir");
        if (resourcesDir == null || resourcesDir.isBlank()) {
            throw new AssertionError("sellbin.resourcesDir system property is required");
        }
        Path path = Path.of(resourcesDir, "assets", "createdelightcore", "economy", "values.json");
        JsonObject base;
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            base = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("base");
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        if (base == null) {
            throw new AssertionError("values.json is missing the base object");
        }
        if (!base.has("alexscavesup:frosted_gingerbread_block")) {
            throw new AssertionError("base is missing alexscavesup:frosted_gingerbread_block");
        }
        equal(2, base.get("alexscavesup:frosted_gingerbread_block").getAsInt(),
                "alexscavesup:frosted_gingerbread_block value");
        if (base.has("endertrigon:baby_dragon_egg")) {
            throw new AssertionError("base should not contain endertrigon:baby_dragon_egg");
        }
    }

    private static void recipeMultiplierUsesCraftingType() {
        equal(1.0, MbdRecipeValues.recipeMultiplier(valuesJson(), ResourceLocation.parse("minecraft:crafting"), null),
                "registered crafting type should use recipe_multipliers.crafting");
    }

    private static void recipeMultiplierFallsBackForUnregisteredFermenting() {
        equal(2.0, MbdRecipeValues.recipeMultiplier(valuesJson(), null, ResourceLocation.parse("vintagedelight:fermenting")),
                "unregistered fermenting serializer should use default multiplier without NPE");
    }

    private static void recipeMultiplierUsesCraftingSerializerWhenTypeMissing() {
        equal(1.0, MbdRecipeValues.recipeMultiplier(valuesJson(), null, ResourceLocation.parse("minecraft:crafting")),
                "crafting serializer fallback should use recipe_multipliers.crafting");
    }

    private static void recipeMultiplierUsesDefaultWhenBothKeysNull() {
        equal(2.0, MbdRecipeValues.recipeMultiplier(valuesJson(), null, null),
                "null type and serializer should use default multiplier without NPE");
    }

    private static JsonObject valuesJson() {
        Path path = Path.of(System.getProperty("sellbin.resourcesDir"), "assets", "createdelightcore", "economy", "values.json");
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void equal(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equal(double expected, double actual, String message) {
        if (Double.compare(expected, actual) != 0) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equal(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
