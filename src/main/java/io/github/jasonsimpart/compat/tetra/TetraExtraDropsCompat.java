package io.github.jasonsimpart.compat.tetra;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/** Pack-specific Tetra beheading / nano_fused drops, loaded only when Tetra is present. */
public final class TetraExtraDropsCompat {
    public record DropRule(ResourceLocation entity, ResourceLocation item) {}

    public static final List<DropRule> BEHEADING_DROPS = List.of(
            drop("iceandfire:hippogryph", "iceandfire:hippogryph_skull"),
            drop("iceandfire:cockatrice", "iceandfire:cockatrice_skull"),
            drop("iceandfire:cyclops", "iceandfire:cyclops_skull"),
            drop("iceandfire:stymphalian_bird", "iceandfire:stymphalian_skull"),
            drop("iceandfire:troll", "iceandfire:troll_skull"),
            drop("iceandfire:amphithere", "iceandfire:amphithere_skull"),
            drop("iceandfire:sea_serpent", "iceandfire:seaserpent_skull"),
            drop("iceandfire:hydra", "iceandfire:hydra_skull"),
            drop("minecraft:enderman", "supplementaries:enderman_head"),
            drop("neapolitan:chimpanzee", "neapolitan:chimpanzee_head"));

    public static final List<DropRule> NANO_FUSED_DROPS = List.of(
            drop("alexscavesup:teletor", "art_of_forging:nano_insectoid"),
            drop("alexscavesup:magnetron", "art_of_forging:nano_insectoid"),
            drop("alexscavesup:boundroid", "art_of_forging:nano_insectoid"),
            drop("alexscavesup:ferrouslime", "art_of_forging:nano_insectoid"),
            drop("alexscavesup:notor", "art_of_forging:nano_insectoid"),
            drop("minecraft:wither_skeleton", "art_of_forging:shards_of_malice"),
            drop("iceandfire:dread_beast", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_ghoul", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_horse", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_knight", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_lich", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_lich_skull", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_scuttler", "createdelightcore:dread_heart"),
            drop("iceandfire:dread_thrall", "createdelightcore:dread_heart"));

    private TetraExtraDropsCompat() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(TetraExtraDropsCompat::onLivingDrops);
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        if (!event.getEntity().level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IModularItem item)) return;
        ResourceLocation entityId = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType());
        if (entityId == null) return;
        int beheading = item.getEffectLevel(stack, ItemEffect.get("art_of_forging:beheading"));
        if (beheading > 0) rollDrops(event, player, entityId, BEHEADING_DROPS, beheading);
        int nanoFused = item.getEffectLevel(stack, ItemEffect.get("art_of_forging:nano_fused"));
        if (nanoFused > 0) rollDrops(event, player, entityId, NANO_FUSED_DROPS, nanoFused);
    }

    private static void rollDrops(LivingDropsEvent event, ServerPlayer player, ResourceLocation entityId,
                                  List<DropRule> rules, int level) {
        for (DropRule rule : selectDrops(rules, entityId, level, player.getRandom()::nextDouble)) {
            BuiltInRegistries.ITEM.getOptional(rule.item()).ifPresent(value -> {
                var entity = event.getEntity();
                event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                        new ItemStack(value)));
            });
        }
    }

    /** Rules in a table that target the given entity ID. */
    public static List<DropRule> lookup(List<DropRule> rules, ResourceLocation entityId) {
        List<DropRule> matches = new ArrayList<>();
        for (DropRule rule : rules) {
            if (rule.entity().equals(entityId)) matches.add(rule);
        }
        return matches;
    }

    /** Whether a single drop roll passes at the given effect level. */
    static boolean rollPasses(int level, double roll) {
        return roll < level / 100.0;
    }

    /** Pure lookup-and-roll result used by the event handler; one roll per matching rule. */
    public static List<DropRule> selectDrops(List<DropRule> rules, ResourceLocation entityId, int level,
                                             DoubleSupplier random) {
        List<DropRule> selected = new ArrayList<>();
        for (DropRule rule : lookup(rules, entityId)) {
            if (rollPasses(level, random.getAsDouble())) selected.add(rule);
        }
        return selected;
    }

    private static DropRule drop(String entity, String item) {
        return new DropRule(ResourceLocation.parse(entity), ResourceLocation.parse(item));
    }
}
