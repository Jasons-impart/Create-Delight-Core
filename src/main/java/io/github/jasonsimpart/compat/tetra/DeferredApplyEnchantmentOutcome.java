package io.github.jasonsimpart.compat.tetra;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;
import org.slf4j.Logger;
import se.mickelus.tetra.aspect.TetraEnchantmentHelper;
import se.mickelus.tetra.craftingeffect.StackMode;
import se.mickelus.tetra.craftingeffect.outcome.CraftingEffectOutcome;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Parse-time safe replacement for Tetra's ApplyEnchantmentOutcome.
 * Tetra 6.13.0's deserializer resolves Enchantment keys while the initial datapack reload runs,
 * when CommonHooks.resolveLookup(Registries.ENCHANTMENT) is still null. This outcome stores the
 * enchantment IDs and resolves them from level.registryAccess() only when apply(...) is called.
 */
public final class DeferredApplyEnchantmentOutcome implements CraftingEffectOutcome {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<ResourceLocation, Integer> enchantments;
    private final boolean force;
    private final StackMode stacking;

    public DeferredApplyEnchantmentOutcome() {
        this(new HashMap<>(), false, StackMode.max);
    }

    public DeferredApplyEnchantmentOutcome(Map<ResourceLocation, Integer> enchantments, boolean force, StackMode stacking) {
        this.enchantments = new HashMap<>(enchantments == null ? Map.of() : enchantments);
        this.force = force;
        this.stacking = stacking == null ? StackMode.max : stacking;
    }

    public static DeferredApplyEnchantmentOutcome fromJson(JsonObject object) {
        Map<ResourceLocation, Integer> enchantments = new HashMap<>();
        JsonElement enchantmentsElement = object.get("enchantments");
        if (enchantmentsElement != null && enchantmentsElement.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : enchantmentsElement.getAsJsonObject().entrySet()) {
                ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
                if (id == null || entry.getValue() == null) {
                    continue;
                }
                try {
                    enchantments.put(id, entry.getValue().getAsInt());
                } catch (RuntimeException ignored) {
                    // Ignore malformed enchantment level entries rather than failing the whole datapack.
                }
            }
        }
        boolean force = false;
        JsonElement forceElement = object.get("force");
        if (forceElement != null && forceElement.isJsonPrimitive()) {
            try {
                force = forceElement.getAsBoolean();
            } catch (RuntimeException ignored) {
                force = false;
            }
        }
        StackMode stacking = StackMode.max;
        JsonElement stackingElement = object.get("stacking");
        if (stackingElement != null && stackingElement.isJsonPrimitive()) {
            JsonPrimitive primitive = stackingElement.getAsJsonPrimitive();
            if (primitive.isString()) {
                try {
                    stacking = StackMode.valueOf(primitive.getAsString());
                } catch (IllegalArgumentException ignored) {
                    stacking = StackMode.max;
                }
            }
        }
        return new DeferredApplyEnchantmentOutcome(enchantments, force, stacking);
    }

    public Map<ResourceLocation, Integer> getEnchantments() {
        return enchantments;
    }

    public boolean isForce() {
        return force;
    }

    public StackMode getStacking() {
        return stacking;
    }

    @Override
    public boolean apply(ResourceLocation[] relocations, ItemStack stack, String slot, boolean isReplacing, Player player,
                         ItemStack[] items, Map<ItemAbility, Integer> tools, Level level, UpgradeSchematic schematic,
                         BlockPos pos, BlockState state, boolean flag, ItemStack[] outputs, float value) {
        if (level == null) {
            LOGGER.warn("Skipping deferred apply_enchantments outcome: level/registry access unavailable");
            return false;
        }
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        RegistryAccess registryAccess = level.registryAccess();
        if (registryAccess == null) {
            LOGGER.warn("Skipping deferred apply_enchantments outcome: registry access unavailable");
            return false;
        }
        Optional<HolderLookup.RegistryLookup<Enchantment>> lookup = registryAccess.lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) {
            LOGGER.warn("Skipping deferred apply_enchantments outcome: enchantment registry lookup unavailable");
            return false;
        }
        HolderLookup.RegistryLookup<Enchantment> enchantmentLookup = lookup.get();

        Item item = stack.getItem();
        if (item instanceof IModularItem modular) {
            ItemModule module = modular.getModuleFromSlot(stack, slot);
            if (module instanceof ItemModuleMajor major) {
                AtomicBoolean result = new AtomicBoolean(false);
                for (Map.Entry<ResourceLocation, Integer> entry : enchantments.entrySet()) {
                    int enchantmentLevel = entry.getValue();
                    ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, entry.getKey());
                    Optional<Holder.Reference<Enchantment>> holderOptional = enchantmentLookup.get(key);
                    if (holderOptional.isEmpty()) {
                        LOGGER.warn("Skipping unknown enchantment {} in deferred apply_enchantments outcome", entry.getKey());
                        continue;
                    }
                    Holder<Enchantment> enchantment = holderOptional.get();
                    if (acceptsEnchantment(stack, major, EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet(), enchantment, enchantmentLevel)) {
                        if (stacksEnchantment(stack, major, enchantment, enchantmentLevel)) {
                            int existingLevel = getModuleEnchantmentLevel(stack, major, enchantment);
                            TetraEnchantmentHelper.applyEnchantment(stack, slot, enchantment, stacking.evaluate(existingLevel, enchantmentLevel));
                        } else {
                            TetraEnchantmentHelper.applyEnchantment(stack, slot, enchantment, enchantmentLevel);
                        }
                        result.set(true);
                    }
                }
                return result.get();
            }
        }
        return false;
    }

    private boolean stacksEnchantment(ItemStack stack, ItemModuleMajor major, Holder<Enchantment> enchantment, int level) {
        int existingLevel = getModuleEnchantmentLevel(stack, major, enchantment);
        return existingLevel > 0
                && level >= existingLevel
                && existingLevel < enchantment.value().getMaxLevel();
    }

    private boolean acceptsEnchantment(ItemStack stack, ItemModuleMajor major,
                                       java.util.Collection<Holder<Enchantment>> currentEnchantments,
                                       Holder<Enchantment> enchantment, int level) {
        return (major.acceptsEnchantment(stack, enchantment, false) || force)
                && (stacksEnchantment(stack, major, enchantment, level)
                || EnchantmentHelper.isEnchantmentCompatible(currentEnchantments, enchantment));
    }

    private int getModuleEnchantmentLevel(ItemStack stack, ItemModuleMajor major, Holder<Enchantment> enchantment) {
        return TetraEnchantmentHelper.getEnchantmentKey(enchantment)
                .map(ResourceLocation::toString)
                .map(major.getEnchantmentsPrimitive(stack)::get)
                .orElse(0);
    }
}
