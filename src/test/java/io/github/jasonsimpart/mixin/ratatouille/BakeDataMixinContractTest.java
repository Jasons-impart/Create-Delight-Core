package io.github.jasonsimpart.mixin.ratatouille;

import io.github.jasonsimpart.util.ModIds;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Offline-safe contract check for the Ratatouille oven quality mixin.
 * Does not start Minecraft.
 */
public final class BakeDataMixinContractTest {
    private static final String BAKE_DATA = "org/forsteri/ratatouille/content/oven/BakeData";
    private static final String OVEN = "org/forsteri/ratatouille/content/oven/OvenBlockEntity";
    private static final String INVENTORY = "org/forsteri/ratatouille/content/oven/OvenBlockEntity$Inventory";
    private static final String MIXIN = "io/github/jasonsimpart/mixin/ratatouille/BakeDataMixin";
    private static final String PROCESS_FOOD =
            "processFood(Lorg/forsteri/ratatouille/content/oven/OvenBlockEntity;)V";
    private static final String SET_STACK_IN_SLOT = "(ILnet/minecraft/world/item/ItemStack;)V";
    private static final String IITEM_HANDLER = "net/neoforged/neoforge/items/IItemHandler";
    private static final String IITEM_HANDLER_DESC = "L" + IITEM_HANDLER + ";";
    private static final Pattern RATATOUILLE_GUARD = Pattern.compile(
            "Rule\\.forPackage\\(\\s*MIXIN_ROOT\\s*\\+\\s*\"ratatouille\\.\"\\s*,\\s*"
                    + "ModIds\\.RATATOUILLE\\s*,\\s*ModIds\\.QUALITY_FOOD\\s*\\)"
    );

    private BakeDataMixinContractTest() {
    }

    public static void main(String[] args) throws IOException {
        run(
                System.getProperty("ratatouilleMixin.resourcesDir"),
                System.getProperty("ratatouilleMixin.sourceDir"),
                System.getProperty("ratatouilleMixin.classesDir")
        );
    }

    public static void run(String resourcesDir, String sourceDir, String classesDir) throws IOException {
        int checks = 0;
        checks += verifyRatatouilleSymbols();
        if (resourcesDir == null || resourcesDir.isBlank()) {
            throw new IllegalArgumentException("ratatouilleMixin.resourcesDir is required");
        }
        String mixinConfig = Files.readString(Path.of(resourcesDir, "createdelightcore.mixins.json"));
        if (!mixinConfig.contains("\"ratatouille.BakeDataMixin\"")) {
            throw new AssertionError("BakeDataMixin is not registered in createdelightcore.mixins.json");
        }
        checks++;
        if (sourceDir == null || sourceDir.isBlank()) {
            throw new IllegalArgumentException("ratatouilleMixin.sourceDir is required");
        }
        String pluginSource = Files.readString(Path.of(sourceDir, "io/github/jasonsimpart/mixin/CDCMixinPlugin.java"));
        String normalized = pluginSource.replaceAll("\\s+", " ");
        if (!RATATOUILLE_GUARD.matcher(normalized).find()) {
            throw new AssertionError("CDCMixinPlugin is missing the ratatouille + quality_food gating rule");
        }
        if (!"ratatouille".equals(ModIds.RATATOUILLE) || !"quality_food".equals(ModIds.QUALITY_FOOD)) {
            throw new AssertionError("Unexpected optional mod ids for Ratatouille quality gating");
        }
        checks += 2;
        checks += verifyCompiledMixin(classesDir);
        System.out.println("Ratatouille BakeData mixin contract: " + checks + " checks passed");
    }

    private static int verifyRatatouilleSymbols() throws IOException {
        int checks = 0;
        ClassNode bakeData = readClassNode(BAKE_DATA, null);
        expectMethod(bakeData, "processFood", "(Lorg/forsteri/ratatouille/content/oven/OvenBlockEntity;)V");
        checks++;
        expectPublicIntField(bakeData, "fanLevel");
        expectPublicIntField(bakeData, "sizeLevel");
        expectPublicIntField(bakeData, "tempLevel");
        checks += 3;

        ClassNode oven = readClassNode(OVEN, null);
        expectField(oven, "inventories");
        if (!hasMethodInHierarchy(oven, "notifyUpdate", "()V")) {
            throw new AssertionError("OvenBlockEntity is missing notifyUpdate()");
        }
        checks += 2;

        ClassNode inventory = readClassNode(INVENTORY, null);
        if (!implementsInterface(inventory, IITEM_HANDLER)) {
            throw new AssertionError("OvenBlockEntity$Inventory does not implement IItemHandler");
        }
        expectField(inventory, "tickTillFinishCooking");
        expectField(inventory, "lastRecipe");
        if (!hasMethodInHierarchy(inventory, "setStackInSlot", SET_STACK_IN_SLOT)) {
            throw new AssertionError("OvenBlockEntity$Inventory is missing setStackInSlot(int, ItemStack)");
        }
        checks += 4;
        return checks;
    }

    private static int verifyCompiledMixin(String classesDir) throws IOException {
        int checks = 0;
        ClassNode mixin = readClassNode(MIXIN, classesDir);
        AnnotationNode mixinAnnotation = findAnnotation(mixin.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
        if (mixinAnnotation == null) {
            mixinAnnotation = findAnnotation(mixin.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
        }
        if (mixinAnnotation == null) {
            throw new AssertionError("BakeDataMixin is missing @Mixin");
        }
        Object priority = annotationValue(mixinAnnotation, "priority", 1000);
        Object remap = annotationValue(mixinAnnotation, "remap", Boolean.TRUE);
        if (!(priority instanceof Integer integer) || integer != 500) {
            throw new AssertionError("@Mixin priority must be 500, was " + priority);
        }
        if (!Boolean.FALSE.equals(remap)) {
            throw new AssertionError("@Mixin remap must be false, was " + remap);
        }
        checks += 2;

        MethodNode processFood = findMethod(mixin, "processFood",
                "(Lorg/forsteri/ratatouille/content/oven/OvenBlockEntity;)V");
        if (processFood == null) {
            throw new AssertionError("BakeDataMixin is missing " + PROCESS_FOOD);
        }
        AnnotationNode overwrite = findAnnotation(processFood.visibleAnnotations,
                "Lorg/spongepowered/asm/mixin/Overwrite;");
        if (overwrite == null) {
            overwrite = findAnnotation(processFood.invisibleAnnotations,
                    "Lorg/spongepowered/asm/mixin/Overwrite;");
        }
        if (overwrite == null) {
            throw new AssertionError("processFood is missing @Overwrite");
        }
        checks++;

        AbstractInsnNode setStack = findSetStackInSlot(processFood);
        if (setStack == null) {
            throw new AssertionError("processFood does not invoke Inventory.setStackInSlot");
        }
        if (processFood.localVariables == null) {
            throw new AssertionError("processFood is missing LocalVariableTable");
        }
        List<LocalVariableNode> handlers = new ArrayList<>();
        for (LocalVariableNode local : processFood.localVariables) {
            if (IITEM_HANDLER_DESC.equals(local.desc)) {
                handlers.add(local);
            }
        }
        if (handlers.size() != 1) {
            throw new AssertionError("processFood must have exactly one IItemHandler local, found " + handlers.size());
        }
        LocalVariableNode handler = handlers.get(0);
        int start = processFood.instructions.indexOf(handler.start);
        int end = processFood.instructions.indexOf(handler.end);
        int insnIndex = processFood.instructions.indexOf(setStack);
        if (start < 0 || end < 0 || insnIndex < 0 || insnIndex < start || insnIndex >= end) {
            throw new AssertionError("IItemHandler local [" + start + ", " + end + ") does not cover setStackInSlot at "
                    + insnIndex);
        }
        checks += 2;
        return checks;
    }

    private static AbstractInsnNode findSetStackInSlot(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && insn instanceof MethodInsnNode call
                    && INVENTORY.equals(call.owner)
                    && "setStackInSlot".equals(call.name)
                    && SET_STACK_IN_SLOT.equals(call.desc)) {
                return insn;
            }
        }
        return null;
    }

    private static MethodNode findMethod(ClassNode node, String name, String descriptor) {
        if (node.methods == null) {
            return null;
        }
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && descriptor.equals(method.desc)) {
                return method;
            }
        }
        return null;
    }

    private static void expectMethod(ClassNode node, String name, String descriptor) {
        if (findMethod(node, name, descriptor) == null) {
            throw new AssertionError(node.name + " is missing expected member " + name + descriptor);
        }
    }

    private static void expectField(ClassNode node, String name) {
        if (node.fields == null) {
            throw new AssertionError(node.name + " has no fields");
        }
        for (FieldNode field : node.fields) {
            if (name.equals(field.name)) {
                return;
            }
        }
        throw new AssertionError(node.name + " is missing expected field " + name);
    }

    private static void expectPublicIntField(ClassNode node, String name) {
        if (node.fields == null) {
            throw new AssertionError(node.name + " has no fields");
        }
        for (FieldNode field : node.fields) {
            if (name.equals(field.name)) {
                if ((field.access & Opcodes.ACC_PUBLIC) == 0 || !"I".equals(field.desc)) {
                    throw new AssertionError(node.name + "." + name + " must be a public int");
                }
                return;
            }
        }
        throw new AssertionError(node.name + " is missing expected field " + name);
    }

    private static boolean implementsInterface(ClassNode node, String internalName) throws IOException {
        ClassNode current = node;
        while (current != null) {
            if (current.interfaces != null && current.interfaces.contains(internalName)) {
                return true;
            }
            if (current.superName == null || "java/lang/Object".equals(current.superName)) {
                return false;
            }
            current = readClassNode(current.superName, null);
        }
        return false;
    }

    private static boolean hasMethodInHierarchy(ClassNode node, String name, String descriptor) throws IOException {
        ClassNode current = node;
        while (current != null) {
            if (findMethod(current, name, descriptor) != null) {
                return true;
            }
            if (current.superName == null || "java/lang/Object".equals(current.superName)) {
                return false;
            }
            current = readClassNode(current.superName, null);
        }
        return false;
    }

    private static AnnotationNode findAnnotation(List<AnnotationNode> annotations, String descriptor) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (descriptor.equals(annotation.desc)) {
                return annotation;
            }
        }
        return null;
    }

    private static Object annotationValue(AnnotationNode annotation, String key, Object defaultValue) {
        if (annotation.values == null) {
            return defaultValue;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) {
                return annotation.values.get(i + 1);
            }
        }
        return defaultValue;
    }

    private static ClassNode readClassNode(String internalName, String classesDir) throws IOException {
        ClassNode node = new ClassNode();
        new ClassReader(loadClassBytes(internalName, classesDir)).accept(node, 0);
        return node;
    }

    private static byte[] loadClassBytes(String internalName, String classesDir) throws IOException {
        if (classesDir != null && !classesDir.isBlank()) {
            Path path = Path.of(classesDir, internalName.replace('/', '\\') + ".class");
            if (!Files.isRegularFile(path)) {
                path = Path.of(classesDir, internalName + ".class");
            }
            if (Files.isRegularFile(path)) {
                return Files.readAllBytes(path);
            }
        }
        String resource = internalName + ".class";
        try (InputStream stream = BakeDataMixinContractTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new AssertionError("Missing class on test classpath: " + internalName);
            }
            return stream.readAllBytes();
        }
    }
}
