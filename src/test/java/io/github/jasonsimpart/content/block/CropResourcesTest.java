package io.github.jasonsimpart.content.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Plain Java checks for the gray cotton / artemisia argyi crop resources.
 * Validates blockstates, models, textures, loot tables, tags, compostables and lang entries
 * without starting Minecraft.
 */
public final class CropResourcesTest {
    private static final String MOD_ID = "createdelightcore";
    private static final List<String> CROPS = List.of("graycotton", "artemisia_argyi");
    private static final List<String> ITEMS = List.of("graycotton", "graycotton_seed", "mugwort", "artemisia_argyi_seed");
    private static final List<String> TEXTURES = List.of(
            "block/artemisia_argyi_stage0",
            "block/artemisia_argyi_stage1",
            "block/artemisia_argyi_stage2",
            "block/artemisia_argyi_stage3",
            "block/graycotton_stage0",
            "block/graycotton_stage1",
            "block/graycotton_stage2",
            "block/graycotton_stage3",
            "item/artemisia_argyi_seed",
            "item/graycotton",
            "item/graycotton_seed",
            "item/mugwort"
    );

    private CropResourcesTest() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        try {
            blockstatesAreWired();
            blockModelsAreCutoutCrops();
            itemModelsAreGenerated();
            texturesAreValid16x16Rgba();
            lootTablesMatchCropSchema();
            tagsAreWired();
            compostablesDataMapIsComplete();
            langEntriesAreExactAndTypoFree();
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        System.out.println("Crop resources: blockstates, models, 12 textures, loot tables, tags, compostables and lang passed");
    }

    private static void blockstatesAreWired() throws IOException {
        for (String crop : CROPS) {
            JsonObject root = readJson(resource("assets/" + MOD_ID + "/blockstates/" + crop + ".json"));
            JsonObject variants = root.getAsJsonObject("variants");
            check(variants != null, crop + " blockstate missing variants");
            checkEquals(4, variants.size(), crop + " blockstate must define exactly ages 0..3");
            for (int age = 0; age <= 3; age++) {
                JsonObject variant = variants.getAsJsonObject("age=" + age);
                check(variant != null, crop + " blockstate missing age=" + age);
                checkEquals(MOD_ID + ":block/" + crop + "_stage" + age, variant.get("model").getAsString(),
                        crop + " age=" + age + " model");
            }
        }
    }

    private static void blockModelsAreCutoutCrops() throws IOException {
        for (String crop : CROPS) {
            for (int age = 0; age <= 3; age++) {
                String stage = crop + "_stage" + age;
                JsonObject model = readJson(resource("assets/" + MOD_ID + "/models/block/" + stage + ".json"));
                checkEquals("minecraft:block/crop", model.get("parent").getAsString(), stage + " parent");
                checkEquals("minecraft:cutout", model.get("render_type").getAsString(), stage + " render_type");
                JsonObject textures = model.getAsJsonObject("textures");
                check(textures != null, stage + " missing textures");
                checkEquals(MOD_ID + ":block/" + stage, textures.get("crop").getAsString(), stage + " crop texture");
            }
        }
    }

    private static void itemModelsAreGenerated() throws IOException {
        for (String item : ITEMS) {
            JsonObject model = readJson(resource("assets/" + MOD_ID + "/models/item/" + item + ".json"));
            checkEquals("minecraft:item/generated", model.get("parent").getAsString(), item + " parent");
            JsonObject textures = model.getAsJsonObject("textures");
            check(textures != null, item + " missing textures");
            checkEquals(MOD_ID + ":item/" + item, textures.get("layer0").getAsString(), item + " layer0");
        }
    }

    private static void texturesAreValid16x16Rgba() throws IOException {
        for (String texture : TEXTURES) {
            Path path = resource("assets/" + MOD_ID + "/textures/" + texture + ".png");
            check(Files.isRegularFile(path), "missing texture " + texture + ".png");
            byte[] bytes = Files.readAllBytes(path);
            check(bytes.length >= 33, texture + ".png is too short");
            byte[] signature = {(byte) 0x89, (byte) 0x50, (byte) 0x4E, (byte) 0x47, (byte) 0x0D, (byte) 0x0A, (byte) 0x1A, (byte) 0x0A};
            for (int i = 0; i < signature.length; i++) {
                check(bytes[i] == signature[i], texture + ".png has an invalid PNG signature");
            }
            checkEquals(13, readInt(bytes, 8), texture + ".png IHDR length");
            checkEquals("IHDR", new String(bytes, 12, 4, StandardCharsets.US_ASCII), texture + ".png first chunk");
            checkEquals(16, readInt(bytes, 16), texture + ".png width");
            checkEquals(16, readInt(bytes, 20), texture + ".png height");
            checkEquals(8, bytes[24] & 0xFF, texture + ".png bit depth");
            checkEquals(6, bytes[25] & 0xFF, texture + ".png color type must be RGBA");

            BufferedImage image = ImageIO.read(path.toFile());
            check(image != null, texture + ".png could not be decoded");
            checkEquals(16, image.getWidth(), texture + ".png decoded width");
            checkEquals(16, image.getHeight(), texture + ".png decoded height");
            check(image.getColorModel().hasAlpha(), texture + ".png must have an alpha channel");
            int opaque = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if (((image.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                        opaque++;
                    }
                }
            }
            check(opaque > 0, texture + ".png must contain opaque pixels");
        }
        checkEquals(12, TEXTURES.size(), "expected 12 crop textures");
    }

    private static void lootTablesMatchCropSchema() throws IOException {
        assertCropLoot("graycotton", "graycotton_seed", "graycotton", 4, true);
        assertCropLoot("artemisia_argyi", "artemisia_argyi_seed", "mugwort", 3, false);
    }

    private static void assertCropLoot(String crop, String seed, String harvest, int poolCount, boolean hasBonusSeed) throws IOException {
        JsonObject root = readJson(resource("data/" + MOD_ID + "/loot_table/blocks/" + crop + ".json"));
        checkEquals("minecraft:block", root.get("type").getAsString(), crop + " loot type");
        checkEquals(MOD_ID + ":blocks/" + crop, root.get("random_sequence").getAsString(), crop + " random_sequence");
        JsonArray functions = root.getAsJsonArray("functions");
        check(functions != null && functions.size() == 1, crop + " must have exactly one top-level function");
        checkEquals("minecraft:explosion_decay", functions.get(0).getAsJsonObject().get("function").getAsString(),
                crop + " top-level function");
        JsonArray pools = root.getAsJsonArray("pools");
        check(pools != null, crop + " missing pools");
        checkEquals(poolCount, pools.size(), crop + " pool count");

        // Pool 1 (seed): mature branch with fortune bonus plus vanilla-style immature seed fallback.
        JsonObject seedPool = pools.get(0).getAsJsonObject();
        checkEquals(1.0F, seedPool.get("rolls").getAsFloat(), crop + " seed pool rolls");
        JsonObject alternatives = singleEntry(seedPool, crop + " seed pool");
        checkEquals("minecraft:alternatives", alternatives.get("type").getAsString(), crop + " seed pool entry type");
        JsonArray children = alternatives.getAsJsonArray("children");
        check(children != null && children.size() == 2, crop + " seed pool must have two alternative children");
        JsonObject matureSeed = children.get(0).getAsJsonObject();
        assertItemEntry(matureSeed, MOD_ID + ":" + seed, crop + " mature seed entry");
        assertAgeCondition(matureSeed.getAsJsonArray("conditions"), crop, crop + " mature seed condition");
        JsonArray seedFunctions = matureSeed.getAsJsonArray("functions");
        check(seedFunctions != null && seedFunctions.size() == 1, crop + " mature seed must have one apply_bonus function");
        JsonObject applyBonus = seedFunctions.get(0).getAsJsonObject();
        checkEquals("minecraft:apply_bonus", applyBonus.get("function").getAsString(), crop + " seed function");
        checkEquals("minecraft:fortune", applyBonus.get("enchantment").getAsString(), crop + " seed enchantment");
        checkEquals("minecraft:binomial_with_bonus_count", applyBonus.get("formula").getAsString(), crop + " seed formula");
        JsonObject parameters = applyBonus.getAsJsonObject("parameters");
        check(parameters != null, crop + " apply_bonus missing parameters");
        checkEquals(3, parameters.get("extra").getAsInt(), crop + " apply_bonus extra");
        checkFloat(0.5714286F, parameters.get("probability").getAsFloat(), crop + " apply_bonus probability");
        JsonObject immatureSeed = children.get(1).getAsJsonObject();
        assertItemEntry(immatureSeed, MOD_ID + ":" + seed, crop + " immature seed fallback");
        check(!immatureSeed.has("conditions"), crop + " immature seed fallback must be unconditional");

        // Pool 2 (mature harvest): guaranteed one crop item at age 3.
        JsonObject harvestPool = pools.get(1).getAsJsonObject();
        checkEquals(1.0F, harvestPool.get("rolls").getAsFloat(), crop + " harvest pool rolls");
        assertAgeCondition(harvestPool.getAsJsonArray("conditions"), crop, crop + " harvest condition");
        assertItemEntry(singleEntry(harvestPool, crop + " harvest pool"), MOD_ID + ":" + harvest, crop + " harvest entry");

        // Pool 3 (mature bonus harvest): 50% extra crop at age 3.
        JsonObject bonusHarvestPool = pools.get(2).getAsJsonObject();
        JsonArray bonusHarvestConditions = bonusHarvestPool.getAsJsonArray("conditions");
        check(bonusHarvestConditions != null && bonusHarvestConditions.size() == 2, crop + " bonus harvest must have two conditions");
        assertAgeConditionEntry(bonusHarvestConditions.get(0), crop, crop + " bonus harvest age condition");
        assertRandomChance(bonusHarvestConditions.get(1), 0.5F, crop + " bonus harvest random chance");
        assertItemEntry(singleEntry(bonusHarvestPool, crop + " bonus harvest pool"), MOD_ID + ":" + harvest, crop + " bonus harvest entry");

        if (hasBonusSeed) {
            // Pool 4 (mature bonus seed): 35% extra seed at age 3.
            JsonObject bonusSeedPool = pools.get(3).getAsJsonObject();
            JsonArray bonusSeedConditions = bonusSeedPool.getAsJsonArray("conditions");
            check(bonusSeedConditions != null && bonusSeedConditions.size() == 2, crop + " bonus seed must have two conditions");
            assertAgeConditionEntry(bonusSeedConditions.get(0), crop, crop + " bonus seed age condition");
            assertRandomChance(bonusSeedConditions.get(1), 0.35F, crop + " bonus seed random chance");
            assertItemEntry(singleEntry(bonusSeedPool, crop + " bonus seed pool"), MOD_ID + ":" + seed, crop + " bonus seed entry");
        }
    }

    private static void tagsAreWired() throws IOException {
        checkTag("data/minecraft/tags/block/crops.json", List.of(
                "createdelightcore:graycotton",
                "createdelightcore:artemisia_argyi"));
        checkTag("data/minecraft/tags/block/bee_growables.json", List.of(
                "createdelightcore:graycotton",
                "createdelightcore:artemisia_argyi"));
        checkTag("data/c/tags/item/crops.json", List.of(
                "#c:crops/graycotton",
                "#c:crops/mugwort"));
        checkTag("data/c/tags/item/crops/graycotton.json", List.of("createdelightcore:graycotton"));
        checkTag("data/c/tags/item/crops/mugwort.json", List.of("createdelightcore:mugwort"));
        checkTag("data/c/tags/item/seeds.json", List.of(
                "#c:seeds/graycotton",
                "#c:seeds/artemisia_argyi"));
        checkTag("data/c/tags/item/seeds/graycotton.json", List.of("createdelightcore:graycotton_seed"));
        checkTag("data/c/tags/item/seeds/artemisia_argyi.json", List.of("createdelightcore:artemisia_argyi_seed"));
        checkTag("data/minecraft/tags/item/villager_plantable_seeds.json", List.of(
                "createdelightcore:graycotton_seed",
                "createdelightcore:artemisia_argyi_seed"));
        checkTag("data/minecraft/tags/item/chicken_food.json", List.of(
                "createdelightcore:graycotton_seed",
                "createdelightcore:artemisia_argyi_seed"));
    }

    private static void checkTag(String path, List<String> expectedValues) throws IOException {
        JsonObject root = readJson(resource(path));
        check(root.has("replace") && !root.get("replace").getAsBoolean(), path + " must keep replace=false");
        JsonArray values = root.getAsJsonArray("values");
        check(values != null, path + " missing values");
        List<String> actual = new ArrayList<>();
        for (JsonElement value : values) {
            actual.add(value.getAsString());
        }
        checkEquals(expectedValues, actual, path + " values");
    }

    private static void compostablesDataMapIsComplete() throws IOException {
        JsonObject root = readJson(resource("data/neoforge/data_maps/item/compostables.json"));
        JsonObject values = root.getAsJsonObject("values");
        check(values != null, "compostables data map missing values");
        checkEquals(4, values.size(), "compostables data map entry count");
        assertCompostable(values, "createdelightcore:graycotton_seed", 0.3F);
        assertCompostable(values, "createdelightcore:artemisia_argyi_seed", 0.3F);
        assertCompostable(values, "createdelightcore:mugwort", 0.5F);
        assertCompostable(values, "createdelightcore:graycotton", 0.5F);
    }

    private static void assertCompostable(JsonObject values, String itemId, float expectedChance) {
        JsonObject entry = values.getAsJsonObject(itemId);
        check(entry != null, "missing compostable entry " + itemId);
        JsonElement chance = entry.get("chance");
        check(chance != null, "missing compostable chance for " + itemId);
        checkFloat(expectedChance, chance.getAsFloat(), itemId + " compost chance");
    }

    private static void langEntriesAreExactAndTypoFree() throws IOException {
        JsonObject enUs = readJson(resource("assets/" + MOD_ID + "/lang/en_us.json"));
        JsonObject zhCn = readJson(resource("assets/" + MOD_ID + "/lang/zh_cn.json"));
        checkLang(enUs, "block.createdelightcore.graycotton", "Gray Cotton");
        checkLang(enUs, "item.createdelightcore.graycotton", "Gray Cotton");
        checkLang(enUs, "item.createdelightcore.graycotton_seed", "Gray Cotton Seeds");
        checkLang(enUs, "block.createdelightcore.artemisia_argyi", "Artemisia Argyi");
        checkLang(enUs, "item.createdelightcore.mugwort", "Mugwort");
        checkLang(enUs, "item.createdelightcore.artemisia_argyi_seed", "Artemisia Argyi Seeds");
        checkLang(zhCn, "block.createdelightcore.graycotton", "灰棉花");
        checkLang(zhCn, "item.createdelightcore.graycotton", "灰棉花");
        checkLang(zhCn, "item.createdelightcore.graycotton_seed", "灰棉花种子");
        checkLang(zhCn, "block.createdelightcore.artemisia_argyi", "艾草");
        checkLang(zhCn, "item.createdelightcore.mugwort", "艾草");
        checkLang(zhCn, "item.createdelightcore.artemisia_argyi_seed", "艾草种子");
        for (String lang : List.of("en_us", "zh_cn")) {
            String text = Files.readString(resource("assets/" + MOD_ID + "/lang/" + lang + ".json"), StandardCharsets.UTF_8);
            check(!text.contains("adzuki_beans_seed"), lang + ".json must not contain the adzuki_beans_seed typo");
        }
    }

    private static void checkLang(JsonObject lang, String key, String expected) {
        JsonElement value = lang.get(key);
        check(value != null, "missing lang key " + key);
        checkEquals(expected, value.getAsString(), key);
    }

    private static void assertAgeCondition(JsonArray conditions, String crop, String message) {
        check(conditions != null && conditions.size() == 1, message + " must have exactly one condition");
        assertAgeConditionEntry(conditions.get(0), crop, message);
    }

    private static void assertAgeConditionEntry(JsonElement element, String crop, String message) {
        JsonObject condition = element.getAsJsonObject();
        checkEquals("minecraft:block_state_property", condition.get("condition").getAsString(), message + " condition type");
        checkEquals(MOD_ID + ":" + crop, condition.get("block").getAsString(), message + " block id");
        JsonObject properties = condition.getAsJsonObject("properties");
        check(properties != null && properties.size() == 1, message + " properties");
        checkEquals("3", properties.get("age").getAsString(), message + " age property");
    }

    private static void assertRandomChance(JsonElement element, float expectedChance, String message) {
        JsonObject condition = element.getAsJsonObject();
        checkEquals("minecraft:random_chance", condition.get("condition").getAsString(), message + " condition type");
        checkFloat(expectedChance, condition.get("chance").getAsFloat(), message + " chance");
    }

    private static void assertItemEntry(JsonObject entry, String expectedName, String message) {
        checkEquals("minecraft:item", entry.get("type").getAsString(), message + " type");
        checkEquals(expectedName, entry.get("name").getAsString(), message + " name");
    }

    private static JsonObject singleEntry(JsonObject pool, String message) {
        JsonArray entries = pool.getAsJsonArray("entries");
        check(entries != null && entries.size() == 1, message + " must have exactly one entry");
        return entries.get(0).getAsJsonObject();
    }

    private static int readInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 24)
                | ((bytes[offset + 1] & 0xFF) << 16)
                | ((bytes[offset + 2] & 0xFF) << 8)
                | (bytes[offset + 3] & 0xFF);
    }

    private static Path resource(String relative) {
        String root = System.getProperty("cropResources.resourcesDir");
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }

    private static void checkFloat(float expected, float actual, String message) {
        if (Math.abs(expected - actual) > 1.0E-6F) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }
}
