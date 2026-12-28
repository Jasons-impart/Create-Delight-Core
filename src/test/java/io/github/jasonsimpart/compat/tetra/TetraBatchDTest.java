package io.github.jasonsimpart.compat.tetra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import se.mickelus.tetra.craftingeffect.StackMode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offline-safe Batch D (D1 + D2) contract and formula checks.
 * Does not start Minecraft or load Tetra classes.
 */
public final class TetraBatchDTest {
    private static final List<String> ITEMS = List.of("mine_ingot", "refine_ia", "refine_ib", "refine_iia", "refine_iib");
    private static final List<String> TRAITS = List.of(
            "nightvisioneffect", "hasteeffect", "speedeffect", "strengtheffect", "homology",
            "bloodlow", "bloodfull", "certus_charge", "height", "sniper", "combo",
            "honor", "evil", "hitaway", "exp_i", "exp_ii", "exp_iii", "rush",
            "phantom_rain", "phantom_persuit");
    private static final List<String> IMPROVEMENT_FILES = List.of(
            "bloodfull", "bloodlow", "charge", "combo", "evil", "exp_i", "exp_ii", "exp_iii",
            "hasteeffect", "height", "hitaway", "homology", "honor", "nightvisioneffect",
            "phantom_persuit", "phantom_rain", "rush", "sniper", "speedeffect", "strengtheffect");
    private static final List<String> MODULE_FILES = List.of(
            "bow/straight_stave.json",
            "double/adze.json", "double/basic_axe.json", "double/basic_pickaxe.json",
            "double/claw.json", "double/hoe.json", "double/sickle.json",
            "single/basic_shovel.json", "single/spearhead.json", "single/trident.json",
            "sword/basic_blade.json", "sword/heavy_blade.json", "sword/machete.json",
            "sword/short_blade.json", "sword/throwing_knife.json");
    private static final Map<String, String> CORE_EFFECTS = new LinkedHashMap<>();
    private static final Map<String, Integer> STAT_BAR_MAX = new LinkedHashMap<>();

    static {
        CORE_EFFECTS.put("charge", "charge");
        CORE_EFFECTS.put("forstall", "forstall");
        CORE_EFFECTS.put("life_drain", "life_drain");
        CORE_EFFECTS.put("fiber_proliferation", "fiber_proliferation");
        STAT_BAR_MAX.put("charge", 20);
        STAT_BAR_MAX.put("forstall", 5);
        STAT_BAR_MAX.put("life_drain", 100);
        STAT_BAR_MAX.put("fiber_proliferation", 100);
    }

    private static Path resourcesDir;
    private static Path sourceDir;
    private static int checks;

    private TetraBatchDTest() {
    }

    public static void main(String[] args) throws Exception {
        run(System.getProperty("tetraBatchD.resourcesDir", "src/main/resources"),
                System.getProperty("tetraBatchD.sourceDir", "src/main/java"));
    }

    public static void run(String resources, String sources) throws Exception {
        resourcesDir = Path.of(resources);
        sourceDir = Path.of(sources);
        checks = 0;
        itemsAssetsAndLang();
        statBars();
        improvementsAndModules();
        abstractArrowAccessorContract();
        phantomArrowRendererDistIsolation();
        chargeCapabilityMath();
        coreEffectFormulas();
        traitFormulas();
        legacyTraitAndCoreContracts();
        deferredApplyEnchantmentsContract();
        System.out.println("Tetra Batch D: 10 scenarios, " + checks + " checks passed");
    }

    private static void itemsAssetsAndLang() throws IOException {
        String modItems = source("io/github/jasonsimpart/registry/ModItems.java");
        String creativeTabs = source("io/github/jasonsimpart/registry/ModCreativeTabs.java");
        String[] constants = {"MINE_INGOT", "REFINE_IA", "REFINE_IB", "REFINE_IIA", "REFINE_IIB"};
        JsonObject enUs = parseObject(resource("assets/createdelightcore/lang/en_us.json"));
        JsonObject zhCn = parseObject(resource("assets/createdelightcore/lang/zh_cn.json"));
        String[] expectedEn = {"Superconducting Metal", "Type I Refined Ingot", "Type I Composite Refined Ingot", "Type II Refined Ingot", "Type II Composite Refined Ingot"};
        String[] expectedZh = {"超导金属", "I型精炼锭", "I型复合精炼锭", "II型精炼锭", "II型复合精炼锭"};
        for (int i = 0; i < ITEMS.size(); i++) {
            String name = ITEMS.get(i);
            check(modItems.contains("simpleItem(\"" + name + "\")"), "ModItems registers " + name);
            check(creativeTabs.contains("ModItems." + constants[i]), "creative tab includes " + constants[i]);
            JsonObject model = parseObject(resource("assets/createdelightcore/models/item/" + name + ".json"));
            eq("minecraft:item/generated", model.get("parent").getAsString(), name + " model parent");
            eq("createdelightcore:item/" + name, model.getAsJsonObject("textures").get("layer0").getAsString(), name + " model layer0");
            byte[] texture = Files.readAllBytes(resolveResource("assets/createdelightcore/textures/item/" + name + ".png"));
            check(isPng(texture), name + " texture is a PNG");
            eq(expectedEn[i], enUs.get("item.createdelightcore." + name).getAsString(), name + " en_us name");
            eq(expectedZh[i], zhCn.get("item.createdelightcore." + name).getAsString(), name + " zh_cn name");
        }
        eq("Phantom Arrow", enUs.get("entity.createdelightcore.phantom_arrow").getAsString(), "en_us phantom arrow entity");
        eq("幻影箭", zhCn.get("entity.createdelightcore.phantom_arrow").getAsString(), "zh_cn phantom arrow entity");
        eq("Iai Rush", enUs.get("sounds.createdelightcore.katana_rush").getAsString(), "en_us katana_rush sound");
        eq("居合连斩", zhCn.get("sounds.createdelightcore.katana_rush").getAsString(), "zh_cn katana_rush sound");

        for (String effect : CORE_EFFECTS.keySet()) {
            check(enUs.has("createdelightcore.effect." + effect + ".name"), "en_us effect name " + effect);
            check(enUs.has("createdelightcore.effect." + effect + ".tooltip"), "en_us effect tooltip " + effect);
            check(enUs.has("tetra.stats.createdelightcore:" + effect), "en_us stat name " + effect);
            check(enUs.has("tetra.stats.createdelightcore:" + effect + ".tooltip_short"), "en_us stat tooltip " + effect);
        }
        for (String trait : TRAITS) {
            String improvementKey = trait.equals("certus_charge") ? "charge" : trait;
            check(enUs.has("tetra.improvement.createdelightcore/" + improvementKey + ".name"), "en_us trait name " + improvementKey);
            check(enUs.has("tetra.improvement.createdelightcore/" + improvementKey + ".description"), "en_us trait description " + improvementKey);
        }
        eq("生命增殖", zhCn.get("tetra.stats.createdelightcore:fiber_proliferation").getAsString(), "zh_cn fiber stat name");
        eq("生命增殖", zhCn.get("createdelightcore.effect.fiber_proliferation.name").getAsString(), "zh_cn fiber effect name");

        JsonObject sounds = parseObject(resource("assets/createdelightcore/sounds.json"));
        JsonObject katana = sounds.getAsJsonObject("katana_rush");
        check(katana != null, "sounds.json has katana_rush");
        check(katana.getAsJsonArray("sounds").toString().contains("createdelightcore:katana_rush"), "katana_rush sound entry");
        eq("sounds.createdelightcore.katana_rush", katana.get("subtitle").getAsString(), "katana_rush subtitle");
        check(Files.size(resolveResource("assets/createdelightcore/sounds/katana_rush.ogg")) > 4, "katana_rush.ogg exists");
        check(isOgg(Files.readAllBytes(resolveResource("assets/createdelightcore/sounds/katana_rush.ogg"))), "katana_rush.ogg magic");
        check(isPng(Files.readAllBytes(resolveResource("assets/createdelightcore/textures/entity/phantom_arrow.png"))), "phantom_arrow.png magic");
        String modSound = source("io/github/jasonsimpart/registry/ModSoundEvents.java");
        check(modSound.contains("registerVariableRange(\"katana_rush\")"), "ModSoundEvents registers katana_rush");
        String modEntities = source("io/github/jasonsimpart/registry/ModEntities.java");
        check(modEntities.contains("\"phantom_arrow\""), "ModEntities registers phantom_arrow");
        check(modEntities.contains("MobCategory.MISC"), "ModEntities uses MobCategory.MISC");
        check(modEntities.contains(".sized(0.5F, 0.5F)"), "ModEntities uses 0.5x0.5 size");
        String main = source("io/github/jasonsimpart/CreateDelightCore.java");
        check(main.contains("ModEntities.register(modEventBus)"), "CreateDelightCore registers ModEntities");
        String entitySource = source("io/github/jasonsimpart/content/entity/PhantomArrowEntity.java");
        check(entitySource.contains("extends AbstractArrow"), "PhantomArrowEntity extends AbstractArrow");
        check(entitySource.contains("setNoGravity(true)"), "PhantomArrowEntity sets no gravity");
        check(entitySource.contains("createdelightcore$setPierceLevel(PIERCE_LEVEL)"), "PhantomArrowEntity applies pierce invoker");
        check(entitySource.contains("PHANTOM_ARROW_IMMU, false"), "PhantomArrowEntity default immu=false");
        check(entitySource.contains("PHANTOM_ARROW_TICK, 10"), "PhantomArrowEntity default tick=10");
        check(entitySource.contains("PHANTOM_ARROW_DAMAGE, 2.0F"), "PhantomArrowEntity default damage=2.0f");
        check(entitySource.contains("PHANTOM_ARROW_TRIGGER, true"), "PhantomArrowEntity default trigger=true");
        check(entitySource.contains("scale(200.0D)"), "PhantomArrowEntity scales motion by 200");
        check(entitySource.contains("getPhantomArrowTick() + 100"), "PhantomArrowEntity discard timeout");
        check(entitySource.contains("return ItemStack.EMPTY"), "PhantomArrowEntity uses empty pickup item");
    }

    private static void statBars() throws IOException {
        Path dir = resolveResource("assets/tetra/stat_bars/createdelightcore");
        check(Files.isDirectory(dir), "stat bar directory exists");
        long count;
        try (var stream = Files.list(dir)) {
            count = stream.filter(path -> path.toString().endsWith(".json")).count();
        }
        eq((long) STAT_BAR_MAX.size(), count, "stat bar file count");
        for (Map.Entry<String, Integer> entry : STAT_BAR_MAX.entrySet()) {
            String effect = entry.getKey();
            JsonObject bar = parseObject(resource("assets/tetra/stat_bars/createdelightcore/" + effect + ".json"));
            eq("tetra:default", bar.get("type").getAsString(), effect + " stat type");
            eq("createdelightcore.effect." + effect + ".name", bar.get("key").getAsString(), effect + " stat key");
            eq(0, bar.get("min").getAsInt(), effect + " stat min");
            eq(entry.getValue().intValue(), bar.get("max").getAsInt(), effect + " stat max");
            check(bar.getAsJsonArray("contexts").toString().contains("tetra:workbench"), effect + " stat contexts");
            JsonObject stat = bar.getAsJsonObject("stat");
            eq("tetra:effect_level", stat.get("type").getAsString(), effect + " stat effect level type");
            eq("createdelightcore:" + effect, stat.get("effect").getAsString(), effect + " stat effect id");
            eq("integer", bar.getAsJsonObject("label").get("format").getAsString(), effect + " stat label format");
            JsonObject tooltip = bar.getAsJsonObject("tooltip");
            eq("createdelightcore.effect." + effect + ".tooltip", tooltip.get("key").getAsString(), effect + " tooltip key");
            JsonArray stats = tooltip.getAsJsonArray("stats");
            eq(2, stats.size(), effect + " tooltip stats count");
            eq("tetra:effect_level", stats.get(0).getAsJsonObject().get("type").getAsString(), effect + " tooltip first stat type");
            eq("createdelightcore:" + effect, stats.get(0).getAsJsonObject().get("effect").getAsString(), effect + " tooltip first stat effect");
            eq("tetra:effect_efficiency", stats.get(1).getAsJsonObject().get("type").getAsString(), effect + " tooltip second stat type");
            eq("createdelightcore:" + effect, stats.get(1).getAsJsonObject().get("effect").getAsString(), effect + " tooltip second stat effect");
            eq(2, tooltip.getAsJsonArray("formatters").size(), effect + " tooltip formatters count");
        }
    }

    private static void improvementsAndModules() throws IOException {
        Path improvementDir = resolveResource("data/tetra/improvements/createdelightcore");
        check(Files.isDirectory(improvementDir), "improvement directory exists");
        long improvementCount;
        try (var stream = Files.list(improvementDir)) {
            improvementCount = stream.filter(path -> path.toString().endsWith(".json")).count();
        }
        eq((long) IMPROVEMENT_FILES.size(), improvementCount, "improvement file count");
        for (String name : IMPROVEMENT_FILES) {
            JsonArray array = JsonParser.parseString(resource("data/tetra/improvements/createdelightcore/" + name + ".json")).getAsJsonArray();
            check(array.size() == 1, name + " improvement has one entry");
            JsonObject entry = array.get(0).getAsJsonObject();
            eq("createdelightcore/" + name, entry.get("key").getAsString(), name + " improvement key");
            JsonObject effects = entry.getAsJsonObject("effects");
            String expectedEffect = switch (name) {
                case "charge" -> "createdelightcore:certus_charge";
                case "bloodlow" -> "createdelightcore:bloodlow";
                default -> "createdelightcore:" + name;
            };
            eq(1, effects.size(), name + " improvement effect count");
            eq(1, effects.get(expectedEffect).getAsInt(), name + " improvement effect value");
        }

        for (String module : MODULE_FILES) {
            String raw = resource("data/tetra/modules/" + module);
            check(!raw.contains("vvaddon"), module + " has no vvaddon references");
            JsonObject object = parseObject(raw);
            check(!object.has("replace") || !object.get("replace").getAsBoolean(), module + " does not replace base module");
            JsonArray improvements = object.getAsJsonArray("improvements");
            check(improvements != null && improvements.size() > 0, module + " has improvements");
            for (JsonElement element : improvements) {
                String ref = element.getAsString();
                check(ref.startsWith("tetra:createdelightcore/"), module + " improvement namespace " + ref);
                String name = ref.substring("tetra:createdelightcore/".length());
                check(Files.exists(resolveResource("data/tetra/improvements/createdelightcore/" + name + ".json")), module + " improvement resolves " + name);
            }
        }
        check(!Files.exists(resolveResource("data/tetra/materials")), "Core does not duplicate Pack D3 materials");
        check(!Files.exists(resolveResource("data/tetra/modules/sword/cataclysm_blade.json")), "Core does not duplicate Pack D3 cataclysm_blade");
        check(!Files.exists(resolveResource("data/tetra/modules/sword/knife.json")), "Core does not duplicate Pack D3 knife");

        String traitsSource = source("io/github/jasonsimpart/compat/tetra/TetraLegacyTraits.java");
        for (String trait : TRAITS) {
            check(traitsSource.contains("effect(\"" + trait + "\")"), "legacy trait effect " + trait);
        }
        check(!traitsSource.contains("\"vvaddon:"), "legacy traits use createdelightcore namespace");
        check(traitsSource.contains("PlayerLoggedOutEvent"), "legacy traits cleanup on logout");
        check(traitsSource.contains("ServerStoppedEvent"), "legacy traits cleanup on server stop");
        check(traitsSource.contains("COMBO_COUNTS") && traitsSource.contains("PURSUITS"), "legacy traits UUID maps");
        String coreSource = source("io/github/jasonsimpart/compat/tetra/TetraCoreEffects.java");
        check(coreSource.contains("tetra_effect_forstall_countdown"), "forstall persistent key");
        check(coreSource.contains("SoundEvents.CHAIN_PLACE"), "forstall sound");
        check(coreSource.contains("Villager"), "fiber_proliferation villager target");
        check(coreSource.contains("ResourceLocation.fromNamespaceAndPath(\"art_of_forging\", \"life_fiber\")"), "fiber_proliferation drop item art_of_forging:life_fiber");
        String coreClassText = new String(readClassBytes("io/github/jasonsimpart/compat/tetra/TetraCoreEffects"), StandardCharsets.ISO_8859_1);
        check(coreClassText.contains("art_of_forging") && coreClassText.contains("life_fiber"), "fiber_proliferation compiled drop id");
        check(!coreClassText.contains("dragon_sinew"), "fiber_proliferation no longer uses tetra:dragon_sinew");
        check(coreSource.contains("effect(\"forstall\")") && coreSource.contains("effect(\"life_drain\")") && coreSource.contains("effect(\"fiber_proliferation\")"), "core effects registered");
        check(coreSource.contains("TetraChargeCapability.CHARGE"), "charge effect shared with capability");
        String capabilitySource = source("io/github/jasonsimpart/compat/tetra/TetraChargeCapability.java");
        for (String path : List.of("modular_sword", "modular_double", "modular_bow", "modular_shield", "modular_crossbow", "modular_single")) {
            check(capabilitySource.contains("\"" + path + "\""), "capability item " + path);
        }
        check(capabilitySource.contains("Capabilities.EnergyStorage.ITEM"), "capability uses item energy storage");
        check(capabilitySource.contains("getEffectLevel(stack, CHARGE) <= 0"), "capability gated on charge effect");
        check(capabilitySource.contains("return false;"), "capability cannot extract");
        check(capabilitySource.contains("extractEnergy"), "capability overrides extractEnergy");
        String commonEvents = source("io/github/jasonsimpart/ModCommonEvents.java");
        check(commonEvents.contains("TetraChargeCapability.register(event)"), "ModCommonEvents registers charge capability");
        check(commonEvents.contains("TetraCoreEffects.register()") && commonEvents.contains("TetraLegacyTraits.register()"), "ModCommonEvents registers Tetra compat");
    }

    private static void abstractArrowAccessorContract() throws IOException {
        String internalName = "io/github/jasonsimpart/mixin/minecraft/AbstractArrowAccessor";
        Set<String> mixinTargets = new LinkedHashSet<>();
        boolean[] invokerSignature = {false};
        boolean[] invokerAnnotation = {false};
        String[] invokerValue = {null};
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if ("Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) {
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String name, Object value) {
                                    if (value instanceof org.objectweb.asm.Type type) {
                                        mixinTargets.add(type.getInternalName());
                                    }
                                }
                            };
                        }
                    };
                }
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if ("createdelightcore$setPierceLevel".equals(name) && "(B)V".equals(descriptor)) {
                    invokerSignature[0] = true;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                            if ("Lorg/spongepowered/asm/mixin/gen/Invoker;".equals(annotationDescriptor)) {
                                invokerAnnotation[0] = true;
                                return new AnnotationVisitor(Opcodes.ASM9) {
                                    @Override
                                    public void visit(String annotationName, Object value) {
                                        if ("value".equals(annotationName)) {
                                            invokerValue[0] = String.valueOf(value);
                                        }
                                    }
                                };
                            }
                            return null;
                        }
                    };
                }
                return null;
            }
        });
        check(mixinTargets.contains("net/minecraft/world/entity/projectile/AbstractArrow"), "@Mixin targets AbstractArrow");
        check(invokerSignature[0], "AbstractArrowAccessor invoker signature (B)V");
        check(invokerAnnotation[0], "AbstractArrowAccessor has @Invoker");
        eq("setPierceLevel", invokerValue[0], "@Invoker value");

        Set<String> targetMethods = new LinkedHashSet<>();
        Set<String> privateMethods = new LinkedHashSet<>();
        readClass("net/minecraft/world/entity/projectile/AbstractArrow", new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                String member = name + descriptor;
                targetMethods.add(member);
                if ((access & Opcodes.ACC_PRIVATE) != 0) {
                    privateMethods.add(member);
                }
                return null;
            }
        });
        check(targetMethods.contains("setPierceLevel(B)V"), "AbstractArrow has setPierceLevel(byte)");
        check(privateMethods.contains("setPierceLevel(B)V"), "AbstractArrow setPierceLevel(byte) is private");

        JsonObject mixins = parseObject(resource("createdelightcore.mixins.json"));
        JsonArray commonMixins = mixins.getAsJsonArray("mixins");
        JsonArray clientMixins = mixins.getAsJsonArray("client");
        boolean inCommon = false;
        for (JsonElement element : commonMixins) {
            if ("minecraft.AbstractArrowAccessor".equals(element.getAsString())) {
                inCommon = true;
            }
        }
        boolean inClient = false;
        for (JsonElement element : clientMixins) {
            if ("minecraft.AbstractArrowAccessor".equals(element.getAsString())) {
                inClient = true;
            }
        }
        check(inCommon, "AbstractArrowAccessor registered in common mixins");
        check(!inClient, "AbstractArrowAccessor is not in client mixins");
    }

    private static void phantomArrowRendererDistIsolation() throws IOException {
        String renderer = "io/github/jasonsimpart/client/entity/PhantomArrowRenderer";
        String[] superName = {null};
        boolean[] onlyIn = {false};
        String[] onlyInDist = {null};
        Set<String> methods = new LinkedHashSet<>();
        readClass(renderer, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature, String superNameValue, String[] interfaces) {
                superName[0] = superNameValue;
                check(name.startsWith("io/github/jasonsimpart/client/"), "renderer lives in client package");
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if ("Lnet/neoforged/api/distmarker/OnlyIn;".equals(descriptor)) {
                    onlyIn[0] = true;
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitEnum(String name, String descriptorValue, String value) {
                            if ("value".equals(name)) {
                                onlyInDist[0] = value;
                            }
                        }
                    };
                }
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                methods.add(name + descriptor);
                return null;
            }
        });
        eq("net/minecraft/client/renderer/entity/ArrowRenderer", superName[0], "renderer extends ArrowRenderer");
        check(onlyIn[0], "renderer has @OnlyIn");
        eq("CLIENT", onlyInDist[0], "renderer @OnlyIn Dist.CLIENT");
        check(methods.contains("getTextureLocation(Lio/github/jasonsimpart/content/entity/PhantomArrowEntity;)Lnet/minecraft/resources/ResourceLocation;"), "renderer texture location method");
        String rendererText = new String(readClassBytes(renderer), StandardCharsets.ISO_8859_1);
        check(rendererText.contains("textures/entity/phantom_arrow.png"), "renderer texture path");
        check(rendererText.contains("createdelightcore"), "renderer uses createdelightcore namespace");

        for (String commonClass : List.of(
                "io/github/jasonsimpart/content/entity/PhantomArrowEntity",
                "io/github/jasonsimpart/registry/ModEntities",
                "io/github/jasonsimpart/registry/ModItems",
                "io/github/jasonsimpart/ModCommonEvents",
                "io/github/jasonsimpart/CreateDelightCore",
                "io/github/jasonsimpart/compat/tetra/TetraLegacyTraits")) {
            String text = new String(readClassBytes(commonClass), StandardCharsets.ISO_8859_1);
            check(!text.contains(renderer), commonClass + " does not reference PhantomArrowRenderer");
        }
        String entityText = new String(readClassBytes("io/github/jasonsimpart/content/entity/PhantomArrowEntity"), StandardCharsets.ISO_8859_1);
        check(!entityText.contains("net/minecraft/client/"), "PhantomArrowEntity has no client references");
        String clientEvents = "io/github/jasonsimpart/client/ClientModEvents";
        String clientEventsText = new String(readClassBytes(clientEvents), StandardCharsets.ISO_8859_1);
        check(clientEventsText.contains(renderer), "ClientModEvents references renderer");
        check(clientEventsText.contains("EntityRenderersEvent$RegisterRenderers"), "ClientModEvents listens to RegisterRenderers");
        String mainSource = source("io/github/jasonsimpart/CreateDelightCore.java");
        check(mainSource.contains("FMLEnvironment.dist == Dist.CLIENT"), "client events gated by Dist.CLIENT");
        check(mainSource.contains("io.github.jasonsimpart.client.ClientModEvents"), "client events invoked reflectively only");
    }

    private static void chargeCapabilityMath() {
        eq(1_000_000, TetraChargeMath.CAPACITY, "charge capacity");
        eq("energy", TetraChargeMath.ENERGY_KEY, "charge energy key");
        eq("maxEnergy", TetraChargeMath.MAX_ENERGY_KEY, "charge maxEnergy key");
        CompoundTag tag = new CompoundTag();
        eq(0, TetraChargeMath.getEnergy(tag), "empty tag energy");
        eq(100, TetraChargeMath.receive(tag, 100, true), "simulate receive 100");
        check(!tag.contains("energy") && !tag.contains("maxEnergy"), "simulate receive leaves tag unchanged");
        check(TetraChargeMath.canReceive(), "capability canReceive");
        check(!TetraChargeMath.canExtract(), "capability cannot extract");
        eq(0, TetraChargeMath.extract(tag, 100, false), "extract energy returns 0");
        eq(100, TetraChargeMath.receive(tag, 100, false), "real receive 100");
        eq(100, tag.getInt("energy"), "stored energy after receive 100");
        eq(1_000_000, tag.getInt("maxEnergy"), "lazy maxEnergy initialised");
        eq(999_900, TetraChargeMath.receive(tag, 1_000_000, false), "receive clamps to remaining capacity");
        eq(1_000_000, tag.getInt("energy"), "stored energy at capacity");
        eq(0, TetraChargeMath.receive(tag, 50, false), "receive at full returns 0");
        eq(0, TetraChargeMath.receive(tag, 0, false), "receive 0 returns 0");
        eq(0, TetraChargeMath.receive(tag, -5, false), "negative receive returns 0");
        eq(1_000_000, TetraChargeMath.getMaxEnergy(tag), "getMaxEnergy");
        eq(0, TetraChargeMath.extract(tag, 500, false), "extract after charge returns 0");
        eq(1_000_000, tag.getInt("energy"), "extract does not change stored energy");
        CompoundTag overfull = new CompoundTag();
        overfull.putInt("energy", 2_000_000);
        overfull.putInt("maxEnergy", 1_000_000);
        eq(1_000_000, TetraChargeMath.getEnergy(overfull), "overfull energy clamped");
        eq(0, TetraChargeMath.receive(overfull, 100, false), "overfull receives nothing");
        CompoundTag nullSafe = null;
        eq(0, TetraChargeMath.receive(nullSafe, 100, false), "null tag receive safe");
        eq(0, TetraChargeMath.getEnergy(nullSafe), "null tag energy safe");
    }

    private static void coreEffectFormulas() {
        check(TetraCoreEffectMath.hasChargeEnergy(10_000, 10_000.0F), "charge energy boundary is inclusive");
        eq(4, TetraCoreEffectMath.chargeFlatDamage(15_000, 10_000.0F, 4), "charge flat damage");
        eq(5_000, TetraCoreEffectMath.chargeEnergyAfter(15_000, 10_000.0F), "charge energy deduction");
        eq(0, TetraCoreEffectMath.chargeFlatDamage(9_999, 10_000.0F, 4), "insufficient energy grants no damage");
        eq(9_999, TetraCoreEffectMath.chargeEnergyAfter(9_999, 10_000.0F), "insufficient energy is not deducted");
        eq(0, TetraCoreEffectMath.chargeEnergyAfter(10_000, 10_000.0F), "charge energy reaches zero");

        eq(3.0F, TetraCoreEffectMath.forstallMultiplier(3, 0), "forstall ready multiplier");
        eq(3.0F, TetraCoreEffectMath.forstallMultiplier(3, -2), "forstall negative countdown multiplier");
        eq(1.0F, TetraCoreEffectMath.forstallMultiplier(3, 1), "forstall cooldown multiplier");
        eq(1.0F, TetraCoreEffectMath.forstallMultiplier(0, 0), "forstall level 0 multiplier");
        eq(50, TetraCoreEffectMath.forstallResetTicks(2.5F), "forstall reset ticks");
        eq(1, TetraCoreEffectMath.forstallResetTicks(0.05F), "forstall reset ticks rounds");
        eq(0, TetraCoreEffectMath.forstallNextCountdown(1), "forstall countdown 1 to 0");
        eq(0, TetraCoreEffectMath.forstallNextCountdown(0), "forstall countdown clamps at 0");
        eq(2, TetraCoreEffectMath.forstallNextCountdown(3), "forstall countdown decrement");
        check(TetraCoreEffectMath.forstallPlaysSound(1), "forstall plays sound at 1 -> 0");
        check(!TetraCoreEffectMath.forstallPlaysSound(2), "forstall no sound above 1");
        check(!TetraCoreEffectMath.forstallPlaysSound(0), "forstall no sound at 0");

        eqFloat(5.0F, TetraCoreEffectMath.lifeDrainHeal(50, 10.0F), "life drain heal 50%");
        eqFloat(7.5F, TetraCoreEffectMath.lifeDrainHeal(100, 7.5F), "life drain heal 100%");
        eqFloat(0.0F, TetraCoreEffectMath.lifeDrainHeal(0, 10.0F), "life drain level 0");

        eq(2, TetraCoreEffectMath.fiberProliferationCount(50, 2.9F, 0.49), "fiber chance pass");
        eq(1, TetraCoreEffectMath.fiberProliferationCount(50, 0.2F, 0.1), "fiber minimum count 1");
        eq(0, TetraCoreEffectMath.fiberProliferationCount(50, 3.0F, 0.5), "fiber chance boundary fail");
        eq(0, TetraCoreEffectMath.fiberProliferationCount(0, 3.0F, 0.0), "fiber level 0");
        eq(1, TetraCoreEffectMath.fiberProliferationCount(100, 1.2F, 0.999), "fiber 100% chance");
    }

    private static void traitFormulas() {
        eqFloat(0.2F, TetraTraitMath.bloodLowBonus(29.0, 100.0), "bloodlow bonus below threshold");
        eqFloat(0.0F, TetraTraitMath.bloodLowBonus(30.0, 100.0), "bloodlow boundary");
        eqFloat(0.0F, TetraTraitMath.bloodLowBonus(10.0, 0.0), "bloodlow zero max health");
        eqFloat(0.2F, TetraTraitMath.bloodFullBonus(81.0, 100.0), "bloodfull bonus above threshold");
        eqFloat(0.0F, TetraTraitMath.bloodFullBonus(80.0, 100.0), "bloodfull boundary");

        eqFloat(1.3F, TetraTraitMath.heightBonus(10.0, 7.0), "height bonus lower target");
        eqFloat(1.5F, TetraTraitMath.heightBonus(10.0, 0.0), "height clamp positive");
        eqFloat(0.5F, TetraTraitMath.heightBonus(0.0, 10.0), "height clamp negative");
        eqFloat(1.2F, TetraTraitMath.heightBonus(10.0, 8.0), "height small advantage");

        eqFloat(0.75F, TetraTraitMath.sniperBonus(5.0), "sniper near");
        eqFloat(1.0F, TetraTraitMath.sniperBonus(10.0), "sniper boundary 10");
        eqFloat(1.1F, TetraTraitMath.sniperBonus(20.0), "sniper middle");
        eqFloat(1.2F, TetraTraitMath.sniperBonus(30.0), "sniper boundary 30");
        eqFloat(2.0F, TetraTraitMath.sniperBonus(50.0), "sniper far");
        eqFloat(2.0F, TetraTraitMath.sniperBonus(80.0), "sniper clamps at 50");
        eqFloat(0.5F, TetraTraitMath.sniperBonus(0.0), "sniper zero distance");

        eqFloat(0.0F, TetraTraitMath.comboBonus(0), "combo 0");
        eqFloat(0.09F, TetraTraitMath.comboBonus(3), "combo 3");
        eq(1, TetraTraitMath.nextComboCount(0), "combo increment 0");
        eq(5, TetraTraitMath.nextComboCount(4), "combo increment 4");
        eq(5, TetraTraitMath.nextComboCount(5), "combo capped at 5");
        eqFloat(0.09F, TetraTraitMath.lastActiveBonus(
                new double[]{0.2, 0.2, 0.5, 1.3, 1.0, 0.09},
                new boolean[]{true, false, false, false, false, true}), "last active wins order");
        eqFloat(0.2F, TetraTraitMath.lastActiveBonus(new double[]{0.2, 0.2}, new boolean[]{true, false}), "only bloodlow active");
        eqFloat(0.0F, TetraTraitMath.lastActiveBonus(new double[]{0.2, 0.2}, new boolean[]{false, false}), "no active traits");
        eqFloat(1.09F, TetraTraitMath.finalDamageMultiplier(0.09F), "final multiplier 1 + bonus");

        double[] zeroDistance = TetraTraitMath.hitawayVelocity(1.0, 1.0, 1.0, 1.0);
        eqFloat(0.0F, (float) zeroDistance[0], "hitaway zero distance x");
        eqFloat(0.4F, (float) zeroDistance[1], "hitaway zero distance y");
        eqFloat(0.0F, (float) zeroDistance[2], "hitaway zero distance z");
        check(Double.isFinite(zeroDistance[0]) && Double.isFinite(zeroDistance[1]) && Double.isFinite(zeroDistance[2]), "hitaway zero distance finite");
        double[] nearZero = TetraTraitMath.hitawayVelocity(0.000001, 0.0, 0.0, 0.0);
        check(nearZero[0] == 0.0 && nearZero[1] == 0.4 && nearZero[2] == 0.0, "hitaway epsilon guard");
        double[] oneBlock = TetraTraitMath.hitawayVelocity(1.0, 0.0, 0.0, 0.0);
        eqFloat(-2.0F, (float) oneBlock[0], "hitaway one block x");
        eqFloat(0.4F, (float) oneBlock[1], "hitaway one block y");
        eqFloat(0.0F, (float) oneBlock[2], "hitaway one block z");
        double[] close = TetraTraitMath.hitawayVelocity(0.5, 0.0, 0.0, 0.0);
        eqFloat(-2.0F, (float) close[0], "hitaway close distance uses max(1, dis) strength");
        double[] diagonal = TetraTraitMath.hitawayVelocity(3.0, 4.0, 0.0, 0.0);
        check(Math.abs(diagonal[0] + 0.24) < 1e-9 && Math.abs(diagonal[2] + 0.32) < 1e-9, "hitaway diagonal direction");

        eqFloat(0.5F, TetraTraitMath.CERTUS_CHARGE_BONUS, "certus charge bonus");
        eqFloat(0.2F, (float) TetraTraitMath.expMultiplier(1), "exp multiplier 1");
        eqFloat(0.5F, (float) TetraTraitMath.expMultiplier(2), "exp multiplier 2");
        eqFloat(1.0F, (float) TetraTraitMath.expMultiplier(3), "exp multiplier 3");
        eqFloat(0.0F, (float) TetraTraitMath.expMultiplier(0), "exp multiplier 0");
        eq(1, TetraTraitMath.expBonus(5, 0.2), "exp bonus ceil 1.0");
        eq(3, TetraTraitMath.expBonus(5, 0.5), "exp bonus ceil 2.5");
        eq(5, TetraTraitMath.expBonus(5, 1.0), "exp bonus ceil 5.0");
        eq(0, TetraTraitMath.expBonus(0, 0.5), "exp bonus zero reward");
        eq(1, TetraTraitMath.steppedEffectAmplifier(0, 4), "amplifier step 0 to 1");
        eq(4, TetraTraitMath.steppedEffectAmplifier(3, 4), "amplifier step 3 to 4");
        eq(-1, TetraTraitMath.steppedEffectAmplifier(4, 4), "amplifier capped at 4");
        eq(0, TetraTraitMath.homologyRepair(0), "homology repair 0");
        eq(0, TetraTraitMath.homologyRepair(1), "homology repair 1 floors to 0");
        eq(0, TetraTraitMath.homologyRepair(39), "homology repair 39 floors to 0");
        eq(1, TetraTraitMath.homologyRepair(40), "homology repair 40");
        eq(1, TetraTraitMath.homologyRepair(64), "homology repair 64 floors to 1");
        eq(1, TetraTraitMath.homologyRepair(100), "homology repair cap 64");

        check(Math.abs(TetraTraitMath.pointSegmentDistance(2, 0, 0, 1, 0, 0, 3, 0, 0)) < 1e-9, "trail distance on segment");
        check(Math.abs(TetraTraitMath.pointSegmentDistance(2, 3, 0, 1, 0, 0, 3, 0, 0) - 3.0) < 1e-9, "trail distance perpendicular");
        check(Math.abs(TetraTraitMath.pointSegmentDistance(0, 0, 0, 1, 0, 0, 3, 0, 0) - 1.0) < 1e-9, "trail distance endpoint");
        check(Math.abs(TetraTraitMath.pointSegmentDistance(0, 0, 0, 2, 2, 2, 2, 2, 2) - Math.sqrt(12)) < 1e-9, "trail distance degenerate segment");
    }

    private static void legacyTraitAndCoreContracts() throws IOException {
        String traitsSource = source("io/github/jasonsimpart/compat/tetra/TetraLegacyTraits.java");
        int damageStart = traitsSource.indexOf("private static void onIncomingDamage(");
        int damageEnd = traitsSource.indexOf("private static float computeDamageBonus", damageStart);
        check(damageStart >= 0 && damageEnd > damageStart, "legacy damage handler found");
        String damageHandler = traitsSource.substring(damageStart, damageEnd);
        int phantomIndex = damageHandler.indexOf("instanceof PhantomArrowEntity");
        int heldItemIndex = damageHandler.indexOf("heldStack.getItem() instanceof IModularItem");
        check(phantomIndex >= 0 && heldItemIndex > phantomIndex, "phantom arrow special handling precedes held-item check");
        check(damageHandler.contains("target.invulnerableTime = 0"), "phantom arrow immu resets invulnerableTime");
        check(damageHandler.contains("finalDamage = phantomArrow.getPhantomArrowDamage()"), "phantom arrow overrides damage");
        check(damageHandler.contains("phantomTriggerBlocked = !phantomArrow.getPhantomArrowTrigger()"), "phantom arrow trigger flag");
        check(damageHandler.contains("event.setAmount(finalDamage)"), "phantom arrow damage is applied");

        int hitawayStart = traitsSource.indexOf("private static void applyHitAway(");
        int hitawayEnd = traitsSource.indexOf("private static void addPursuit", hitawayStart);
        check(hitawayStart >= 0 && hitawayEnd > hitawayStart, "hitaway handler found");
        String hitaway = traitsSource.substring(hitawayStart, hitawayEnd);
        check(hitaway.contains("getNearbyEntities(Mob.class") && hitaway.contains("ignoreLineOfSight"), "hitaway matches legacy nearby mob query");
        check(!hitaway.contains("mob != target") && !hitaway.contains("!= target"), "hitaway includes primary struck mob");
        int inventoryLoopCount = countOccurrences(traitsSource, "for (int slot = 0; slot < inventory.getContainerSize(); slot++)");
        check(inventoryLoopCount >= 2, "legacy inventory loops cover slot 0 through container size (including offhand)");
        check(!traitsSource.contains("slot <= 36"), "legacy inventory loops no longer stop at slot 36");

        String phantomArrows = source("io/github/jasonsimpart/compat/tetra/TetraPhantomArrows.java");
        check(phantomArrows.contains("spawnCombined(ServerLevel level, Player player, Entity target, float damage, int count)"), "combined mode-2 spawner exists");
        check(phantomArrows.contains("spawnVolley(level, player, target, damage, count, 2)"), "combined mode-2 uses tick multiplier 2");
        check(phantomArrows.contains("skyPos(level, target, 15, 4)") && phantomArrows.contains("tries < 6"), "mode-2 sky height/min and retry geometry");
        check(phantomArrows.contains("randomAround(level, sky, 8.0F, 2.0F)"), "mode-2 spawn radius +-8/+-2");
        check(phantomArrows.contains("arrow.setPhantomArrowTick(j * tickMultiplier)"), "mode-2 tick j*2");
        check(phantomArrows.contains("0.01F") && phantomArrows.contains("5.0F + level.getRandom().nextFloat() * 10.0F"), "mode-2 speed and randomized inaccuracy");
        check(phantomArrows.contains("arrow.setPhantomArrowTick(20)"), "pursuit mode keeps tick 20");
        check(traitsSource.contains("TetraPhantomArrows.spawnCombined(serverLevel, player, pursuit.target, 4.0F, 8)"), "combined volley uses mode-2 spawner");
        check(traitsSource.contains("addPursuit(player, target, 3, 2)"), "combined volley uses 3 rounds");
        check(!traitsSource.contains("spawnPursuitRound(serverLevel, player, pursuit.target, 4.0F, 8"), "combined volley no longer uses pursuit geometry");

        String coreSource = source("io/github/jasonsimpart/compat/tetra/TetraCoreEffects.java");
        check(coreSource.contains("EventPriority.HIGHEST, TetraCoreEffects::onForstallDamage"), "forstall listener priority HIGHEST");
        check(coreSource.contains("EventPriority.LOW, TetraCoreEffects::onLifeDrainAndChargeDamage"), "life_drain/charge listener priority LOW");
        check(!coreSource.contains("getDirectEntity() != player"), "core effects allow projectile attacks");
        check(coreSource.contains("event.getSource().getEntity() instanceof Player"), "core effects use source player");
        int forstallStart = coreSource.indexOf("private static void onForstallDamage(");
        int drainStart = coreSource.indexOf("private static void onLifeDrainAndChargeDamage(");
        int drainEnd = coreSource.indexOf("private static void onPlayerTick", drainStart);
        check(forstallStart >= 0 && drainStart > forstallStart && drainEnd > drainStart, "core damage handler ordering");
        String drainCharge = coreSource.substring(drainStart, drainEnd);
        int lifeDrainIndex = drainCharge.indexOf("LIFE_DRAIN");
        int chargeIndex = drainCharge.indexOf("CHARGE");
        check(lifeDrainIndex >= 0 && chargeIndex > lifeDrainIndex, "life_drain runs before charge");
        check(coreSource.indexOf("EventPriority.HIGHEST") < coreSource.indexOf("EventPriority.LOW"), "forstall priority precedes life_drain/charge");
    }

    private static void deferredApplyEnchantmentsContract() throws IOException {
        String dragonfireJson = "{\"type\":\"tetra:apply_enchantments\",\"force\":true,\"enchantments\":{\"minecraft:fire_aspect\":2}}";
        DeferredApplyEnchantmentOutcome dragonfire = DeferredApplyEnchantmentOutcome.fromJson(parseObject(dragonfireJson));
        eq(1, dragonfire.getEnchantments().size(), "dragonfire outcome enchantment count");
        eq(2, dragonfire.getEnchantments().get(ResourceLocation.tryParse("minecraft:fire_aspect")), "dragonfire fire_aspect level");
        check(dragonfire.isForce(), "dragonfire force true");
        eq(StackMode.max, dragonfire.getStacking(), "dragonfire default stacking max");

        String dreadsteelJson = "{\"type\":\"tetra:apply_enchantments\",\"force\":true,\"enchantments\":{\"minecraft:soul_fire_aspect\":2}}";
        DeferredApplyEnchantmentOutcome dreadsteel = DeferredApplyEnchantmentOutcome.fromJson(parseObject(dreadsteelJson));
        eq(2, dreadsteel.getEnchantments().get(ResourceLocation.tryParse("minecraft:soul_fire_aspect")), "dreadsteel soul_fire_aspect level");
        check(dreadsteel.isForce(), "dreadsteel force true");

        DeferredApplyEnchantmentOutcome defaults = new DeferredApplyEnchantmentOutcome();
        check(defaults.getEnchantments().isEmpty(), "default outcome has empty enchantment map");
        check(!defaults.isForce(), "default outcome force false");
        eq(StackMode.max, defaults.getStacking(), "default outcome stacking max");

        String malformedJson = "{\"type\":\"tetra:apply_enchantments\",\"force\":\"bad\",\"stacking\":\"bogus\","
                + "\"enchantments\":{\"bad id\":2,\"minecraft:soul_fire_aspect\":\"oops\",\"minecraft:fire_aspect\":3}}";
        DeferredApplyEnchantmentOutcome malformed = DeferredApplyEnchantmentOutcome.fromJson(parseObject(malformedJson));
        eq(1, malformed.getEnchantments().size(), "malformed entries are skipped");
        eq(3, malformed.getEnchantments().get(ResourceLocation.tryParse("minecraft:fire_aspect")), "valid malformed-json entry kept");
        check(!malformed.isForce(), "malformed force falls back false");
        eq(StackMode.max, malformed.getStacking(), "malformed stacking falls back max");

        DeferredApplyEnchantmentOutcome stacked = DeferredApplyEnchantmentOutcome.fromJson(
                parseObject("{\"type\":\"tetra:apply_enchantments\",\"stacking\":\"add\",\"enchantments\":{}}"));
        eq(StackMode.add, stacked.getStacking(), "explicit stacking parsed");

        // No Minecraft registries are bound in this offline JVM; apply must fail safe without an NPE.
        boolean applied = dragonfire.apply(null, null, "slot", false, null, null, Map.of(), null, null, null, null, false, null, 0.0F);
        check(!applied, "deferred outcome safely skips missing level/registry");

        JsonObject mixins = parseObject(resource("createdelightcore.mixins.json"));
        check(containsString(mixins.getAsJsonArray("mixins"), "tetra.CraftingEffectOutcomeDeserializerMixin"), "deserializer mixin registered in common mixins");
        check(!containsString(mixins.getAsJsonArray("client"), "tetra.CraftingEffectOutcomeDeserializerMixin"), "deserializer mixin not in client mixins");

        String expectedDescriptor = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lse/mickelus/tetra/craftingeffect/outcome/CraftingEffectOutcome;";
        Set<String> targetMethods = new LinkedHashSet<>();
        readClass("se/mickelus/tetra/craftingeffect/outcome/CraftingEffectOutcome$Deserializer", new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                targetMethods.add(name + descriptor);
                return null;
            }
        });
        check(targetMethods.contains(expectedDescriptor), "Tetra deserializer target method exists");

        Set<String> mixinTargets = new LinkedHashSet<>();
        boolean[] injectFound = {false};
        List<String> injectMethods = new ArrayList<>();
        boolean[] cancellable = {false};
        String[] atValue = {null};
        readClass("io/github/jasonsimpart/mixin/tetra/CraftingEffectOutcomeDeserializerMixin", new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if ("Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) {
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String elementName, Object value) {
                                    if (value instanceof org.objectweb.asm.Type type) {
                                        mixinTargets.add(type.getInternalName());
                                    }
                                }
                            };
                        }
                    };
                }
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if ("createdelightcore$deferApplyEnchantments".equals(name)) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                            if ("Lorg/spongepowered/asm/mixin/injection/Inject;".equals(annotationDescriptor)) {
                                injectFound[0] = true;
                                return new AnnotationVisitor(Opcodes.ASM9) {
                                    @Override
                                    public void visit(String annotationName, Object value) {
                                        if ("cancellable".equals(annotationName)) {
                                            cancellable[0] = Boolean.TRUE.equals(value);
                                        }
                                    }

                                    @Override
                                    public AnnotationVisitor visitArray(String annotationName) {
                                        if ("method".equals(annotationName)) {
                                            return new AnnotationVisitor(Opcodes.ASM9) {
                                                @Override
                                                public void visit(String name, Object value) {
                                                    if (value instanceof String string) {
                                                        injectMethods.add(string);
                                                    }
                                                }
                                            };
                                        }
                                        if ("at".equals(annotationName)) {
                                            return new AnnotationVisitor(Opcodes.ASM9) {
                                                @Override
                                                public AnnotationVisitor visitAnnotation(String name, String annotationDescriptor) {
                                                    if ("Lorg/spongepowered/asm/mixin/injection/At;".equals(annotationDescriptor)) {
                                                        return new AnnotationVisitor(Opcodes.ASM9) {
                                                            @Override
                                                            public void visit(String elementName, Object value) {
                                                                if ("value".equals(elementName)) {
                                                                    atValue[0] = String.valueOf(value);
                                                                }
                                                            }
                                                        };
                                                    }
                                                    return null;
                                                }
                                            };
                                        }
                                        return null;
                                    }

                                    @Override
                                    public AnnotationVisitor visitAnnotation(String annotationName, String annotationDescriptor) {
                                        if ("at".equals(annotationName) && "Lorg/spongepowered/asm/mixin/injection/At;".equals(annotationDescriptor)) {
                                            return new AnnotationVisitor(Opcodes.ASM9) {
                                                @Override
                                                public void visit(String name, Object value) {
                                                    if ("value".equals(name)) {
                                                        atValue[0] = String.valueOf(value);
                                                    }
                                                }
                                            };
                                        }
                                        return null;
                                    }
                                };
                            }
                            return null;
                        }
                    };
                }
                return null;
            }
        });
        check(mixinTargets.contains("se/mickelus/tetra/craftingeffect/outcome/CraftingEffectOutcome$Deserializer"), "@Mixin targets Tetra CraftingEffectOutcome$Deserializer");
        check(injectFound[0], "mixin has @Inject");
        check(injectMethods.contains(expectedDescriptor), "@Inject method signature matches Tetra deserializer");
        check(cancellable[0], "@Inject is cancellable");
        eq("HEAD", atValue[0], "@Inject at HEAD");

        String deferredSource = source("io/github/jasonsimpart/compat/tetra/DeferredApplyEnchantmentOutcome.java");
        check(deferredSource.contains("implements CraftingEffectOutcome"), "deferred outcome implements CraftingEffectOutcome");
        check(deferredSource.contains("registryAccess.lookup(Registries.ENCHANTMENT)"), "deferred outcome resolves registry lazily");
        check(deferredSource.contains("ResourceKey.create(Registries.ENCHANTMENT"), "deferred outcome builds enchantment ResourceKey");
        check(deferredSource.contains("acceptsEnchantment(stack, enchantment, false) || force"), "deferred outcome replicates acceptsEnchantment/force");
        check(deferredSource.contains("TetraEnchantmentHelper.applyEnchantment"), "deferred outcome uses TetraEnchantmentHelper.applyEnchantment");
        check(deferredSource.contains("stacking.evaluate(existingLevel, enchantmentLevel)"), "deferred outcome uses StackMode.evaluate");
        check(deferredSource.contains("LOGGER.warn"), "deferred outcome logs missing enchantments");
        String pluginSource = source("io/github/jasonsimpart/mixin/CDCMixinPlugin.java");
        check(pluginSource.contains("Rule.forPackage(MIXIN_ROOT + \"tetra.\", ModIds.TETRA)"), "tetra mixin gated by ModIds.TETRA");
    }

    private static boolean containsString(JsonArray array, String value) {
        for (JsonElement element : array) {
            if (value.equals(element.getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private static byte[] readClassBytes(String internalName) throws IOException {
        String resource = internalName + ".class";
        try (InputStream stream = TetraBatchDTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + resource);
            }
            return stream.readAllBytes();
        }
    }

    private static void readClass(String internalName, ClassVisitor visitor) throws IOException {
        byte[] bytes = readClassBytes(internalName);
        new ClassReader(bytes).accept(visitor, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
    }

    private static Path resolveResource(String relative) {
        return resourcesDir.resolve(relative);
    }

    private static String resource(String relative) throws IOException {
        return Files.readString(resolveResource(relative), StandardCharsets.UTF_8);
    }

    private static String source(String relative) throws IOException {
        return Files.readString(sourceDir.resolve(relative), StandardCharsets.UTF_8);
    }

    private static JsonObject parseObject(String json) {
        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonObject()) {
            throw new AssertionError("Expected JSON object");
        }
        return element.getAsJsonObject();
    }

    private static boolean isPng(byte[] bytes) {
        byte[] magic = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        if (bytes.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (bytes[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isOgg(byte[] bytes) {
        return bytes.length >= 4 && bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S';
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void eq(Object expected, Object actual, String message) {
        checks++;
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void eqFloat(float expected, float actual, String message) {
        checks++;
        if (Math.abs(expected - actual) > 1e-5F) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
