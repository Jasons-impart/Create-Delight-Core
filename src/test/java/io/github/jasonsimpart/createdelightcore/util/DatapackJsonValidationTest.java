package io.github.jasonsimpart.createdelightcore.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import io.github.jasonsimpart.createdelightcore.content.cooler.SnowmanCoolerFuelManager;
import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Plain JVM unit tests for DatapackJsonValidation: no Minecraft bootstrap required. */
public final class DatapackJsonValidationTest {
    public static void main(String[] args) {
        testRequireJsonObject();
        testResourceLocationParsing();
        testIntValidation();
        testResolveRegistered();
        testPutWithDuplicateCheck();
        testResourceLocationNaturalOrder();
        testSnowmanCoolerFuelManagerPlainJvmParse();
        System.out.println("DatapackJsonValidation tests: 7 groups passed");
    }

    private static void testSnowmanCoolerFuelManagerPlainJvmParse() {
        JsonObject overrideFalse = new JsonObject();
        overrideFalse.addProperty("freezing", false);
        overrideFalse.addProperty("superHeat", true);
        SnowmanCoolerFuelManager.Fuel normal = SnowmanCoolerFuelManager.parseFuel(overrideFalse);
        equal(new SnowmanCoolerFuelManager.Fuel(20, false, 1), normal,
                "Explicit freezing=false overrides legacy superHeat=true without bootstrap");

        JsonObject legacySuper = new JsonObject();
        legacySuper.addProperty("superHeat", true);
        SnowmanCoolerFuelManager.Fuel freezing = SnowmanCoolerFuelManager.parseFuel(legacySuper);
        equal(new SnowmanCoolerFuelManager.Fuel(32, true, 10), freezing,
                "Legacy superHeat=true uses freezing defaults without bootstrap");

        JsonObject zeroBurn = new JsonObject();
        zeroBurn.addProperty("burnTime", 0);
        expectThrows(JsonParseException.class,
                () -> SnowmanCoolerFuelManager.parseFuel(zeroBurn),
                "Invalid burnTime rejected on plain JVM");
    }

    private static void testRequireJsonObject() {
        JsonObject object = new JsonObject();
        object.addProperty("fluid", "minecraft:water");
        same(object, DatapackJsonValidation.requireJsonObject(object, "entry"), "Valid JsonObject returned unchanged");

        expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requireJsonObject(new JsonArray(), "array_entry"),
                "JsonArray rejected");
        expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requireJsonObject(new JsonPrimitive("text"), "string_entry"),
                "JsonPrimitive rejected");
        expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requireJsonObject(null, "null_entry"),
                "null rejected");
    }

    private static void testResourceLocationParsing() {
        JsonObject valid = new JsonObject();
        valid.addProperty("fluid", "createdelight:cryo_fuel");
        equal(ResourceLocation.parse("createdelight:cryo_fuel"),
                DatapackJsonValidation.requireResourceLocation(valid, "fluid"),
                "Required valid ResourceLocation parsed");
        equal(ResourceLocation.parse("createdelight:cryo_fuel"),
                DatapackJsonValidation.optionalResourceLocation(valid, "fluid"),
                "Optional present ResourceLocation parsed");

        JsonObject empty = new JsonObject();
        equal(null, DatapackJsonValidation.optionalResourceLocation(empty, "fluid"),
                "Optional missing ResourceLocation returns null");
        expectThrows(JsonSyntaxException.class,
                () -> DatapackJsonValidation.requireResourceLocation(empty, "fluid"),
                "Missing required ResourceLocation throws JsonSyntaxException");

        JsonObject badSpace = new JsonObject();
        badSpace.addProperty("fluid", "bad id");
        expectThrows(ResourceLocationException.class,
                () -> DatapackJsonValidation.requireResourceLocation(badSpace, "fluid"),
                "Space in ResourceLocation rejected");

        JsonObject badUpper = new JsonObject();
        badUpper.addProperty("fluid", "MineCraft:Water");
        expectThrows(ResourceLocationException.class,
                () -> DatapackJsonValidation.requireResourceLocation(badUpper, "fluid"),
                "Uppercase namespace rejected");
    }

    private static void testIntValidation() {
        String message = "burnTime must be positive; amountConsumedPerTick must be 1..1000";
        equal(1, DatapackJsonValidation.requirePositiveInt(1, message), "Positive min boundary");
        equal(1, DatapackJsonValidation.requireIntInRange(1, 1, 1000, message), "Range min boundary");
        equal(1000, DatapackJsonValidation.requireIntInRange(1000, 1, 1000, message), "Range max boundary");

        JsonParseException zeroPos = expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requirePositiveInt(0, message),
                "Zero rejected by requirePositiveInt");
        equal(message, zeroPos.getMessage(), "Exact message preserved for positive check");

        JsonParseException negPos = expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requirePositiveInt(-1, message),
                "Negative rejected by requirePositiveInt");
        equal(message, negPos.getMessage(), "Exact message preserved for negative check");

        JsonParseException zeroRange = expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requireIntInRange(0, 1, 1000, message),
                "Below range rejected");
        equal(message, zeroRange.getMessage(), "Exact message preserved below range");

        JsonParseException overRange = expectThrows(JsonParseException.class,
                () -> DatapackJsonValidation.requireIntInRange(1001, 1, 1000, message),
                "Above range rejected");
        equal(message, overRange.getMessage(), "Exact message preserved above range");
    }

    private static void testResolveRegistered() {
        String emptySentinel = "EMPTY";
        Map<ResourceLocation, String> registry = new HashMap<>();
        ResourceLocation known = ResourceLocation.parse("minecraft:water");
        ResourceLocation empty = ResourceLocation.parse("minecraft:empty");
        ResourceLocation missing = ResourceLocation.parse("minecraft:missing");
        registry.put(known, "WATER");
        registry.put(empty, emptySentinel);

        equal("WATER", DatapackJsonValidation.resolveRegistered(registry::get, known, emptySentinel),
                "Registered entry resolved");
        equal(null, DatapackJsonValidation.resolveRegistered(registry::get, empty, emptySentinel),
                "Empty sentinel treated as unregistered");
        equal(null, DatapackJsonValidation.resolveRegistered(registry::get, missing, emptySentinel),
                "Missing lookup treated as unregistered");
    }

    private static void testPutWithDuplicateCheck() {
        Map<String, Integer> map = new HashMap<>();
        AtomicInteger dupCount = new AtomicInteger();
        List<String> transitions = new ArrayList<>();

        equal(null, DatapackJsonValidation.putWithDuplicateCheck(map, "water", 10, (oldVal, newVal) -> {
            dupCount.incrementAndGet();
            transitions.add(oldVal + "->" + newVal);
        }), "First put returns null");
        equal(0, dupCount.get(), "No duplicate callback on first insert");

        equal(10, DatapackJsonValidation.putWithDuplicateCheck(map, "water", 20, (oldVal, newVal) -> {
            dupCount.incrementAndGet();
            transitions.add(oldVal + "->" + newVal);
        }), "Second put returns previous value");
        equal(1, dupCount.get(), "Duplicate callback invoked once");
        equal(List.of("10->20"), transitions, "Duplicate callback receives previous and new values");
        equal(20, map.get("water"), "Last write wins");
    }

    private static void testResourceLocationNaturalOrder() {
        List<String> sorted = List.of("zzz:alpha", "aaa:zeta", "aaa:same", "zzz:same").stream()
                .map(ResourceLocation::parse)
                .sorted(ResourceLocation::compareTo)
                .map(ResourceLocation::toString)
                .toList();
        equal(List.of("zzz:alpha", "aaa:same", "zzz:same", "aaa:zeta"), sorted,
                "ResourceLocation.compareTo orders by path before namespace");
    }

    private static void equal(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void same(Object expected, Object actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message);
        }
    }

    private static <T extends Throwable> T expectThrows(Class<T> type, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (type.isInstance(ex)) {
                return type.cast(ex);
            }
            throw new AssertionError(message + " (wrong exception: " + ex + ")", ex);
        }
        throw new AssertionError(message + " (expected " + type.getSimpleName() + ")");
    }
}
