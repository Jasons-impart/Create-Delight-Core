package io.github.jasonsimpart.compat.improvedmobs;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Shared by the server drop handler and client acquisition hints; no IM class loading. */
public final class DifficultyLootRules {
    public record Rule(ResourceLocation entity, ResourceLocation item, int difficulty, double chance) {}

    public static final List<Rule> RULES = List.of(
            new Rule(ResourceLocation.parse("iceandfire:cockatrice"),
                    ResourceLocation.parse("iceandfire:cockatrice_eye"), 100, .5),
            new Rule(ResourceLocation.parse("iceandfire:dread_lich"),
                    ResourceLocation.parse("iceandfire:dragonsteel_ice_ingot"), 150, .1),
            new Rule(ResourceLocation.parse("iceandfire:dread_knight"),
                    ResourceLocation.parse("iceandfire:dragonsteel_ice_ingot"), 150, .1),
            new Rule(ResourceLocation.parse("iceandfire:dread_thrall"),
                    ResourceLocation.parse("iceandfire:dragonsteel_ice_ingot"), 150, .05),
            new Rule(ResourceLocation.parse("iceandfire:dread_ghoul"),
                    ResourceLocation.parse("iceandfire:dragonsteel_ice_ingot"), 150, .05),
            new Rule(ResourceLocation.parse("minecraft:wither_skeleton"),
                    ResourceLocation.parse("art_of_forging:fragment_of_eden"), 100, .1),
            new Rule(ResourceLocation.parse("minecraft:wither"),
                    ResourceLocation.parse("art_of_forging:sigil_of_eden"), 100, .25));

    private DifficultyLootRules() {}
}
