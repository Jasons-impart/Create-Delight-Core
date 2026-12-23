package io.github.jasonsimpart.createdelightcore.compat.jei;

import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.EmptyingSignature;
import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.Entry;
import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.FillingSignature;
import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.FluidKey;
import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.ItemKey;
import io.github.jasonsimpart.createdelightcore.compat.jei.CreateFluidJeiDeduplicator.OutputKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Pure JVM tests for Create JEI virtual draining/filling deduplication. */
public final class CreateFluidJeiDeduplicatorTest {
    public static void main(String[] args) {
        testVirtualIdClassification();
        testEmptyingDeduplicationKeepsRealAndDistinctVirtual();
        testFillingDeduplicationWithTagsAndQualityNbt();
        testNormalizeTag();
        System.out.println("CreateFluidJeiDeduplicator tests: 4 groups passed");
    }

    private static void testVirtualIdClassification() {
        check(CreateFluidJeiDeduplicator.isVirtualEmptyingId(rl("create:empty_collectorsreap_limeade_of_create_central_kitchen_limeade")),
                "Create generated empty_*_of_* should be classified as virtual");
        check(!CreateFluidJeiDeduplicator.isVirtualEmptyingId(rl("createdelight:emptying/limeade")),
                "Datapack emptying recipe should not be virtual");
        check(!CreateFluidJeiDeduplicator.isVirtualEmptyingId(rl("create:potions")),
                "Create potions recipe must not be treated as generic virtual empty recipe");
        check(!CreateFluidJeiDeduplicator.isVirtualEmptyingId(rl("create:empty_something_without_sep")),
                "Missing _of_ separator should not match virtual emptying");

        check(CreateFluidJeiDeduplicator.isVirtualFillingId(rl("create:fill_minecraft_glass_bottle_with_create_central_kitchen_limeade")),
                "Create generated fill_*_with_* should be classified as virtual");
        check(!CreateFluidJeiDeduplicator.isVirtualFillingId(rl("createdelight:filling/limeade")),
                "Datapack filling recipe should not be virtual");
        check(!CreateFluidJeiDeduplicator.isVirtualFillingId(rl("create:potions")),
                "Create potions recipe must not be treated as generic virtual fill recipe");
        check(!CreateFluidJeiDeduplicator.isVirtualFillingId(null), "Null ID must return false");
    }

    private static void testEmptyingDeduplicationKeepsRealAndDistinctVirtual() {
        int full = Float.floatToIntBits(1.0f);
        int half = Float.floatToIntBits(0.5f);
        var limeadeSig = new EmptyingSignature(
                new ItemKey("collectorsreap:limeade", ""),
                List.of(new FluidKey("create_central_kitchen:limeade", 250, "")),
                List.of(new OutputKey("minecraft:glass_bottle", 1, "", full))
        );
        var limeadeQualitySig = new EmptyingSignature(
                new ItemKey("collectorsreap:limeade", "{quality_food:{quality:2}}"),
                List.of(new FluidKey("create_central_kitchen:limeade", 250, "{quality_food:{quality:2}}")),
                List.of(new OutputKey("minecraft:glass_bottle", 1, "", full))
        );
        var limeadeDiffChanceSig = new EmptyingSignature(
                new ItemKey("collectorsreap:limeade", ""),
                List.of(new FluidKey("create_central_kitchen:limeade", 250, "")),
                List.of(new OutputKey("minecraft:glass_bottle", 1, "", half))
        );
        var vinegarVirtualSig = new EmptyingSignature(
                new ItemKey("northeast_china_delight:vinegar", ""),
                List.of(new FluidKey("createdelight:vinegar", 250, "")),
                List.of(new OutputKey("minecraft:glass_bottle", 1, "", full))
        );

        var hidden = CreateFluidJeiDeduplicator.selectDuplicates(List.of(
                new Entry<>("real_limeade", false, List.of(limeadeSig)),
                new Entry<>("virtual_limeade_dup", true, List.of(limeadeSig)),
                new Entry<>("virtual_limeade_quality", true, List.of(limeadeQualitySig)),
                new Entry<>("virtual_limeade_half_chance", true, List.of(limeadeDiffChanceSig)),
                new Entry<>("virtual_vinegar_no_real", true, List.of(vinegarVirtualSig)),
                new Entry<>("real_limeade_dup", false, List.of(limeadeSig))
        ));

        check(hidden.equals(List.of("virtual_limeade_dup")),
                "Only exact matching virtual emptying entry should be hidden, got: " + hidden);
    }

    private static void testFillingDeduplicationWithTagsAndQualityNbt() {
        int full = Float.floatToIntBits(1.0f);
        var bottleA = new FillingSignature(
                new ItemKey("minecraft:glass_bottle", ""),
                new FluidKey("createdelight:spring_soda", 250, ""),
                List.of(new OutputKey("cosmopolitan:spring_soda", 1, "", full))
        );
        var bottleB = new FillingSignature(
                new ItemKey("minecraft:glass_bottle", ""),
                new FluidKey("createdelight:flowing_spring_soda", 250, ""),
                List.of(new OutputKey("cosmopolitan:spring_soda", 1, "", full))
        );
        var differentAmount = new FillingSignature(
                new ItemKey("minecraft:glass_bottle", ""),
                new FluidKey("createdelight:spring_soda", 1000, ""),
                List.of(new OutputKey("cosmopolitan:spring_soda", 1, "", full))
        );

        var hidden = CreateFluidJeiDeduplicator.selectDuplicates(List.of(
                new Entry<>("real_tag_fill", false, List.of(bottleA, bottleB)),
                new Entry<>("virtual_fill_match", true, List.of(bottleA)),
                new Entry<>("virtual_fill_partial_match", true, List.of(bottleA, differentAmount)),
                new Entry<>("virtual_fill_1000mb", true, List.of(differentAmount))
        ));

        check(hidden.equals(List.of("virtual_fill_match")),
                "Only virtual filling entry fully covered by real signatures should be hidden, got: " + hidden);

        var emptyResult = CreateFluidJeiDeduplicator.selectDuplicates(List.of(
                new Entry<>("only_virtual", true, List.of(bottleA))
        ));
        check(emptyResult.isEmpty(), "When no real recipes exist, nothing may be hidden");
    }

    private static void testNormalizeTag() {
        check("".equals(CreateFluidJeiDeduplicator.normalizeTag(null)), "Null tag normalizes to empty string");
        check("".equals(CreateFluidJeiDeduplicator.normalizeTag(new CompoundTag())), "Empty tag normalizes to empty string");
        CompoundTag tag = new CompoundTag();
        tag.putInt("quality", 2);
        check(!CreateFluidJeiDeduplicator.normalizeTag(tag).isEmpty(), "Non-empty tag stays non-empty");
    }

    private static ResourceLocation rl(String value) {
        return ResourceLocation.tryParse(value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
