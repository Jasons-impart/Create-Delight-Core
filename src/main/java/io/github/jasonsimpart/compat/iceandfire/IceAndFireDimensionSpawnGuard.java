package io.github.jasonsimpart.compat.iceandfire;

import com.google.gson.JsonElement;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.mojang.serialization.JsonOps;
import io.github.jasonsimpart.Config;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Dimension and spawn-type veto for Ice and Fire dread, siren, and sea serpent.
 * Pack datapack retargets IAF biome tags for worldgen placement.
 */
public final class IceAndFireDimensionSpawnGuard {
    private static final ResourceLocation GATEWAYS_GATEWAY_COMPONENT =
            ResourceLocation.fromNamespaceAndPath(ModIds.GATEWAYS, "gateway");
    private static final String ETERNAL_COLD_GATE_ID =
            ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "the_gate_of_eternal_cold").toString();
    private static final ResourceLocation MARS_DIMENSION =
            ResourceLocation.fromNamespaceAndPath("northstar", "mars");
    private static final ResourceKey<Level> MARS = ResourceKey.create(
            Registries.DIMENSION, MARS_DIMENSION);
    private static final ResourceKey<Level> ENCELADUS = ResourceKey.create(
            Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "enceladus_dimension"));
    private static final Set<MobSpawnType> RESTRICTED_SPAWN_TYPES = EnumSet.of(
            MobSpawnType.NATURAL,
            MobSpawnType.CHUNK_GENERATION,
            MobSpawnType.STRUCTURE,
            MobSpawnType.PATROL,
            MobSpawnType.JOCKEY,
            MobSpawnType.REINFORCEMENT,
            MobSpawnType.SPAWNER,
            MobSpawnType.TRIAL_SPAWNER
    );

    private IceAndFireDimensionSpawnGuard() {
    }

    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!Config.ENABLE_ICEANDFIRE_DIMENSION_SPAWN_GUARD.get()
                || !RESTRICTED_SPAWN_TYPES.contains(event.getSpawnType())
                || isAllowedInDimension(event.getEntity(), event.getLevel().getLevel().dimension())) {
            return;
        }

        event.setCanceled(true);
        event.setSpawnCancelled(true);
    }

    public static boolean canPlaceWorldgenEntity(ServerLevelAccessor level, Entity entity) {
        return !Config.ENABLE_ICEANDFIRE_DIMENSION_SPAWN_GUARD.get()
                || isAllowedInDimension(entity, level.getLevel().dimension());
    }

    public static boolean shouldBlockGatePearlUse(Level level, ItemStack stack) {
        if (level == null) {
            return false;
        }
        return Config.ENABLE_ICEANDFIRE_DIMENSION_SPAWN_GUARD.get()
                && isEternalColdGatePearl(stack)
                && !level.dimension().location().equals(MARS_DIMENSION);
    }

    public static boolean shouldShowMarsOnlyTooltip(ItemStack stack) {
        return Config.ENABLE_ICEANDFIRE_DIMENSION_SPAWN_GUARD.get()
                && isEternalColdGatePearl(stack);
    }

    public static boolean isEternalColdGatePearl(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(GATEWAYS_GATEWAY_COMPONENT);
        if (type == null) {
            return false;
        }
        return encodeComponent(type, stack)
                .map(element -> element.isJsonPrimitive() && ETERNAL_COLD_GATE_ID.equals(element.getAsString()))
                .orElse(false);
    }

    private static <T> Optional<JsonElement> encodeComponent(DataComponentType<T> type, ItemStack stack) {
        T value = stack.get(type);
        if (value == null) {
            return Optional.empty();
        }
        return type.codec().encodeStart(JsonOps.INSTANCE, value).result();
    }

    private static boolean isAllowedInDimension(Entity entity, ResourceKey<Level> dimension) {
        EntityType<?> type = entity.getType();
        if (isDread(type)) {
            return !OptionalMods.isLoaded(ModIds.NORTHSTAR) || dimension.equals(MARS);
        }
        if (isSirenOrSeaSerpent(type)) {
            return dimension.equals(ENCELADUS);
        }
        return true;
    }

    private static boolean isDread(EntityType<?> type) {
        // DreadQueenEntity exists in Ice and Fire CE but is not registered on IafEntities.
        return type == IafEntities.DREAD_BEAST.get()
                || type == IafEntities.DREAD_GHOUL.get()
                || type == IafEntities.DREAD_HORSE.get()
                || type == IafEntities.DREAD_KNIGHT.get()
                || type == IafEntities.DREAD_LICH.get()
                || type == IafEntities.DREAD_SCUTTLER.get()
                || type == IafEntities.DREAD_THRALL.get();
    }

    private static boolean isSirenOrSeaSerpent(EntityType<?> type) {
        return type == IafEntities.SIREN.get() || type == IafEntities.SEA_SERPENT.get();
    }
}
