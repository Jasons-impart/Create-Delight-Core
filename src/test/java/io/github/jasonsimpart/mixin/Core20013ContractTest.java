package io.github.jasonsimpart.mixin;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.github.jasonsimpart.util.ModIds;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Offline-safe contract checks for Create-Delight-Core 2.0.0.13:
 * QF mixin gating/config parity, Youkai sushi compat wiring and LegacyStructureLoot retirement.
 * Does not start Minecraft.
 */
public final class Core20013ContractTest {
    private static final String MIXIN_SOURCE_ROOT = "io/github/jasonsimpart/mixin";
    private static final String MIXIN_PACKAGE = "io.github.jasonsimpart.mixin.";
    private static final String YOUKAI_COMPAT_CLASS =
            "io/github/jasonsimpart/compat/youkaishomecoming/YoukaiSushiCompat";
    private static final List<String> EXPECTED_MIXINS = List.of(
            "mynethersdelight.PowderyCaneBlockMixin",
            "mynethersdelight.PowderyCannonBlockMixin",
            "trailandtalesdelight.BuddingLanternFruitBlockMixin",
            "casualness_delight.DeepFryingPanEntityMixin",
            "createbicbit.MechanicalFryerEntityMixin",
            "sollimepie.FoodTrackerMixin",
            "bakeries.DoughCraftingRecipeQualityMixin",
            "butchercraft.ButcherBlockBlockEntityQualityMixin",
            "butchercraft.MeatHookBlockEntityQualityMixin",
            "collectorsreap.FruitBushBlockQualityMixin",
            "collectorsreap.PortobelloColonyBlockMixin",
            "collectorsreap.TallBushCropBlockQualityMixin",
            "culturaldelights.CornBlockQualityMixin",
            "alexsmobs.WarpedToadPredationDamageMixin",
            "combat.bettercombat.ServerConfigMixin",
            "farmersrespite.TeaBushBlockMixin"
    );
    private static final List<String> NEW_MIXIN_PACKAGES = List.of(
            "mynethersdelight", "trailandtalesdelight", "casualness_delight", "createbicbit",
            "sollimepie", "butchercraft", "culturaldelights", "bakeries", "collectorsreap",
            "combat.bettercombat", "farmersrespite", "ali", "jei"
    );
    private static final List<String> EXPECTED_CLIENT_MIXINS = List.of(
            "client.createnewage.CNAPondersMixin",
            "client.vintageimprovements.VintagePonderSceneMixin",
            "client.vintageimprovements.VintagePonderTagMixin",
            "minecraft.CreativeModeInventoryScreenMixin",
            "minecraft.CreativeModeTabsAccessor",
            "minecraft.CreativeTabsScreenPageMixin",
            "xaero.MinimapInternetMixin",
            "xaero.PatreonMixin",
            "xaero.WorldMapInternetMixin",
            "create.AnimatedSpoutMixin",
            "tetra.HoloItemsGuiPaginationMixin",
            "ali.AliGenericUtilsMixin",
            "jei.AnvilRecipeMixin"
    );
    private static final Set<String> CLIENT_ONLY_NEW_MIXIN_PACKAGES = Set.of("ali", "jei");
    private static final Set<String> AE2_STABILITY_MIXINS = Set.of(
            "ae2.AEBaseEntityBlockMixin",
            "ae2.QuantumClusterMixin"
    );
    private static final List<String> SKIPPED_ALI_MIXINS = List.of(
            "ali.AliJeiCompatibilityMixin",
            "ali.AliJeiScrollWidgetMixin"
    );
    private static final List<String> EXPECTED_YOUKAI_LITERALS = List.of(
            "roe", "pufferfish", "cooked_pufferfish", "uni", "tropical", "shrimp", "clam", "radgill",
            "mayonnaise", "tendril", "avocado", "chicken", "tripodfish", "sea_pig", "lanternfish",
            "c:roe", "c:pufferfish", "c:tropical", "c:shrimps", "c:foods/raw_clam", "c:foods/cooked_chicken",
            "crabbersdelight:cooked_pufferfish_slice", "collectorsreap:uni", "alexscavesup:radgill",
            "create_bic_bit:mayonnaise_bottle", "silentsdelight:sculk_sensor_tendril",
            "culturaldelights:cut_avocado", "alexscavesup:tripodfish", "alexscavesup:sea_pig",
            "alexscavesup:lanternfish",
            "sauce/mayonnaise", "ingredient/tendril", "ingredient/avocado", "ingredient/chicken",
            "ingredient/tripodfish", "ingredient/sea_pig", "ingredient/lanternfish",
            "silentsdelight:sculk_sensor_tendril_roll", "culturaldelights:midori_roll",
            "culturaldelights:chicken_roll", "alexscavesup:deep_sea_sushi_roll",
            "sculk_sensor_tendril_roll", "midori_roll", "chicken_roll", "deep_sea_roll"
    );
    private static int checks;

    private Core20013ContractTest() {
    }

    public static void main(String[] args) throws IOException {
        run(System.getProperty("core20013.resourcesDir"), System.getProperty("core20013.sourceDir"));
    }

    public static void run(String resourcesDir, String sourceDir) throws IOException {
        if (resourcesDir == null || resourcesDir.isBlank() || sourceDir == null || sourceDir.isBlank()) {
            throw new IllegalArgumentException("core20013.resourcesDir and core20013.sourceDir are required");
        }
        Path resources = Path.of(resourcesDir);
        Path sources = Path.of(sourceDir);
        verifyMixinGating(sources);
        verifyMixinPluginDecisions();
        verifyMixinConfigParity(resources, sources);
        verifyPortedMixinSources(sources);
        verifyYoukaiCompat(sources);
        verifyLegacyStructureLootRetired(resources, sources);
        System.out.println("Core 2.0.0.13 contract: " + checks + " checks passed");
    }

    private static void verifyMixinGating(Path sources) throws IOException {
        expectEquals("mynethersdelight", ModIds.MY_NETHER_DELIGHT, "ModIds.MY_NETHER_DELIGHT");
        expectEquals("trailandtales_delight", ModIds.TRAILANDTALES_DELIGHT, "ModIds.TRAILANDTALES_DELIGHT");
        expectEquals("casualnessdelight", ModIds.CASUALNESS_DELIGHT, "ModIds.CASUALNESS_DELIGHT");
        expectEquals("create_bic_bit", ModIds.CREATE_BITTERBALLEN, "ModIds.CREATE_BITTERBALLEN");
        expectEquals("youkaishomecoming", ModIds.YOUKAISHOMECOMING, "ModIds.YOUKAISHOMECOMING");
        expectEquals("quality_food", ModIds.QUALITY_FOOD, "ModIds.QUALITY_FOOD");
        expectEquals("sollimepie", ModIds.SOLLIMEPIE, "ModIds.SOLLIMEPIE");
        expectEquals("culturaldelights", ModIds.CULTURAL_DELIGHTS, "ModIds.CULTURAL_DELIGHTS");
        expectEquals("bakeries", ModIds.BAKERIES, "ModIds.BAKERIES");
        expectEquals("butchercraft", ModIds.BUTCHERCRAFT, "ModIds.BUTCHERCRAFT");
        expectEquals("collectorsreap", ModIds.COLLECTORS_REAP, "ModIds.COLLECTORS_REAP");
        expectEquals("create", ModIds.CREATE, "ModIds.CREATE");
        expectEquals("ali", ModIds.ALI, "ModIds.ALI");
        expectEquals("farmersrespite", ModIds.FARMERSRESPITE, "ModIds.FARMERSRESPITE");
        expectEquals("bettercombat", ModIds.BETTERCOMBAT, "ModIds.BETTERCOMBAT");
        expectEquals("alexsmobsup", ModIds.ALEXSMOBS, "ModIds.ALEXSMOBS");
        expectEquals("jei", ModIds.JEI, "ModIds.JEI");
        expectEquals("tetra", ModIds.TETRA, "ModIds.TETRA");

        String plugin = normalize(readSource(sources, MIXIN_SOURCE_ROOT + "/CDCMixinPlugin.java"));
        expectRule(plugin, "mynethersdelight.", "MY_NETHER_DELIGHT");
        expectRule(plugin, "trailandtalesdelight.", "TRAILANDTALES_DELIGHT");
        expectRule(plugin, "casualness_delight.", "CASUALNESS_DELIGHT");
        expectRule(plugin, "createbicbit.", "CREATE_BITTERBALLEN");
        expectRule(plugin, "butchercraft.", "BUTCHERCRAFT");
        expectRule(plugin, "culturaldelights.", "CULTURAL_DELIGHTS");
        expectRule(plugin, "collectorsreap.", "COLLECTORS_REAP");
        expectSingleRule(plugin, "sollimepie.", "SOLLIMEPIE");
        expectClassRule(plugin, "bakeries.DoughCraftingRecipeQualityMixin", "BAKERIES");
        check(!plugin.contains("create.DeployerMovementBehaviourMixin"),
                "CDCMixinPlugin must not keep a dedicated rule for the retired DeployerMovementBehaviourMixin");
        expectClassRule(plugin, "collectorsreap.FruitBushBlockMixin", null, "COLLECTORS_REAP",
                "existing collectorsreap crash guard must stay gated on collectorsreap only");
        expectClassRule(plugin, "collectorsreap.PortobelloColonyBlockMixin", null, "COLLECTORS_REAP",
                "PortobelloColonyBlockMixin must be gated on collectorsreap only");
        expectSingleRule(plugin, "combat.bettercombat.", "BETTERCOMBAT");
        expectSingleRule(plugin, "ali.", "ALI");
        expectSingleRule(plugin, "jei.", "JEI");
        expectClassRule(plugin, "farmersrespite.TeaBushBlockMixin", "YOUKAISHOMECOMING", "FARMERSRESPITE",
                "TeaBushBlockMixin must be gated on both farmersrespite and youkaishomecoming");
        expectClassRule(plugin, "create.AnimatedSpoutMixin", "JEI", "CREATE",
                "AnimatedSpoutMixin must be gated on create + jei");
        int animatedSpoutRule = plugin.indexOf("Rule.forClass(MIXIN_ROOT + \"create.AnimatedSpoutMixin\"");
        int createCustomRule = plugin.indexOf("Rule.custom(CREATE_PACKAGE");
        check(animatedSpoutRule >= 0 && createCustomRule >= 0 && animatedSpoutRule < createCustomRule,
                "AnimatedSpoutMixin rule must precede the generic create package rule");
        check(!plugin.contains("Rule.forPackage(MIXIN_ROOT + \"neapolitan.\""),
                "CDCMixinPlugin still contains the stale neapolitan package rule");
        check(!plugin.contains("solcarrot"),
                "CDCMixinPlugin must not reference the retired solcarrot package");
        check(!plugin.contains("Rule.forPackage(MIXIN_ROOT + \"solcarrot.\""),
                "CDCMixinPlugin should not gate the retired solcarrot mixin package");
        expectSingleRule(plugin, "ae2.", "AE2");
        check(!plugin.contains("CraftingTerm"),
                "CDCMixinPlugin must not add AE2 quality CraftingTerm mixin gating in Core");
    }

    private static void expectRule(String normalizedPlugin, String packagePrefix, String modConstant) {
        Pattern rule = Pattern.compile("Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\""
                + Pattern.quote(packagePrefix) + "\"\\s*,\\s*ModIds\\." + modConstant
                + "\\s*,\\s*ModIds\\.QUALITY_FOOD\\s*\\)");
        check(rule.matcher(normalizedPlugin).find(),
                "CDCMixinPlugin is missing gating rule for " + packagePrefix + " with " + modConstant
                        + " + QUALITY_FOOD");
    }

    private static void expectSingleRule(String normalizedPlugin, String packagePrefix, String modConstant) {
        Pattern rule = Pattern.compile("Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\""
                + Pattern.quote(packagePrefix) + "\"\\s*,\\s*ModIds\\." + modConstant + "\\s*\\)");
        check(rule.matcher(normalizedPlugin).find(),
                "CDCMixinPlugin is missing gating rule for " + packagePrefix + " with " + modConstant);
    }

    private static void expectClassRule(String normalizedPlugin, String className, String modConstant) {
        expectClassRule(normalizedPlugin, className, "QUALITY_FOOD", modConstant,
                "CDCMixinPlugin is missing gating rule for " + className);
    }

    private static void expectClassRule(String normalizedPlugin, String className, String extraModConstant,
                                        String modConstant, String message) {
        String extra = extraModConstant == null ? "" : "\\s*,\\s*ModIds\\." + extraModConstant;
        Pattern rule = Pattern.compile("Rule\\.forClass\\(\\s*MIXIN_ROOT\\s*\\+\\s*\""
                + Pattern.quote(className) + "\"\\s*,\\s*ModIds\\." + modConstant + extra + "\\s*\\)");
        check(rule.matcher(normalizedPlugin).find(), message);
    }

    private static void verifyMixinPluginDecisions() {
        String foodTracker = MIXIN_PACKAGE + "sollimepie.FoodTrackerMixin";
        expectGating(foodTracker, true, Set.of(ModIds.SOLLIMEPIE));
        expectGating(foodTracker, false, Set.of());
        expectGating(foodTracker, false, Set.of(ModIds.QUALITY_FOOD));

        String dough = MIXIN_PACKAGE + "bakeries.DoughCraftingRecipeQualityMixin";
        expectGating(dough, true, Set.of(ModIds.BAKERIES, ModIds.QUALITY_FOOD));
        expectGating(dough, false, Set.of(ModIds.BAKERIES));
        expectGating(dough, false, Set.of(ModIds.QUALITY_FOOD));
        String bakeriesEvents = MIXIN_PACKAGE + "bakeries.BakeriesEventsMixin";
        expectGating(bakeriesEvents, true, Set.of(ModIds.BAKERIES));
        expectGating(bakeriesEvents, false, Set.of(ModIds.QUALITY_FOOD));

        for (String butcherMixin : List.of("ButcherBlockBlockEntityQualityMixin", "MeatHookBlockEntityQualityMixin")) {
            String mixin = MIXIN_PACKAGE + "butchercraft." + butcherMixin;
            expectGating(mixin, true, Set.of(ModIds.BUTCHERCRAFT, ModIds.QUALITY_FOOD));
            expectGating(mixin, false, Set.of(ModIds.BUTCHERCRAFT));
            expectGating(mixin, false, Set.of(ModIds.QUALITY_FOOD));
        }

        for (String qualityMixin : List.of("FruitBushBlockQualityMixin", "TallBushCropBlockQualityMixin")) {
            String mixin = MIXIN_PACKAGE + "collectorsreap." + qualityMixin;
            expectGating(mixin, true, Set.of(ModIds.COLLECTORS_REAP, ModIds.QUALITY_FOOD));
            expectGating(mixin, false, Set.of(ModIds.COLLECTORS_REAP));
            expectGating(mixin, false, Set.of(ModIds.QUALITY_FOOD));
        }
        String portobello = MIXIN_PACKAGE + "collectorsreap.PortobelloColonyBlockMixin";
        expectGating(portobello, true, Set.of(ModIds.COLLECTORS_REAP));
        expectGating(portobello, false, Set.of(ModIds.QUALITY_FOOD));
        expectGating(portobello, true, Set.of(ModIds.COLLECTORS_REAP, ModIds.QUALITY_FOOD));
        String fruitBushGuard = MIXIN_PACKAGE + "collectorsreap.FruitBushBlockMixin";
        expectGating(fruitBushGuard, true, Set.of(ModIds.COLLECTORS_REAP));
        expectGating(fruitBushGuard, false, Set.of(ModIds.QUALITY_FOOD));

        String corn = MIXIN_PACKAGE + "culturaldelights.CornBlockQualityMixin";
        expectGating(corn, true, Set.of(ModIds.CULTURAL_DELIGHTS, ModIds.QUALITY_FOOD));
        expectGating(corn, false, Set.of(ModIds.CULTURAL_DELIGHTS));
        expectGating(corn, false, Set.of(ModIds.QUALITY_FOOD));

        String warpedToad = MIXIN_PACKAGE + "alexsmobs.WarpedToadPredationDamageMixin";
        expectGating(warpedToad, true, Set.of(ModIds.ALEXSMOBS));
        expectGating(warpedToad, false, Set.of());
        expectGating(warpedToad, false, Set.of(ModIds.CREATE));

        String betterCombat = MIXIN_PACKAGE + "combat.bettercombat.ServerConfigMixin";
        expectGating(betterCombat, true, Set.of(ModIds.BETTERCOMBAT));
        expectGating(betterCombat, false, Set.of());
        expectGating(betterCombat, false, Set.of(ModIds.CREATE));

        String animatedSpout = MIXIN_PACKAGE + "create.AnimatedSpoutMixin";
        expectGating(animatedSpout, true, Set.of(ModIds.CREATE, ModIds.JEI));
        expectGating(animatedSpout, false, Set.of(ModIds.CREATE));
        expectGating(animatedSpout, false, Set.of(ModIds.JEI));
        expectGating(animatedSpout, false, Set.of());

        String teaBush = MIXIN_PACKAGE + "farmersrespite.TeaBushBlockMixin";
        expectGating(teaBush, true, Set.of(ModIds.FARMERSRESPITE, ModIds.YOUKAISHOMECOMING));
        expectGating(teaBush, true, Set.of(ModIds.FARMERSRESPITE, ModIds.YOUKAISHOMECOMING, ModIds.QUALITY_FOOD));
        expectGating(teaBush, false, Set.of(ModIds.FARMERSRESPITE));
        expectGating(teaBush, false, Set.of(ModIds.YOUKAISHOMECOMING));
        expectGating(teaBush, false, Set.of());

        String holo = MIXIN_PACKAGE + "tetra.HoloItemsGuiPaginationMixin";
        expectGating(holo, true, Set.of(ModIds.TETRA));
        expectGating(holo, false, Set.of());
        expectGating(holo, false, Set.of(ModIds.CREATE));

        String ali = MIXIN_PACKAGE + "ali.AliGenericUtilsMixin";
        expectGating(ali, true, Set.of(ModIds.ALI));
        expectGating(ali, true, Set.of(ModIds.ALI, ModIds.JEI));
        expectGating(ali, false, Set.of());
        expectGating(ali, false, Set.of(ModIds.JEI));

        String anvil = MIXIN_PACKAGE + "jei.AnvilRecipeMixin";
        expectGating(anvil, true, Set.of(ModIds.JEI));
        expectGating(anvil, false, Set.of());
        expectGating(anvil, false, Set.of(ModIds.CREATE));
    }

    private static void expectGating(String mixinClassName, boolean expected, Set<String> loadedMods) {
        Predicate<String> modLoaded = loadedMods::contains;
        boolean actual = CDCMixinPlugin.shouldApplyMixin(mixinClassName, modLoaded);
        check(actual == expected,
                "CDCMixinPlugin gating for " + mixinClassName + " with mods " + loadedMods
                        + " expected " + expected + " but was " + actual);
    }

    private static void verifyPortedMixinSources(Path sources) throws IOException {
        String foodTracker = readSource(sources, MIXIN_SOURCE_ROOT + "/sollimepie/FoodTrackerMixin.java");
        check(foodTracker.contains("@Pseudo"), "FoodTrackerMixin must be @Pseudo");
        check(foodTracker.contains("com.jia.sollimepie.tracking.FoodTracker"),
                "FoodTrackerMixin must target the 1.21.1 sollimepie FoodTracker class");
        check(foodTracker.contains("updateFoodList(Lnet/minecraft/world/item/Item;"
                        + "Lnet/minecraft/world/entity/player/Player;)V"),
                "FoodTrackerMixin must target updateFoodList(Item, Player) with the verified 1.21.1 descriptor");
        check(foodTracker.contains("player.isDeadOrDying()") && foodTracker.contains("ci.cancel()"),
                "FoodTrackerMixin must cancel updateFoodList when the player is dead or dying");
        check(!foodTracker.contains("com.tarinoita"),
                "FoodTrackerMixin must not target the obsolete solapplepie package");

        String contraptionActor = readSource(sources,
                MIXIN_SOURCE_ROOT + "/create/ContraptionActorMixin.java");
        check(contraptionActor.contains("HarvesterMovementBehaviour")
                        && contraptionActor.contains("DeployerMovementBehaviour")
                        && contraptionActor.contains("@WrapOperation")
                        && contraptionActor.contains("finally"),
                "ContraptionActorMixin must remain the shared try/finally harvest context wrapper "
                        + "for HarvesterMovementBehaviour and DeployerMovementBehaviour");
        check(!Files.exists(sources.resolve(
                        MIXIN_SOURCE_ROOT + "/create/DeployerMovementBehaviourMixin.java")),
                "DeployerMovementBehaviourMixin must stay deleted; ContraptionActorMixin already covers it");

        String dough = readSource(sources, MIXIN_SOURCE_ROOT + "/bakeries/DoughCraftingRecipeQualityMixin.java");
        check(dough.contains("SingleRecipeInput") && dough.contains("HolderLookup$Provider"),
                "DoughCraftingRecipeQualityMixin must target the 1.21.1 SingleItemRecipe assemble overload");
        check(dough.contains("QFComponents.QUALITY_DATA_COMPONENT") && dough.contains("output.remove"),
                "DoughCraftingRecipeQualityMixin must strip template quality via QF data components");
        check(dough.contains("QualityUtils.getQuality") && dough.contains("QualityUtils.isValidQuality")
                        && dough.contains("QualityUtils.applyQuality"),
                "DoughCraftingRecipeQualityMixin must transfer input[0] quality with 1.21.1 QualityUtils");
        check(dough.contains("result.copy()"),
                "DoughCraftingRecipeQualityMixin must copy the template result before mutation");
        check(!dough.contains("CompoundTag") && !dough.contains("getTag()"),
                "DoughCraftingRecipeQualityMixin must not use legacy NBT tags");
        check(!dough.contains("de.cadentem.quality_food.core.Quality"),
                "DoughCraftingRecipeQualityMixin must import the 1.21.1 codecs Quality type");

        for (String name : List.of("ButcherBlockBlockEntityQualityMixin", "MeatHookBlockEntityQualityMixin")) {
            String butcher = readSource(sources, MIXIN_SOURCE_ROOT + "/butchercraft/" + name + ".java");
            check(butcher.contains("dropLoot"), name + " must target dropLoot");
            check(butcher.contains("ObjectArrayList;forEach(Ljava/util/function/Consumer;)V"),
                    name + " must redirect the verified ObjectArrayList.forEach loot drop call");
            check(butcher.contains("getInsertedItem"), name + " must read quality from the inserted item");
            check(butcher.contains("QualityUtils.applyQuality(stack, sources, null, level.registryAccess())"),
                    name + " must apply 1.21.1 QualityUtils quality with registry access");
            check(!butcher.contains("DropData.CURRENT"), name + " must not use legacy DropData.CURRENT");
        }

        String fruitBush = readSource(sources, MIXIN_SOURCE_ROOT
                + "/collectorsreap/FruitBushBlockQualityMixin.java");
        check(fruitBush.contains("@Pseudo") && fruitBush.contains(
                "net.brdle.collectorsreap.common.block.FruitBushBlock"),
                "FruitBushBlockQualityMixin must target the Collectors Reap FruitBushBlock safely");
        check(fruitBush.contains("method = \"useBush\"")
                        && fruitBush.contains("FruitBushBlock;\"")
                        && fruitBush.contains(
                        "dropFruit(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"),
                "FruitBushBlockQualityMixin must wrap the 1.21.1 useBush dropFruit call");
        check(fruitBush.contains("@WrapOperation") && fruitBush.contains("@Coerce")
                        && fruitBush.contains("@Local(argsOnly = true)")
                        && fruitBush.contains("try {") && fruitBush.contains("finally {")
                        && fruitBush.contains("DropData.pop(previous)"),
                "FruitBushBlockQualityMixin must wrap dropFruit with @WrapOperation and a try/finally DropData.pop");
        check(fruitBush.contains("DropData.push") && fruitBush.contains("DropData.create")
                        && fruitBush.contains("LevelData.get(level, lowerPos)")
                        && !fruitBush.contains("LevelData.get(level, lowerPos, true)"),
                "FruitBushBlockQualityMixin must read the still-present bush LevelData with "
                        + "the non-consuming 2-arg LevelData.get(level, lowerPos)");
        check(!fruitBush.contains("method = \"use\"") && !fruitBush.contains("capability.LevelData"),
                "FruitBushBlockQualityMixin must not target the removed use method or legacy LevelData");

        String portobello = readSource(sources, MIXIN_SOURCE_ROOT
                + "/collectorsreap/PortobelloColonyBlockMixin.java");
        check(portobello.contains("@Pseudo") && portobello.contains(
                "net.brdle.collectorsreap.common.block.PortobelloColonyBlock"),
                "PortobelloColonyBlockMixin must target the Collectors Reap PortobelloColonyBlock");
        check(portobello.contains("isValidBonemealTarget") && portobello.contains("isBonemealSuccess")
                        && portobello.contains("getAgeProperty") && portobello.contains("getMaxAge"),
                "PortobelloColonyBlockMixin must restore the bonemeal colony checks");
        check(!portobello.contains("boolean isClient"),
                "PortobelloColonyBlockMixin must use the 1.21.1 isValidBonemealTarget signature without isClient");

        String tallBush = readSource(sources, MIXIN_SOURCE_ROOT
                + "/collectorsreap/TallBushCropBlockQualityMixin.java");
        check(tallBush.contains("@Pseudo") && tallBush.contains(
                "net.brdle.collectorsreap.common.block.TallBushCropBlock"),
                "TallBushCropBlockQualityMixin must target the Collectors Reap TallBushCropBlock");
        check(tallBush.contains("method = \"grow\"") && tallBush.contains("DoublePlantBlock.HALF")
                        && tallBush.contains("LevelData.set(level, upperPos, LevelData.get(level, lowerPos))"),
                "TallBushCropBlockQualityMixin must sync upper-half LevelData on grow");
        check(tallBush.contains("net.brdle.collectorsreap.common.block.FruitBushBlock")
                        && !tallBush.contains("capability.LevelData"),
                "TallBushCropBlockQualityMixin must restrict syncing to FruitBushBlock subclasses");

        String corn = readSource(sources, MIXIN_SOURCE_ROOT + "/culturaldelights/CornBlockQualityMixin.java");
        check(corn.contains("@Pseudo") && corn.contains(
                "com.baisylia.culturaldelights.block.custom.CornBlock"),
                "CornBlockQualityMixin must target the Cultural Delights CornBlock");
        check(corn.contains("method = \"randomTick\"") && corn.contains("method = \"performBonemeal\""),
                "CornBlockQualityMixin must target the 1.21.1 randomTick and performBonemeal methods");
        check(corn.contains("BuiltInRegistries.BLOCK.getKey") && corn.contains("corn_upper")
                        && corn.contains("LevelData.set(level, upperPos, LevelData.get(level, lowerPos))"),
                "CornBlockQualityMixin must sync upper-corn quality using BuiltInRegistries and LevelData");
        check(!corn.contains("ForgeRegistries") && !corn.contains("method = \"tick("),
                "CornBlockQualityMixin must not use ForgeRegistries or the removed tick target");

        String warpedToad = readSource(sources, MIXIN_SOURCE_ROOT + "/alexsmobs/WarpedToadPredationDamageMixin.java");
        check(warpedToad.contains("@Pseudo") && warpedToad.contains(
                        "com.alexsmobsup.entity.EntityWarpedToad") && warpedToad.contains("remap = false"),
                "WarpedToadPredationDamageMixin must target the 1.21.1 alexsmobsup WarpedToad class");
        check(warpedToad.contains("@ModifyConstant") && warpedToad.contains("tick()V")
                        && warpedToad.contains("Float.MAX_VALUE") && warpedToad.contains("10_000.0F"),
                "WarpedToadPredationDamageMixin must replace Float.MAX_VALUE in tick() with a finite value");
        check(!warpedToad.contains("com.github.alexthe666"),
                "WarpedToadPredationDamageMixin must not target the obsolete Alex's Mobs package");

        String betterCombat = readSource(sources,
                MIXIN_SOURCE_ROOT + "/combat/bettercombat/ServerConfigMixin.java");
        check(betterCombat.contains("@Pseudo") && betterCombat.contains(
                        "net.bettercombat.config.ServerConfig"),
                "ServerConfigMixin must target the Better Combat ServerConfig safely");
        check(betterCombat.contains("@ModifyConstant") && betterCombat.contains("getUpswingMultiplier()F")
                        && betterCombat.contains("0.2F") && betterCombat.contains("0.0F"),
                "ServerConfigMixin must replace the 0.2 upswing minimum with 0.0");

        String animatedSpout = readSource(sources, MIXIN_SOURCE_ROOT + "/create/AnimatedSpoutMixin.java");
        check(animatedSpout.contains("com.simibubi.create.compat.jei.category.animations.AnimatedSpout"),
                "AnimatedSpoutMixin must target Create's 1.21.1 AnimatedSpout");
        check(animatedSpout.contains("net.neoforged.neoforge.fluids.FluidStack")
                        && !animatedSpout.contains("net.minecraftforge"),
                "AnimatedSpoutMixin must use the NeoForge FluidStack type");
        check(animatedSpout.contains("@Shadow") && animatedSpout.contains("fluids")
                        && animatedSpout.contains("fluids == null || fluids.isEmpty()")
                        && animatedSpout.contains("ci.cancel()"),
                "AnimatedSpoutMixin must cancel draw when the spout fluid list is null or empty");

        String teaBush = readSource(sources,
                MIXIN_SOURCE_ROOT + "/farmersrespite/TeaBushBlockMixin.java");
        check(teaBush.contains("@Pseudo") && teaBush.contains(
                        "com.farmersrespite.common.block.TeaBushBlock"),
                "TeaBushBlockMixin must target the 1.21.1 Farmer's Respite TeaBushBlock safely");
        check(teaBush.contains("@ModifyArg") && teaBush.contains("method = \"useItemOn\"")
                        && teaBush.contains("ItemStack;<init>(Lnet/minecraft/world/level/ItemLike;I)V")
                        && teaBush.contains("require = 6") && teaBush.contains("allow = 6")
                        && teaBush.contains("index = 0"),
                "TeaBushBlockMixin must wrap all six useItemOn ItemStack constructor sites");
        check(teaBush.contains("BuiltInRegistries.ITEM.getKey")
                        && teaBush.contains("BuiltInRegistries.ITEM.containsKey")
                        && teaBush.contains("BuiltInRegistries.ITEM.get(")
                        && teaBush.contains("youkaishomecoming") && teaBush.contains("tea_leaves")
                        && !teaBush.contains("ForgeRegistries")
                        && !teaBush.contains("umpaz.farmersrespite"),
                "TeaBushBlockMixin must map FR tea leaves with 1.21.1 BuiltInRegistries to Youkai raw tea");

        String holo = readSource(sources,
                MIXIN_SOURCE_ROOT + "/tetra/HoloItemsGuiPaginationMixin.java");
        check(holo.contains("@Pseudo") && holo.contains(
                        "se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemsGui"),
                "HoloItemsGuiPaginationMixin must target the 1.21.1 Tetra HoloItemsGui safely");
        check(holo.contains("loadEntries(Ljava/util/List;)V")
                        && holo.contains("changeItem(Ljava/lang/String;)V")
                        && holo.contains("createItem(Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/HolosphereEntryData;I)"
                        + "Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/item/HoloItemGui;")
                        && holo.contains("PAGE_SIZE = 7") && holo.contains("CONTROL_Y = 100"),
                "HoloItemsGuiPaginationMixin must use the verified Tetra 6.13.0 method descriptors");
        check(holo.contains("TetraHoloGuiBridge.setVisible") && holo.contains("TetraHoloGuiBridge.setOpacity")
                        && holo.contains("TetraHoloGuiBridge.getItemContainer")
                        && !holo.contains("import se.mickelus.mutil") && !holo.contains("extends GuiElement"),
                "HoloItemsGuiPaginationMixin must use the Mutil reflection bridge without Mutil compile types");
        check(holo.contains("if (!TetraHoloGuiBridge.isAvailable())"),
                "HoloItemsGuiPaginationMixin must gate pagination on bridge availability");
        check(holo.contains("TetraHoloGuiBridge.getItemContainer(this)")
                        && holo.contains("if (container == null)"),
                "HoloItemsGuiPaginationMixin must guard the reflected itemContainer reference");
        String holoBridge = readSource(sources,
                "io/github/jasonsimpart/compat/tetra/TetraHoloGuiBridge.java");
        check(holoBridge.contains("se.mickelus.mutil.gui.GuiElement")
                        && holoBridge.contains("se.mickelus.mutil.gui.GuiAttachment")
                        && holoBridge.contains("se.mickelus.mutil.gui.GuiButton")
                        && holoBridge.contains("se.mickelus.mutil.gui.GuiStringOutline"),
                "TetraHoloGuiBridge must reference the verified Mutil 1.21.1-6.3.1 GUI classes");
        check(holoBridge.contains("\"setVisible\"") && holoBridge.contains("\"setOpacity\"")
                        && holoBridge.contains("\"getChildren\"") && holoBridge.contains("\"addChild\"")
                        && holoBridge.contains("\"setAttachment\"") && holoBridge.contains("\"setEnabled\"")
                        && holoBridge.contains("\"setString\"") && holoBridge.contains("\"topCenter\"")
                        && holoBridge.contains("\"itemContainer\""),
                "TetraHoloGuiBridge must expose the verified Mutil/HoloItemsGui reflection members");
        check(holoBridge.contains("getDeclaredField(")
                        && holoBridge.contains("public static boolean isAvailable()")
                        && holoBridge.contains("catch (Throwable")
                        && holoBridge.contains("LOGGER.warn"),
                "TetraHoloGuiBridge must cache itemContainer and lazy-resolve reflection members "
                        + "with a single-warn no-op fallback");

        String ali = readSource(sources, MIXIN_SOURCE_ROOT + "/ali/AliGenericUtilsMixin.java");
        check(ali.contains("@Pseudo") && ali.contains(
                        "com.yanny.ali.compatibility.common.GenericUtils"),
                "AliGenericUtilsMixin must target Advanced Loot Info 2.2.0 GenericUtils safely");
        check(ali.contains("prepareTraderTitle(Lnet/minecraft/resources/ResourceLocation;I)Loshi/util/tuples/Triplet;")
                        && ali.contains("getTraderTranslationKey(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/String;")
                        && ali.contains("VillagerTradeTitle.resolve")
                        && ali.contains("Language.getInstance()::has"),
                "AliGenericUtilsMixin must redirect the verified 2.2.0 getTraderTranslationKey call");
        check(ali.contains("getJobSites(Lnet/minecraft/world/entity/npc/VillagerProfession;)Ljava/util/Set;")
                        && ali.contains("BuiltInRegistries.POINT_OF_INTEREST_TYPE.holders()")
                        && ali.contains("heldJobSite()") && ali.contains("acquirableJobSite()")
                        && ali.contains("Blocks.AIR") && ali.contains("CallbackInfoReturnable<Set<Block>>"),
                "AliGenericUtilsMixin must collect 1.21.1 held/acquirable job sites with per-holder isolation");
        check(!ali.contains("import com.yanny") && !ali.contains("import oshi"),
                "AliGenericUtilsMixin must compile without uncached ALI/ACI compileOnly dependencies");
        String villagerTitle = readSource(sources, "io/github/jasonsimpart/util/VillagerTradeTitle.java");
        check(villagerTitle.contains("entity.minecraft.villager.")
                        && villagerTitle.contains("hasTranslation") && villagerTitle.contains("resolve("),
                "VillagerTradeTitle must preserve the namespaced profession fallback logic");

        String anvil = readSource(sources, MIXIN_SOURCE_ROOT + "/jei/AnvilRecipeMixin.java");
        check(anvil.contains("@Pseudo") && anvil.contains(
                        "mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe"),
                "AnvilRecipeMixin must target the JEI AnvilRecipe record safely");
        check(anvil.contains("@Inject") && anvil.contains("method = \"hashCode\"")
                        && anvil.contains("IJeiAnvilRecipe")
                        && anvil.contains("Objects.hash(recipe.getUid(), recipe.getLeftInputs(), recipe.getRightInputs())"),
                "AnvilRecipeMixin must hash only the stable uid/input fields");
        check(!anvil.contains("AnvilLayouts") && !anvil.contains("GridPage") && !anvil.contains("ArcaneIndex"),
                "AnvilRecipeMixin must remain standalone and not depend on deferred anvil pagination");
    }

    private static void verifyMixinConfigParity(Path resources, Path sources) throws IOException {
        String configText = Files.readString(resources.resolve("createdelightcore.mixins.json"), StandardCharsets.UTF_8);
        var config = JsonParser.parseString(configText).getAsJsonObject();
        JsonArray mixins = config.getAsJsonArray("mixins");
        Set<String> configured = new HashSet<>();
        for (var element : mixins) {
            configured.add(element.getAsString());
        }
        JsonArray clientMixins = config.getAsJsonArray("client");
        Set<String> clientConfigured = new HashSet<>();
        for (var element : clientMixins) {
            clientConfigured.add(element.getAsString());
        }

        Path mixinRoot = sources.resolve(MIXIN_SOURCE_ROOT);
        check(!configured.contains("create.DeployerMovementBehaviourMixin"),
                "create.DeployerMovementBehaviourMixin must not be registered in common mixins; "
                        + "ContraptionActorMixin already wraps DeployerMovementBehaviour");
        check(!clientConfigured.contains("create.DeployerMovementBehaviourMixin"),
                "create.DeployerMovementBehaviourMixin must not be registered in client mixins");
        check(!Files.exists(mixinRoot.resolve("create/DeployerMovementBehaviourMixin.java")),
                "Retired create/DeployerMovementBehaviourMixin.java must not exist");
        for (String expected : EXPECTED_MIXINS) {
            check(configured.contains(expected), "createdelightcore.mixins.json is missing " + expected);
            check(!clientConfigured.contains(expected), "Mixin " + expected + " must stay in common mixins, not client");
            check(Files.isRegularFile(mixinRoot.resolve(expected.replace('.', '/') + ".java")),
                    "Missing mixin source file for " + expected);
        }
        for (String expected : EXPECTED_CLIENT_MIXINS) {
            check(clientConfigured.contains(expected), "createdelightcore.mixins.json client is missing " + expected);
            check(!configured.contains(expected), "Client mixin " + expected + " must not be in common mixins");
            check(Files.isRegularFile(mixinRoot.resolve(expected.replace('.', '/') + ".java")),
                    "Missing client mixin source file for " + expected);
        }

        for (String pkg : NEW_MIXIN_PACKAGES) {
            Path packageDir = mixinRoot.resolve(pkg.replace('.', '/'));
            check(Files.isDirectory(packageDir), "Missing new mixin package directory: " + pkg);
            List<String> classes;
            try (Stream<Path> entries = Files.list(packageDir)) {
                classes = entries.map(path -> path.getFileName().toString())
                        .filter(name -> name.endsWith(".java"))
                        .map(name -> name.substring(0, name.length() - ".java".length()))
                        .filter(name -> !name.equals("package-info"))
                        .sorted()
                        .toList();
            }
            check(!classes.isEmpty(), "New mixin package is empty: " + pkg);
            for (String name : classes) {
                String mixin = pkg + "." + name;
                if (CLIENT_ONLY_NEW_MIXIN_PACKAGES.contains(pkg)) {
                    check(clientConfigured.contains(mixin) && !configured.contains(mixin),
                            "Client mixin " + mixin + " must be registered only in createdelightcore.mixins.json client");
                } else {
                    check(configured.contains(mixin),
                            "Mixin " + mixin + " is not registered in createdelightcore.mixins.json");
                }
            }
        }

        for (String mixin : configured) {
            boolean inNewPackage = NEW_MIXIN_PACKAGES.stream().anyMatch(pkg -> mixin.startsWith(pkg + "."));
            if (inNewPackage) {
                check(Files.isRegularFile(mixinRoot.resolve(mixin.replace('.', '/') + ".java")),
                        "Registered mixin has no source file: " + mixin);
            }
            check(!mixin.startsWith("neapolitan."), "Stale neapolitan mixin is still registered: " + mixin);
            check(!mixin.startsWith("solcarrot."), "Retired solcarrot mixin is still registered: " + mixin);
            check(!mixin.startsWith("ae2.") || AE2_STABILITY_MIXINS.contains(mixin),
                    "AE2 quality mixins must stay in quality_food_j, not Core: " + mixin);
            for (String skipped : SKIPPED_ALI_MIXINS) {
                check(!mixin.equals(skipped), "Skipped ALI mixin is still registered in common mixins: " + skipped);
            }
        }
        for (String mixin : clientConfigured) {
            boolean inNewPackage = NEW_MIXIN_PACKAGES.stream().anyMatch(pkg -> mixin.startsWith(pkg + "."));
            if (inNewPackage) {
                check(Files.isRegularFile(mixinRoot.resolve(mixin.replace('.', '/') + ".java")),
                        "Registered client mixin has no source file: " + mixin);
            }
            check(!mixin.startsWith("neapolitan."), "Stale neapolitan client mixin is still registered: " + mixin);
            check(!mixin.startsWith("solcarrot."), "Retired solcarrot client mixin is still registered: " + mixin);
            check(!mixin.startsWith("ae2."), "AE2 quality client mixins must stay in quality_food_j: " + mixin);
            for (String skipped : SKIPPED_ALI_MIXINS) {
                check(!mixin.equals(skipped), "Skipped ALI mixin is still registered in client mixins: " + skipped);
            }
        }
        check(!Files.exists(mixinRoot.resolve("neapolitan")), "Stale neapolitan mixin package directory still exists");
        check(!Files.exists(mixinRoot.resolve("solcarrot")), "Retired solcarrot mixin package directory still exists");
        Path ae2Dir = mixinRoot.resolve("ae2");
        check(Files.isDirectory(ae2Dir), "AE2 stability mixin package directory must exist");
        try (Stream<Path> entries = Files.list(ae2Dir)) {
            for (Path entry : entries.toList()) {
                String fileName = entry.getFileName().toString();
                if (!fileName.endsWith(".java") || fileName.equals("package-info.java")) {
                    continue;
                }
                String mixin = "ae2." + fileName.substring(0, fileName.length() - ".java".length());
                check(AE2_STABILITY_MIXINS.contains(mixin),
                        "AE2 quality mixins must stay in quality_food_j, not Core: " + mixin);
            }
        }
        for (String mixin : AE2_STABILITY_MIXINS) {
            check(Files.isRegularFile(mixinRoot.resolve(mixin.replace('.', '/') + ".java")),
                    "Missing AE2 stability mixin source file for " + mixin);
        }
        for (String skipped : SKIPPED_ALI_MIXINS) {
            check(!Files.exists(mixinRoot.resolve(skipped.replace('.', '/') + ".java")),
                    "Skipped ALI mixin source must not be re-added: " + skipped);
        }
    }

    private static void verifyYoukaiCompat(Path sources) throws IOException {
        String events = normalize(readSource(sources, "io/github/jasonsimpart/ModCommonEvents.java"));
        Pattern gate = Pattern.compile(
                "if\\s*\\(\\s*OptionalMods\\.isLoaded\\(\\s*ModIds\\.YOUKAISHOMECOMING\\s*\\)\\s*\\)\\s*\\{\\s*"
                        + "OptionalMods\\.invoke\\(\\s*\"io\\.github\\.jasonsimpart\\.compat\\."
                        + "youkaishomecoming\\.YoukaiSushiCompat\"\\s*,\\s*\"register\"\\s*,\\s*"
                        + "new\\s+Class<\\?>\\[\\]\\{\\s*IEventBus\\.class\\s*\\}\\s*,\\s*modEventBus\\s*\\);\\s*\\}");
        check(gate.matcher(events).find(),
                "ModCommonEvents must guard YoukaiSushiCompat via OptionalMods.isLoaded + invoke(register, IEventBus)");

        String compat = readSource(sources, YOUKAI_COMPAT_CLASS + ".java");
        String normalized = normalize(compat);
        check(Pattern.compile("public static void register\\(\\s*IEventBus\\s+modEventBus\\s*\\)\\s*\\{")
                        .matcher(normalized).find(),
                "YoukaiSushiCompat.register must accept IEventBus modEventBus");
        check(normalized.contains("addListener(YoukaiSushiCompat::onLoadComplete)"),
                "YoukaiSushiCompat must register an onLoadComplete listener");
        check(Pattern.compile("onLoadComplete\\(\\s*FMLLoadCompleteEvent\\s+event\\s*\\)")
                .matcher(normalized).find(),
                "YoukaiSushiCompat listener must take FMLLoadCompleteEvent");
        check(normalized.contains("event.enqueueWork(YoukaiSushiCompat::registerMappings)"),
                "YoukaiSushiCompat must enqueue mapping work from FMLLoadCompleteEvent");
        check(compat.contains("BuiltInRegistries.ITEM.containsKey"),
                "YoukaiSushiCompat must guard item mappings with BuiltInRegistries.ITEM.containsKey");
        check(!Pattern.compile("\\.prepareData\\s*\\(").matcher(normalized).find(),
                "YoukaiSushiCompat must not call TableItemManager.prepareData() again");
        check(!compat.contains("oceanic_delight") && !compat.contains("cavedelight"),
                "YoukaiSushiCompat must skip the uninstalled oceanic_delight/cavedelight entries");
        check(!compat.contains("sea_pickle"),
                "YoukaiSushiCompat must also skip the uninstalled sea_pickle bulk entry");
        check(!compat.contains("ModLoadingContext"),
                "YoukaiSushiCompat must not use ModLoadingContext for the mod event bus");
        check(!compat.contains("FoodModelHelper.init"),
                "YoukaiSushiCompat must not call FoodModelHelper.init()");
        for (String literal : EXPECTED_YOUKAI_LITERALS) {
            check(compat.contains("\"" + literal + "\""),
                    "YoukaiSushiCompat is missing expected mapping literal: " + literal);
        }

        MethodCalls compatClass = readClass(YOUKAI_COMPAT_CLASS);
        expectCall(compatClass, "dev/xkmc/youkaishomecoming/content/pot/table/model/"
                + "VariantModelPart.addMapping(Ljava/lang/String;Lnet/minecraft/world/level/ItemLike;)"
                + "Ldev/xkmc/youkaishomecoming/content/pot/table/model/VariantModelPart$Entry;");
        expectCall(compatClass, "dev/xkmc/youkaishomecoming/content/pot/table/model/"
                + "VariantModelPart.addMapping(Ljava/lang/String;Lnet/minecraft/tags/TagKey;)"
                + "Ldev/xkmc/youkaishomecoming/content/pot/table/model/VariantModelPart$Entry;");
        expectCall(compatClass, "dev/xkmc/youkaishomecoming/content/pot/table/model/"
                + "VariantModelPart$Entry.tex(Lnet/minecraft/resources/ResourceLocation;)V");
        expectCall(compatClass, "dev/xkmc/youkaishomecoming/content/pot/table/food/FoodModelHelper.map("
                + "Lnet/minecraft/resources/ResourceLocation;"
                + "Ldev/xkmc/youkaishomecoming/content/pot/table/food/FoodTableItemHolder;)V");
        check(compatClass.calls().stream().noneMatch(call -> call.startsWith(
                        "dev/xkmc/youkaishomecoming/content/pot/table/food/FoodModelHelper.init(")),
                "YoukaiSushiCompat must not call FoodModelHelper.init()");
        expectCall(compatClass, "net/minecraft/core/DefaultedRegistry.containsKey(Lnet/minecraft/resources/ResourceLocation;)Z");
        expectCall(compatClass, "net/neoforged/fml/event/lifecycle/"
                + "FMLLoadCompleteEvent.enqueueWork(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;");
        check(compatClass.calls().stream().anyMatch(call -> call.startsWith("net/neoforged/bus/api/IEventBus.addListener(")),
                "YoukaiSushiCompat must add its load-complete listener to the mod event bus");
        check(compatClass.calls().stream().noneMatch(call -> call.startsWith(
                        "dev/xkmc/youkaishomecoming/content/pot/table/item/TableItemManager.prepareData(")),
                "YoukaiSushiCompat must not call TableItemManager.prepareData()");

        MethodCalls entry = readClass("dev/xkmc/youkaishomecoming/content/pot/table/model/VariantModelPart$Entry");
        check(entry.methods().contains("tex(Lnet/minecraft/resources/ResourceLocation;)V"),
                "Youkai 4.2.1 VariantModelPart$Entry.tex(ResourceLocation) must return void");
        MethodCalls foodModelHelper = readClass(
                "dev/xkmc/youkaishomecoming/content/pot/table/food/FoodModelHelper");
        check(foodModelHelper.methods().contains("map(Lnet/minecraft/resources/ResourceLocation;"
                        + "Ldev/xkmc/youkaishomecoming/content/pot/table/food/FoodTableItemHolder;)V"),
                "Youkai 4.2.1 FoodModelHelper.map(ResourceLocation, FoodTableItemHolder) signature changed");
        check(foodModelHelper.methods().contains("init()V"),
                "Youkai 4.2.1 FoodModelHelper.init() is missing");
    }

    private static void verifyLegacyStructureLootRetired(Path resources, Path sources) throws IOException {
        check(!Files.exists(sources.resolve("io/github/jasonsimpart/content/event/LegacyStructureLoot.java")),
                "LegacyStructureLoot.java must be deleted");
        check(!Files.exists(resources.resolve("data/createdelightcore/legacy_structure_loot.json")),
                "legacy_structure_loot.json must be deleted");

        String events = Files.readString(sources.resolve("io/github/jasonsimpart/ModCommonEvents.java"),
                StandardCharsets.UTF_8);
        check(!events.contains("LegacyStructureLoot"), "ModCommonEvents still references LegacyStructureLoot");
        check(!events.contains("legacy_structure_loot"), "ModCommonEvents still references legacy_structure_loot");

        Path basicInteractions = sources.resolve("io/github/jasonsimpart/compat/create/BasicInteractionsTests.java");
        String basicSource = Files.readString(basicInteractions, StandardCharsets.UTF_8);
        check(!basicSource.contains("LegacyStructureLoot"),
                "BasicInteractionsTests still references LegacyStructureLoot");
        check(!basicSource.contains("structureLootPreservesPools"),
                "BasicInteractionsTests still contains structureLootPreservesPools");

        try (Stream<Path> files = Files.walk(sources)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                if (!file.getFileName().toString().endsWith(".java")) {
                    continue;
                }
                String text = Files.readString(file, StandardCharsets.UTF_8);
                check(!text.contains("LegacyStructureLoot"),
                        "LegacyStructureLoot reference remains in " + sources.relativize(file));
                check(!text.contains("legacy_structure_loot"),
                        "legacy_structure_loot reference remains in " + sources.relativize(file));
            }
        }

        try (Stream<Path> files = Files.walk(resources)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                check(!file.getFileName().toString().contains("legacy_structure_loot"),
                        "Legacy structure loot resource remains: " + resources.relativize(file));
            }
        }
    }

    private static String normalize(String source) {
        return source.replaceAll("\\s+", " ");
    }

    private static String readSource(Path sources, String relativePath) throws IOException {
        Path file = sources.resolve(relativePath);
        check(Files.isRegularFile(file), "Missing source file: " + relativePath);
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static void expectEquals(String expected, String actual, String label) {
        if (!expected.equals(actual)) {
            throw new AssertionError(label + " expected '" + expected + "' but was '" + actual + "'");
        }
        checks++;
    }

    private static void expectCall(MethodCalls calls, String expected) {
        if (!calls.calls().contains(expected)) {
            throw new AssertionError("YoukaiSushiCompat is missing expected call " + expected);
        }
        checks++;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static MethodCalls readClass(String internalName) throws IOException {
        Set<String> methods = new HashSet<>();
        Set<String> calls = new HashSet<>();
        String resource = internalName + ".class";
        try (InputStream stream = Core20013ContractTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + internalName);
            }
            new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    methods.add(name + descriptor);
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName,
                                                    String methodDescriptor, boolean isInterface) {
                            calls.add(owner + "." + methodName + methodDescriptor);
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return new MethodCalls(methods, calls);
    }

    private record MethodCalls(Set<String> methods, Set<String> calls) {
    }
}
