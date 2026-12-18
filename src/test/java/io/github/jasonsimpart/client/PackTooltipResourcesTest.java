package io.github.jasonsimpart.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class PackTooltipResourcesTest {
    private static final List<String> REQUIRED_LANG_KEYS = List.of(
            "tooltip.createdelightcore.pack.shift_wolframite_ore",
            "tooltip.createdelightcore.pack.shift_prospector",
            "tooltip.createdelightcore.pack.shift_cream_cake",
            "tooltip.createdelightcore.pack.shift_tiramisu",
            "tooltip.createdelightcore.pack.ctrl_mould_pound_cake",
            "tooltip.createdelightcore.pack.multi_fluid_tank",
            "tooltip.createdelightcore.pack.cave_map",
            "tooltip.createdelightcore.pack.shattered_dimensional_carver",
            "tooltip.createdelightcore.pack.magnetic_flux_density",
            "message.createdelightcore.gate_of_eternal_cold.mars_only",
            "tooltip.createdelightcore.gate_of_eternal_cold.mars_only");
    private static final Set<String> VALID_MODES = Set.of("shift", "ctrl");

    static void run() {
        try {
            packTooltipsJsonIsValidAndContainsRequiredEntries();
            everyPackTooltipEntryHasValidModesAndMatchingLangKeys();
            parseModesIgnoresBlankAndUnknownTokens();
            bilingualPackTooltipKeysArePresent();
            langFilesHaveNoDuplicateKeys();
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void packTooltipsJsonIsValidAndContainsRequiredEntries() throws IOException {
        JsonObject json = readJson(resource("assets/createdelightcore/pack_tooltips.json"));
        checkEquals("shift", modes(json.get("createmetallurgy:wolframite_ore")));
        checkEquals("shift", modes(json.get("createdelightcore:prospector")));
        checkEquals("shift", modes(json.get("bakeries:cream_cake")));
        checkEquals("shift", modes(json.get("bakeries:tiramisu")));
        checkEquals("ctrl", modes(json.get("bakeries:mould_pound_cake")));
        check(json.get("createmetallurgy:wolframite_ore").isJsonPrimitive(), "wolframite_ore must be a string");
        check(json.get("createdelightcore:prospector").isJsonPrimitive(), "prospector must be a string");
        check(json.get("bakeries:cream_cake").isJsonPrimitive(), "cream_cake must be a string");
        check(json.get("bakeries:tiramisu").isJsonPrimitive(), "tiramisu must be a string");
        check(json.get("bakeries:mould_pound_cake").isJsonPrimitive(), "mould_pound_cake must be a string");
        check(!json.has("bakeries:cake_roll"), "bakeries:cake_roll should be absent");
        check(!json.has("kinetic_pixel:graycottonseed"), "kinetic_pixel:graycottonseed should be absent");
        check(!json.has("cosmopolitan:birch_cookie"), "cosmopolitan:birch_cookie should be absent");
    }

    private static void everyPackTooltipEntryHasValidModesAndMatchingLangKeys() throws IOException {
        JsonObject json = readJson(resource("assets/createdelightcore/pack_tooltips.json"));
        Set<String> en = readJson(resource("assets/createdelightcore/lang/en_us.json")).keySet();
        Set<String> zh = readJson(resource("assets/createdelightcore/lang/zh_cn.json")).keySet();
        check(en.contains("tooltip.createdelightcore.pack.hold_shift"), "missing en_us hold_shift");
        check(en.contains("tooltip.createdelightcore.pack.hold_ctrl"), "missing en_us hold_ctrl");
        check(zh.contains("tooltip.createdelightcore.pack.hold_shift"), "missing zh_cn hold_shift");
        check(zh.contains("tooltip.createdelightcore.pack.hold_ctrl"), "missing zh_cn hold_ctrl");
        checkEquals(26, json.size());
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            JsonElement value = entry.getValue();
            check(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString(),
                    entry.getKey() + " must use a string mode");
            List<String> parsed = PackItemTooltips.parseModes(value.getAsString());
            check(!parsed.isEmpty(), entry.getKey() + " has no valid shift/ctrl modes");
            for (String mode : parsed) {
                check(VALID_MODES.contains(mode), entry.getKey() + " has invalid mode " + mode);
                String path = entry.getKey().split(":", 2)[1];
                String key = "tooltip.createdelightcore.pack." + mode + "_" + path;
                check(en.contains(key), "missing en_us key " + key);
                check(zh.contains(key), "missing zh_cn key " + key);
            }
        }
    }

    private static void parseModesIgnoresBlankAndUnknownTokens() {
        checkEquals(List.of(), PackItemTooltips.parseModes(""));
        checkEquals(List.of(), PackItemTooltips.parseModes("   "));
        checkEquals(List.of(), PackItemTooltips.parseModes(",,"));
        checkEquals(List.of(), PackItemTooltips.parseModes("unknown"));
        checkEquals(List.of(), PackItemTooltips.parseModes("foo,bar"));
        checkEquals(List.of("shift"), PackItemTooltips.parseModes("shift,foo"));
        checkEquals(List.of("ctrl"), PackItemTooltips.parseModes(" ,ctrl, "));
        checkEquals(List.of("shift", "ctrl"), PackItemTooltips.parseModes(" shift , ctrl "));
        for (String mode : PackItemTooltips.parseModes("")) {
            throw new AssertionError("blank parseModes emitted " + mode);
        }
        for (String mode : PackItemTooltips.parseModes("unknown,, ")) {
            throw new AssertionError("unknown parseModes emitted " + mode);
        }
    }

    private static void bilingualPackTooltipKeysArePresent() throws IOException {
        Set<String> en = readJson(resource("assets/createdelightcore/lang/en_us.json")).keySet();
        Set<String> zh = readJson(resource("assets/createdelightcore/lang/zh_cn.json")).keySet();
        for (String key : REQUIRED_LANG_KEYS) {
            check(en.contains(key), "missing en_us key " + key);
            check(zh.contains(key), "missing zh_cn key " + key);
        }
        check(zh.contains("tooltip.createdelightcore.shift_prospector"), "preserved shift_prospector");
        checkEquals("§7右键以显示§b最近§7矿脉§b距离§7及§b方位",
                readJson(resource("assets/createdelightcore/lang/zh_cn.json"))
                        .get("tooltip.createdelightcore.shift_prospector").getAsString());
    }

    private static void langFilesHaveNoDuplicateKeys() throws IOException {
        assertNoDuplicateJsonKeys(resource("assets/createdelightcore/lang/en_us.json"));
        assertNoDuplicateJsonKeys(resource("assets/createdelightcore/lang/zh_cn.json"));
    }

    private static void assertNoDuplicateJsonKeys(Path path) throws IOException {
        try (JsonReader reader = new JsonReader(Files.newBufferedReader(path, StandardCharsets.UTF_8))) {
            assertNoDuplicateKeysInValue(reader, path.toString());
        }
    }

    private static void assertNoDuplicateKeysInValue(JsonReader reader, String source) throws IOException {
        JsonToken token = reader.peek();
        if (token == JsonToken.BEGIN_OBJECT) {
            reader.beginObject();
            Set<String> keys = new HashSet<>();
            while (reader.hasNext()) {
                String key = reader.nextName();
                if (!keys.add(key)) {
                    throw new AssertionError("duplicate JSON key '" + key + "' in " + source);
                }
                assertNoDuplicateKeysInValue(reader, source);
            }
            reader.endObject();
            return;
        }
        if (token == JsonToken.BEGIN_ARRAY) {
            reader.beginArray();
            while (reader.hasNext()) {
                assertNoDuplicateKeysInValue(reader, source);
            }
            reader.endArray();
            return;
        }
        reader.skipValue();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("expected " + expected + " but was " + actual);
        }
    }

    private static Path resource(String relative) {
        String root = System.getProperty("p21.resourcesDir");
        Path base = (root == null || root.isBlank())
                ? Path.of("src/main/resources")
                : Path.of(root);
        return base.resolve(relative);
    }

    private static JsonObject readJson(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static String modes(JsonElement value) {
        if (value.isJsonArray()) {
            var builder = new StringBuilder();
            for (JsonElement element : value.getAsJsonArray()) {
                if (builder.length() > 0) {
                    builder.append(',');
                }
                builder.append(element.getAsString());
            }
            return builder.toString();
        }
        return value.getAsString();
    }
}
