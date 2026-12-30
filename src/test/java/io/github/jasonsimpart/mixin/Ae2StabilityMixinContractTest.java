package io.github.jasonsimpart.mixin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.jasonsimpart.util.ModIds;
import net.minecraft.core.SectionPos;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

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

/**
 * Offline-safe bytecode and plugin contracts for AE2 QNB NPE and C2ME
 * non-blocking block-entity lookups. Does not start Minecraft.
 */
public final class Ae2StabilityMixinContractTest {
    private static final String MIXIN_PACKAGE = "io.github.jasonsimpart.mixin.";
    private static final String QUANTUM_CLUSTER = "appeng/me/cluster/implementations/QuantumCluster";
    private static final String AE_BASE_ENTITY_BLOCK = "appeng/block/AEBaseEntityBlock";
    private static final String QUANTUM_CLUSTER_MIXIN =
            "io/github/jasonsimpart/mixin/ae2/QuantumClusterMixin";
    private static final String AE_BASE_ENTITY_BLOCK_MIXIN =
            "io/github/jasonsimpart/mixin/ae2/AEBaseEntityBlockMixin";
    private static final String GET_ACTIONABLE_NODE = "getActionableNode()Lappeng/api/networking/IGridNode;";
    private static final String GET_BLOCK_ENTITY =
            "getBlockEntity(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
                    + "Lappeng/blockentity/AEBaseBlockEntity;";
    private static final String BLOCK_GETTER_GET_BLOCK_ENTITY =
            "Lnet/minecraft/world/level/BlockGetter;getBlockEntity(Lnet/minecraft/core/BlockPos;)"
                    + "Lnet/minecraft/world/level/block/entity/BlockEntity;";
    private static final String WRAP_METHOD =
            "getBlockEntity(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
                    + "Lappeng/blockentity/AEBaseBlockEntity;";
    private static final Pattern AE2_PACKAGE_RULE = Pattern.compile(
            "Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\"ae2\\.\"\\s*,\\s*ModIds\\.AE2\\s*\\)");
    private static final List<String> EXPECTED_MIXINS = List.of(
            "ae2.AEBaseEntityBlockMixin",
            "ae2.QuantumClusterMixin"
    );

    private static int checks;

    private Ae2StabilityMixinContractTest() {
    }

    public static void main(String[] args) throws IOException {
        run(System.getProperty("ae2Stability.resourcesDir"), System.getProperty("ae2Stability.sourceDir"));
    }

    public static void run(String resourcesDir, String sourceDir) throws IOException {
        if (resourcesDir == null || resourcesDir.isBlank() || sourceDir == null || sourceDir.isBlank()) {
            throw new IllegalArgumentException("ae2Stability.resourcesDir and ae2Stability.sourceDir are required");
        }
        Path resources = Path.of(resourcesDir);
        Path sources = Path.of(sourceDir);
        check("ae2".equals(ModIds.AE2), "ModIds.AE2 must be ae2");
        verifyMixinConfig(resources);
        verifyPluginGating(sources);
        verifyAe2TargetContracts();
        verifyQuantumClusterMixin(sources);
        verifyAeBaseEntityBlockMixin(sources);
        verifyChunkShiftEquivalence();
        System.out.println("AE2 stability mixin contract: " + checks + " checks passed");
    }

    private static void verifyMixinConfig(Path resources) throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(
                resources.resolve("createdelightcore.mixins.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> mixins = readArray(config, "mixins");
        Set<String> client = readArray(config, "client");
        for (String mixin : EXPECTED_MIXINS) {
            check(mixins.contains(mixin), "createdelightcore.mixins.json mixins is missing " + mixin);
            check(!client.contains(mixin), mixin + " must stay in common mixins for integrated ServerLevel");
        }
    }

    private static void verifyPluginGating(Path sources) throws IOException {
        String plugin = Files.readString(
                sources.resolve("io/github/jasonsimpart/mixin/CDCMixinPlugin.java"), StandardCharsets.UTF_8)
                .replaceAll("\\s+", " ");
        check(AE2_PACKAGE_RULE.matcher(plugin).find(),
                "CDCMixinPlugin is missing Rule.forPackage(MIXIN_ROOT + \"ae2.\", ModIds.AE2)");
        check(!plugin.contains("CraftingTerm"),
                "CDCMixinPlugin must not gate AE2 quality CraftingTerm mixins");

        for (String mixin : EXPECTED_MIXINS) {
            String className = MIXIN_PACKAGE + mixin;
            expectGating(className, true, Set.of(ModIds.AE2));
            expectGating(className, false, Set.of());
            expectGating(className, false, Set.of(ModIds.QUALITY_FOOD));
            expectGating(className, false, Set.of(ModIds.CREATE));
        }
    }

    private static void expectGating(String mixinClassName, boolean expected, Set<String> loadedMods) {
        Predicate<String> modLoaded = loadedMods::contains;
        boolean actual = CDCMixinPlugin.shouldApplyMixin(mixinClassName, modLoaded);
        check(actual == expected,
                "CDCMixinPlugin gating for " + mixinClassName + " with mods " + loadedMods
                        + " expected " + expected + " but was " + actual);
    }

    private static void verifyAe2TargetContracts() throws IOException {
        ClassInfo cluster = readClass(QUANTUM_CLUSTER);
        check(cluster.fields.contains("center:Lappeng/blockentity/qnb/QuantumBridgeBlockEntity;"),
                "QuantumCluster is missing private center QuantumBridgeBlockEntity");
        check(cluster.methods.contains(GET_ACTIONABLE_NODE),
                "QuantumCluster is missing getActionableNode()IGridNode");

        ClassInfo block = readClass(AE_BASE_ENTITY_BLOCK);
        check(block.methods.contains(GET_BLOCK_ENTITY),
                "AEBaseEntityBlock is missing getBlockEntity(BlockGetter, BlockPos)");
        Set<String> calls = block.methodCalls.getOrDefault(GET_BLOCK_ENTITY, Set.of());
        check(calls.contains("net/minecraft/world/level/BlockGetter.getBlockEntity"
                        + "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),
                "AEBaseEntityBlock.getBlockEntity(BlockGetter, BlockPos) must invoke BlockGetter.getBlockEntity");
    }

    private static void verifyQuantumClusterMixin(Path sources) throws IOException {
        ClassInfo mixin = readClass(QUANTUM_CLUSTER_MIXIN);
        check(mixin.mixinTargets.contains(QUANTUM_CLUSTER), "QuantumClusterMixin must @Mixin QuantumCluster");
        check(Boolean.FALSE.equals(mixin.mixinRemap), "QuantumClusterMixin @Mixin remap must be false");
        check(mixin.fields.contains("center:Lappeng/blockentity/qnb/QuantumBridgeBlockEntity;"),
                "QuantumClusterMixin must @Shadow center");
        check(mixin.shadowFields.contains("center"), "QuantumClusterMixin center field must be @Shadow");
        check(mixin.injectMethods.contains("getActionableNode"),
                "QuantumClusterMixin must @Inject getActionableNode");
        check(mixin.injectHeads.contains("getActionableNode"),
                "QuantumClusterMixin getActionableNode inject must be at HEAD");
        check(mixin.cancellableInjects.contains("getActionableNode"),
                "QuantumClusterMixin getActionableNode inject must be cancellable");
        check(mixin.methods.stream().anyMatch(name -> name.startsWith(
                        "createdelightcore$guardDestroyedCluster")),
                "QuantumClusterMixin must declare createdelightcore$guardDestroyedCluster");
        String source = Files.readString(sources.resolve(
                "io/github/jasonsimpart/mixin/ae2/QuantumClusterMixin.java"), StandardCharsets.UTF_8);
        check(source.contains("@Inject") && source.contains("remap = false"),
                "QuantumClusterMixin source must declare @Inject and remap = false");
        check(source.contains("center == null") && source.contains("getMainNode() == null")
                        && source.contains("cir.setReturnValue(null)"),
                "QuantumClusterMixin must null-guard center and getMainNode before returning");
    }

    private static void verifyAeBaseEntityBlockMixin(Path sources) throws IOException {
        ClassInfo mixin = readClass(AE_BASE_ENTITY_BLOCK_MIXIN);
        check(mixin.mixinTargets.contains(AE_BASE_ENTITY_BLOCK),
                "AEBaseEntityBlockMixin must @Mixin AEBaseEntityBlock");
        check(Boolean.FALSE.equals(mixin.mixinRemap), "AEBaseEntityBlockMixin @Mixin remap must be false");
        check(mixin.wrapMethods.contains(WRAP_METHOD),
                "AEBaseEntityBlockMixin must @WrapOperation the BlockGetter/BlockPos getBlockEntity overload");
        check(mixin.invokeTargets.contains(BLOCK_GETTER_GET_BLOCK_ENTITY),
                "AEBaseEntityBlockMixin must wrap BlockGetter.getBlockEntity(BlockPos)");
        Set<String> wrapCalls = mixin.methodCalls.getOrDefault(
                "createdelightcore$getBlockEntityNonBlocking(Lnet/minecraft/world/level/BlockGetter;"
                        + "Lnet/minecraft/core/BlockPos;"
                        + "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)"
                        + "Lnet/minecraft/world/level/block/entity/BlockEntity;",
                Set.of());
        check(wrapCalls.contains("net/minecraft/server/level/ServerChunkCache.getChunkNow(II)"
                        + "Lnet/minecraft/world/level/chunk/LevelChunk;"),
                "AEBaseEntityBlockMixin must call ServerChunkCache.getChunkNow");
        check(wrapCalls.contains("net/minecraft/world/level/chunk/LevelChunk.getBlockEntity("
                        + "Lnet/minecraft/core/BlockPos;"
                        + "Lnet/minecraft/world/level/chunk/LevelChunk$EntityCreationType;)"
                        + "Lnet/minecraft/world/level/block/entity/BlockEntity;"),
                "AEBaseEntityBlockMixin must call LevelChunk.getBlockEntity(pos, EntityCreationType)");
        check(mixin.fieldRefs.contains("net/minecraft/world/level/chunk/LevelChunk$EntityCreationType.IMMEDIATE"),
                "AEBaseEntityBlockMixin must use EntityCreationType.IMMEDIATE");
        check(!mixin.fieldRefs.contains("net/minecraft/world/level/chunk/LevelChunk$EntityCreationType.CHECK"),
                "AEBaseEntityBlockMixin must not use EntityCreationType.CHECK");
        check(!wrapCalls.contains("net/minecraft/world/level/chunk/LevelChunk.getBlockEntity"
                        + "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),
                "AEBaseEntityBlockMixin must not use 1-arg LevelChunk.getBlockEntity (CHECK)");

        String source = Files.readString(sources.resolve(
                "io/github/jasonsimpart/mixin/ae2/AEBaseEntityBlockMixin.java"), StandardCharsets.UTF_8);
        check(source.contains("@WrapOperation") && source.contains("remap = false"),
                "AEBaseEntityBlockMixin source must declare @WrapOperation and remap = false");
        check(source.contains("ServerChunkCache.getChunkNow") || source.contains("getChunkNow("),
                "AEBaseEntityBlockMixin source must reference getChunkNow");
        check(source.contains("LevelChunk.EntityCreationType.IMMEDIATE"),
                "AEBaseEntityBlockMixin source must reference EntityCreationType.IMMEDIATE");
        check(!source.contains("EntityCreationType.CHECK"),
                "AEBaseEntityBlockMixin source must not reference EntityCreationType.CHECK");
        check(source.contains("original.call(level, pos)"),
                "AEBaseEntityBlockMixin must delegate non-ServerLevel lookups to original.call");
    }

    private static void verifyChunkShiftEquivalence() {
        int[] samples = {-33, -16, -1, 0, 15, 16, 31, 1024, -1024};
        for (int coord : samples) {
            check(SectionPos.blockToSectionCoord(coord) == (coord >> 4),
                    "SectionPos.blockToSectionCoord(" + coord + ") must equal " + coord + " >> 4");
        }
    }

    private static Set<String> readArray(JsonObject config, String key) {
        JsonArray array = config.getAsJsonArray(key);
        Set<String> values = new HashSet<>();
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return values;
    }

    private static ClassInfo readClass(String internalName) throws IOException {
        ClassInfo info = new ClassInfo();
        String resource = internalName + ".class";
        try (InputStream stream = Ae2StabilityMixinContractTest.class.getClassLoader()
                .getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + internalName);
            }
            new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if ("Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) {
                        return new AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String name, Object value) {
                                if ("remap".equals(name) && value instanceof Boolean remap) {
                                    info.mixinRemap = remap;
                                }
                            }

                            @Override
                            public AnnotationVisitor visitArray(String name) {
                                return new AnnotationVisitor(Opcodes.ASM9) {
                                    @Override
                                    public void visit(String arrayName, Object value) {
                                        if (value instanceof Type type) {
                                            info.mixinTargets.add(type.getInternalName());
                                        }
                                    }
                                };
                            }
                        };
                    }
                    return null;
                }

                @Override
                public FieldVisitor visitField(int access, String name, String descriptor,
                                               String signature, Object value) {
                    info.fields.add(name + ":" + descriptor);
                    return new FieldVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                            if ("Lorg/spongepowered/asm/mixin/Shadow;".equals(annotationDescriptor)) {
                                info.shadowFields.add(name);
                            }
                            return null;
                        }
                    };
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    String member = name + descriptor;
                    info.methods.add(member);
                    Set<String> calls = info.methodCalls.computeIfAbsent(member, ignored -> new HashSet<>());
                    return new MethodVisitor(Opcodes.ASM9) {
                        String injectMethod;
                        String wrapMethod;
                        String atValue;
                        boolean cancellable;
                        boolean inject;
                        boolean wrap;

                        @Override
                        public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                            if ("Lorg/spongepowered/asm/mixin/injection/Inject;".equals(annotationDescriptor)) {
                                inject = true;
                                return injectOrWrapVisitor(true);
                            }
                            if ("Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;"
                                    .equals(annotationDescriptor)) {
                                wrap = true;
                                return injectOrWrapVisitor(false);
                            }
                            return null;
                        }

                        private AnnotationVisitor injectOrWrapVisitor(boolean isInject) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String annotationName, Object value) {
                                    if ("cancellable".equals(annotationName) && Boolean.TRUE.equals(value)) {
                                        cancellable = true;
                                    }
                                }

                                @Override
                                public AnnotationVisitor visitArray(String annotationName) {
                                    if ("method".equals(annotationName)) {
                                        return new AnnotationVisitor(Opcodes.ASM9) {
                                            @Override
                                            public void visit(String arrayName, Object value) {
                                                if (isInject) {
                                                    injectMethod = String.valueOf(value);
                                                } else {
                                                    wrapMethod = String.valueOf(value);
                                                }
                                            }
                                        };
                                    }
                                    if ("at".equals(annotationName)) {
                                        return new AnnotationVisitor(Opcodes.ASM9) {
                                            @Override
                                            public AnnotationVisitor visitAnnotation(String nestedName,
                                                                                     String nestedDescriptor) {
                                                if ("Lorg/spongepowered/asm/mixin/injection/At;"
                                                        .equals(nestedDescriptor)) {
                                                    return new AnnotationVisitor(Opcodes.ASM9) {
                                                        @Override
                                                        public void visit(String atName, Object value) {
                                                            if ("value".equals(atName)) {
                                                                atValue = String.valueOf(value);
                                                            }
                                                            if ("target".equals(atName)) {
                                                                info.invokeTargets.add(String.valueOf(value));
                                                            }
                                                        }
                                                    };
                                                }
                                                return null;
                                            }
                                        };
                                    }
                                    return super.visitArray(annotationName);
                                }
                            };
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName,
                                                    String methodDescriptor, boolean isInterface) {
                            calls.add(owner + "." + methodName + methodDescriptor);
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                            info.fieldRefs.add(owner + "." + fieldName);
                        }

                        @Override
                        public void visitEnd() {
                            if (inject && injectMethod != null) {
                                info.injectMethods.add(injectMethod);
                                if ("HEAD".equals(atValue)) {
                                    info.injectHeads.add(injectMethod);
                                }
                                if (cancellable) {
                                    info.cancellableInjects.add(injectMethod);
                                }
                            }
                            if (wrap && wrapMethod != null) {
                                info.wrapMethods.add(wrapMethod);
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return info;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static final class ClassInfo {
        private final Set<String> mixinTargets = new HashSet<>();
        private Boolean mixinRemap;
        private final Set<String> fields = new HashSet<>();
        private final Set<String> shadowFields = new HashSet<>();
        private final Set<String> methods = new HashSet<>();
        private final java.util.Map<String, Set<String>> methodCalls = new java.util.HashMap<>();
        private final Set<String> injectMethods = new HashSet<>();
        private final Set<String> injectHeads = new HashSet<>();
        private final Set<String> cancellableInjects = new HashSet<>();
        private final Set<String> wrapMethods = new HashSet<>();
        private final Set<String> invokeTargets = new HashSet<>();
        private final Set<String> fieldRefs = new HashSet<>();
    }
}
