package io.github.jasonsimpart.compat.tetra;

import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;

/**
 * Plain Java checks for Tetra beheading / nano_fused lookup and roll helpers.
 * Does not start Minecraft or touch Tetra classes.
 */
public final class TetraExtraDropsCompatTest {
    private TetraExtraDropsCompatTest() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        tableShape();
        lookups();
        duplicateAndDisjointness();
        rollHelpers();
        deterministicRolls();
        System.out.println("Tetra extra drops compat: 5 scenarios passed");
    }

    private static void tableShape() {
        equal(10, TetraExtraDropsCompat.BEHEADING_DROPS.size(), "beheading table size");
        equal(14, TetraExtraDropsCompat.NANO_FUSED_DROPS.size(), "nano_fused table size");
    }

    private static void lookups() {
        expectSingle(TetraExtraDropsCompat.BEHEADING_DROPS, "iceandfire:hippogryph", "iceandfire:hippogryph_skull");
        expectSingle(TetraExtraDropsCompat.BEHEADING_DROPS, "minecraft:enderman", "supplementaries:enderman_head");
        expectSingle(TetraExtraDropsCompat.BEHEADING_DROPS, "neapolitan:chimpanzee", "neapolitan:chimpanzee_head");
        expectSingle(TetraExtraDropsCompat.NANO_FUSED_DROPS, "alexscavesup:teletor", "art_of_forging:nano_insectoid");
        expectSingle(TetraExtraDropsCompat.NANO_FUSED_DROPS, "minecraft:wither_skeleton", "art_of_forging:shards_of_malice");
        expectSingle(TetraExtraDropsCompat.NANO_FUSED_DROPS, "iceandfire:dread_thrall", "createdelightcore:dread_heart");
        ResourceLocation unmapped = ResourceLocation.parse("minecraft:zombie");
        if (!TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.BEHEADING_DROPS, unmapped).isEmpty()) {
            throw new AssertionError("unmapped entity must not resolve in beheading table");
        }
        if (!TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.NANO_FUSED_DROPS, unmapped).isEmpty()) {
            throw new AssertionError("unmapped entity must not resolve in nano_fused table");
        }
    }

    private static void duplicateAndDisjointness() {
        Set<String> beheading = uniqueEntities(TetraExtraDropsCompat.BEHEADING_DROPS, "beheading");
        Set<String> nanoFused = uniqueEntities(TetraExtraDropsCompat.NANO_FUSED_DROPS, "nano_fused");
        for (String entity : beheading) {
            if (nanoFused.contains(entity)) {
                throw new AssertionError("entity appears in both extra drop tables: " + entity);
            }
        }
    }

    private static void rollHelpers() {
        if (TetraExtraDropsCompat.rollPasses(0, 0.0)) {
            throw new AssertionError("level 0 must never pass a roll");
        }
        if (!TetraExtraDropsCompat.rollPasses(50, 0.49)) {
            throw new AssertionError("50% level should pass 0.49");
        }
        if (TetraExtraDropsCompat.rollPasses(50, 0.50)) {
            throw new AssertionError("50% level must reject the exact 0.50 boundary");
        }
        if (!TetraExtraDropsCompat.rollPasses(100, 0.999)) {
            throw new AssertionError("100% level should pass any nextDouble value");
        }
    }

    private static void deterministicRolls() {
        ResourceLocation hydra = ResourceLocation.parse("iceandfire:hydra");
        if (!TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.BEHEADING_DROPS, hydra, 0, () -> 0.0).isEmpty()) {
            throw new AssertionError("level 0 must add no drop");
        }
        var hydraDrop = TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.BEHEADING_DROPS, hydra, 100, () -> 0.0);
        expectRule(hydraDrop, "iceandfire:hydra_skull", "passing beheading roll");
        ResourceLocation lich = ResourceLocation.parse("iceandfire:dread_lich");
        var lichDrop = TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.NANO_FUSED_DROPS, lich, 50, () -> 0.49);
        expectRule(lichDrop, "createdelightcore:dread_heart", "passing nano_fused roll");
        if (!TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.NANO_FUSED_DROPS, lich, 50, () -> 0.50).isEmpty()) {
            throw new AssertionError("failing boundary roll must add no drop");
        }
        if (!TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.BEHEADING_DROPS,
                ResourceLocation.parse("minecraft:zombie"), 100, () -> 0.0).isEmpty()) {
            throw new AssertionError("unmapped entity must select no drop");
        }
        // One roll is consumed per matching rule; selectDrops must preserve rule order.
        List<TetraExtraDropsCompat.DropRule> rules = List.of(
                new TetraExtraDropsCompat.DropRule(hydra, ResourceLocation.parse("minecraft:iron_ingot")),
                new TetraExtraDropsCompat.DropRule(hydra, ResourceLocation.parse("minecraft:gold_ingot")));
        double[] sequence = {0.1, 0.9};
        int[] calls = {0};
        DoubleSupplier random = () -> sequence[calls[0]++];
        var selected = TetraExtraDropsCompat.selectDrops(rules, hydra, 50, random);
        equal(1, selected.size(), "one passing rule selected from duplicate entity matches");
        equalString("minecraft:iron_ingot", selected.getFirst().item().toString(), "first rule selected by first roll");
        equal(2, calls[0], "one roll consumed per matching rule");
    }

    private static Set<String> uniqueEntities(List<TetraExtraDropsCompat.DropRule> rules, String table) {
        Set<String> entities = new HashSet<>();
        for (var rule : rules) {
            if (!entities.add(rule.entity().toString())) {
                throw new AssertionError("duplicate entity in " + table + " table: " + rule.entity());
            }
        }
        return entities;
    }

    private static void expectSingle(List<TetraExtraDropsCompat.DropRule> rules, String entity, String item) {
        var matches = TetraExtraDropsCompat.lookup(rules, ResourceLocation.parse(entity));
        expectRule(matches, item, entity + " lookup");
    }

    private static void expectRule(List<TetraExtraDropsCompat.DropRule> rules, String item, String message) {
        if (rules.size() != 1 || !rules.getFirst().item().toString().equals(item)) {
            throw new AssertionError(message + " expected " + item + " but was " + rules);
        }
    }

    private static void equal(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equalString(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
