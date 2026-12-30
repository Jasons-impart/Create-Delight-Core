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
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Offline-safe contract checks for Create-Delight-Core 2.0.0.13:
 * QF mixin gating/config parity, Youkai sushi compat wiring and LegacyStructureLoot retirement.
 * Does not start Minecraft.
 */
public final class Core20013ContractTest {
    private static final String MIXIN_SOURCE_ROOT = "io/github/jasonsimpart/mixin";
    private static final String YOUKAI_COMPAT_CLASS =
            "io/github/jasonsimpart/compat/youkaishomecoming/YoukaiSushiCompat";
    private static final List<String> EXPECTED_MIXINS = List.of(
            "mynethersdelight.PowderyCaneBlockMixin",
            "mynethersdelight.PowderyCannonBlockMixin",
            "trailandtalesdelight.BuddingLanternFruitBlockMixin",
            "casualness_delight.DeepFryingPanEntityMixin",
            "createbicbit.MechanicalFryerEntityMixin"
    );
    private static final List<String> NEW_MIXIN_PACKAGES = List.of(
            "mynethersdelight", "trailandtalesdelight", "casualness_delight", "createbicbit"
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
        verifyMixinConfigParity(resources, sources);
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

        String plugin = normalize(readSource(sources, MIXIN_SOURCE_ROOT + "/CDCMixinPlugin.java"));
        expectRule(plugin, "mynethersdelight.", "MY_NETHER_DELIGHT");
        expectRule(plugin, "trailandtalesdelight.", "TRAILANDTALES_DELIGHT");
        expectRule(plugin, "casualness_delight.", "CASUALNESS_DELIGHT");
        expectRule(plugin, "createbicbit.", "CREATE_BITTERBALLEN");
        check(!plugin.contains("Rule.forPackage(MIXIN_ROOT + \"neapolitan.\""),
                "CDCMixinPlugin still contains the stale neapolitan package rule");
        check(!plugin.contains("Rule.forPackage(MIXIN_ROOT + \"solcarrot.\""),
                "CDCMixinPlugin should not gate the retired solcarrot mixin package");
    }

    private static void expectRule(String normalizedPlugin, String packagePrefix, String modConstant) {
        Pattern rule = Pattern.compile("Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\""
                + Pattern.quote(packagePrefix) + "\"\\s*,\\s*ModIds\\." + modConstant
                + "\\s*,\\s*ModIds\\.QUALITY_FOOD\\s*\\)");
        check(rule.matcher(normalizedPlugin).find(),
                "CDCMixinPlugin is missing gating rule for " + packagePrefix + " with " + modConstant
                        + " + QUALITY_FOOD");
    }

    private static void verifyMixinConfigParity(Path resources, Path sources) throws IOException {
        String configText = Files.readString(resources.resolve("createdelightcore.mixins.json"), StandardCharsets.UTF_8);
        JsonArray mixins = JsonParser.parseString(configText).getAsJsonObject().getAsJsonArray("mixins");
        Set<String> configured = new HashSet<>();
        for (var element : mixins) {
            configured.add(element.getAsString());
        }

        Path mixinRoot = sources.resolve(MIXIN_SOURCE_ROOT);
        for (String expected : EXPECTED_MIXINS) {
            check(configured.contains(expected), "createdelightcore.mixins.json is missing " + expected);
            check(Files.isRegularFile(mixinRoot.resolve(expected.replace('.', '/') + ".java")),
                    "Missing mixin source file for " + expected);
        }

        for (String pkg : NEW_MIXIN_PACKAGES) {
            Path packageDir = mixinRoot.resolve(pkg);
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
                check(configured.contains(mixin), "Mixin " + mixin + " is not registered in createdelightcore.mixins.json");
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
        }
        check(!Files.exists(mixinRoot.resolve("neapolitan")), "Stale neapolitan mixin package directory still exists");
        check(!Files.exists(mixinRoot.resolve("solcarrot")), "Retired solcarrot mixin package directory still exists");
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
