package io.github.jasonsimpart.mixin.functionalstorage;

import io.github.jasonsimpart.util.ModIds;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Offline-safe contract check for the Functional Storage compacting quality mixin.
 * Does not start Minecraft.
 */
public final class CompactingUtilMixinContractTest {
    private static final String COMPACTING_UTIL = "com/buuz135/functionalstorage/util/CompactingUtil";
    private static final String RESULT_CONSTRUCTOR =
            "com/buuz135/functionalstorage/util/CompactingUtil$Result.<init>(Lnet/minecraft/world/item/ItemStack;I)V";
    private static final Map<String, Set<String>> EXPECTED_TARGETS = Map.of(
            COMPACTING_UTIL, Set.of(
                    "findAllMatchingRecipes(Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/List;",
                    "findUpperTier(Lnet/minecraft/world/item/ItemStack;)Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;",
                    "findLowerTier(Lnet/minecraft/world/item/ItemStack;)Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;"
            ),
            "com/buuz135/functionalstorage/util/CompactingUtil$Result", Set.of(
                    "<init>(Lnet/minecraft/world/item/ItemStack;I)V"
            ),
            "de/cadentem/quality_food/util/QualityUtils", Set.of(
                    "getQuality(Lnet/minecraft/world/item/ItemStack;)Lde/cadentem/quality_food/core/codecs/Quality;",
                    "applyQuality(Lnet/minecraft/world/item/ItemStack;Lde/cadentem/quality_food/core/codecs/Quality;)Z"
            )
    );
    private static final Map<String, Set<String>> EXPECTED_BODY_CALLS = Map.of(
            "findAllMatchingRecipes(Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/List;", Set.of(
                    "java/util/List.add(Ljava/lang/Object;)Z"
            ),
            "findUpperTier(Lnet/minecraft/world/item/ItemStack;)Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;", Set.of(
                    RESULT_CONSTRUCTOR
            ),
            "findLowerTier(Lnet/minecraft/world/item/ItemStack;)Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;", Set.of(
                    RESULT_CONSTRUCTOR
            )
    );
    private static final Pattern FUNCTIONAL_STORAGE_GUARD = Pattern.compile(
            "Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\"functionalstorage\\.\"\\s*,\\s*"
                    + "ModIds\\.FUNCTIONAL_STORAGE\\s*,\\s*ModIds\\.QUALITY_FOOD\\s*\\)"
    );

    private CompactingUtilMixinContractTest() {
    }

    public static void main(String[] args) throws IOException {
        run(System.getProperty("compactingMixin.resourcesDir"), System.getProperty("compactingMixin.sourceDir"));
    }

    public static void run(String resourcesDir, String sourceDir) throws IOException {
        int checks = 0;
        for (Map.Entry<String, Set<String>> entry : EXPECTED_TARGETS.entrySet()) {
            Set<String> methods = readMethods(entry.getKey());
            for (String expected : entry.getValue()) {
                if (!methods.contains(expected)) {
                    throw new AssertionError(entry.getKey() + " is missing expected member " + expected);
                }
                checks++;
            }
        }
        Map<String, Set<String>> bodyCalls = readMethodCalls(COMPACTING_UTIL);
        for (Map.Entry<String, Set<String>> entry : EXPECTED_BODY_CALLS.entrySet()) {
            Set<String> calls = bodyCalls.get(entry.getKey());
            if (calls == null) {
                throw new AssertionError(COMPACTING_UTIL + " is missing method " + entry.getKey());
            }
            for (String expected : entry.getValue()) {
                if (!calls.contains(expected)) {
                    throw new AssertionError(entry.getKey() + " does not call " + expected);
                }
                checks++;
            }
        }
        if (resourcesDir != null && !resourcesDir.isBlank()) {
            String mixinConfig = Files.readString(Path.of(resourcesDir, "createdelightcore.mixins.json"));
            if (!mixinConfig.contains("\"functionalstorage.CompactingUtilMixin\"")) {
                throw new AssertionError("CompactingUtilMixin is not registered in createdelightcore.mixins.json");
            }
            checks++;
        }
        if (sourceDir != null && !sourceDir.isBlank()) {
            String pluginSource = Files.readString(Path.of(sourceDir, "io/github/jasonsimpart/mixin/CDCMixinPlugin.java"));
            String normalized = pluginSource.replaceAll("\\s+", " ");
            if (!FUNCTIONAL_STORAGE_GUARD.matcher(normalized).find()) {
                throw new AssertionError("CDCMixinPlugin is missing the functionalstorage + quality_food gating rule");
            }
            if (!"functionalstorage".equals(ModIds.FUNCTIONAL_STORAGE)
                    || !"quality_food".equals(ModIds.QUALITY_FOOD)) {
                throw new AssertionError("Unexpected optional mod ids for Functional Storage quality gating");
            }
            checks += 2;
        }
        System.out.println("Functional Storage compacting contract: " + checks + " checks passed");
    }

    private static Set<String> readMethods(String internalName) throws IOException {
        Set<String> methods = new HashSet<>();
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

    private static Map<String, Set<String>> readMethodCalls(String internalName) throws IOException {
        Map<String, Set<String>> methodCalls = new HashMap<>();
        readClass(internalName, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                Set<String> calls = methodCalls.computeIfAbsent(name + descriptor, ignored -> new HashSet<>());
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName,
                                                String methodDescriptor, boolean isInterface) {
                        calls.add(owner + "." + methodName + methodDescriptor);
                    }
                };
            }
        });
        return methodCalls;
    }

    private static void readClass(String internalName, ClassVisitor visitor) throws IOException {
        String resource = internalName + ".class";
        try (InputStream stream = CompactingUtilMixinContractTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + internalName);
            }
            new ClassReader(stream).accept(visitor, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
    }
}
