package io.github.jasonsimpart.content.configuration;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.ResourceLocationException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ConfigurationModuleManager {
    public static final String TAG_MODE = "Mode";
    public static final String TAG_TARGET = "Target";
    public static final String TAG_CHARGE = "Charge";
    public static final String TAG_CHARGE_COST = "ChargeCost";
    public static final String TAG_AVAILABLE_MODES = "AvailableModes";
    private static final String LEGACY_TAG_EXTRA_INGREDIENTS = "ExtraIngredients";
    public static final String TAG_MAX_CHARGE = "MaxCharge";
    public static final String TAG_TIER = "Tier";
    public static final String TAG_DATA_VERSION = "DataVersion";
    public static final int DATA_VERSION = 1;

    private static final Gson GSON = new Gson();
    private static final Comparator<ConfigurationMode> MODE_ORDER = Comparator
            .comparingInt(ConfigurationMode::sortIndex)
            .thenComparing(mode -> mode.id().toString());

    private static volatile Map<ResourceLocation, ConfigurationModuleDefinition> definitions = Map.of();
    private static volatile List<ConfigurationMode> modes = List.of();

    public static final SimpleJsonResourceReloadListener MODULE_RELOAD_LISTENER = new ModuleReloadListener();
    public static final SimpleJsonResourceReloadListener MODE_RELOAD_LISTENER = new ModeReloadListener();

    private ConfigurationModuleManager() {
    }

    public static Optional<ConfigurationModuleDefinition> getDefinition(ItemStack stack) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return itemId == null ? Optional.empty() : Optional.ofNullable(definitions.get(itemId));
    }

    public static List<ConfigurationMode> getAvailableModes(ItemStack stack) {
        ResourceLocation moduleId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (moduleId == null) {
            return List.of();
        }
        int tier = getTier(stack);
        return modes.stream()
                .filter(mode -> mode.module().equals(moduleId) && mode.requiredTier() <= tier)
                .toList();
    }

    public static Optional<ConfigurationMode> getSelectedMode(ItemStack stack) {
        List<ConfigurationMode> available = getAvailableModes(stack);
        if (available.isEmpty()) {
            updateTag(stack, tag -> tag.remove(TAG_AVAILABLE_MODES));
            return Optional.empty();
        }
        ResourceLocation selectedId = readResourceLocation(stack, TAG_MODE);
        return available.stream().filter(mode -> mode.id().equals(selectedId)).findFirst();
    }

    public static Optional<ConfigurationMode> ensureSelectedMode(ItemStack stack) {
        Optional<ConfigurationMode> selected = getSelectedMode(stack);
        if (selected.isPresent()) {
            writeSnapshot(stack, selected.get());
            return selected;
        }
        List<ConfigurationMode> available = getAvailableModes(stack);
        if (available.isEmpty()) {
            return Optional.empty();
        }
        Optional<ConfigurationModuleDefinition> definition = getDefinition(stack);
        if (definition.isPresent()) {
            ConfigurationModuleDefinition value = definition.get();
            Optional<ConfigurationMode> preferred = findMode(available, value.defaultMode())
                    .or(() -> findMode(available, value.fallbackMode()));
            if (preferred.isPresent()) {
                writeSnapshot(stack, preferred.get());
                return preferred;
            }
        }
        ConfigurationMode first = available.get(0);
        writeSnapshot(stack, first);
        return Optional.of(first);
    }

    public static Optional<ConfigurationMode> cycle(ItemStack stack, int direction) {
        List<ConfigurationMode> available = getAvailableModes(stack);
        if (available.isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation selectedId = readResourceLocation(stack, TAG_MODE);
        int current = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).id().equals(selectedId)) {
                current = i;
                break;
            }
        }
        int next;
        if (current < 0) {
            next = direction < 0 ? available.size() - 1 : 0;
        } else {
            next = Math.floorMod(current + Integer.signum(direction), available.size());
        }
        ConfigurationMode mode = available.get(next);
        writeSnapshot(stack, mode);
        return Optional.of(mode);
    }

    public static Optional<ConfigurationMode> select(ItemStack stack, ResourceLocation modeId) {
        Optional<ConfigurationMode> selected = getAvailableModes(stack).stream()
                .filter(mode -> mode.id().equals(modeId))
                .findFirst();
        selected.ifPresent(mode -> writeSnapshot(stack, mode));
        return selected;
    }

    public static Optional<BlockItem> getTargetBlockItem(ConfigurationMode mode) {
        Item item = BuiltInRegistries.ITEM.get(mode.target());
        return item instanceof BlockItem blockItem ? Optional.of(blockItem) : Optional.empty();
    }

    public static Optional<BlockItem> getSnapshotTarget(ItemStack stack) {
        ResourceLocation targetId = getSnapshotTargetId(stack).orElse(null);
        if (targetId == null) {
            return Optional.empty();
        }
        Item item = BuiltInRegistries.ITEM.get(targetId);
        return item instanceof BlockItem blockItem ? Optional.of(blockItem) : Optional.empty();
    }

    public static Optional<ResourceLocation> getSnapshotTargetId(ItemStack stack) {
        return Optional.ofNullable(readResourceLocation(stack, TAG_TARGET));
    }

    public static Optional<ResourceLocation> getSnapshotModeId(ItemStack stack) {
        return Optional.ofNullable(readResourceLocation(stack, TAG_MODE));
    }

    public static List<ConfigurationModeSnapshot> getSnapshotAvailableModes(ItemStack stack) {
        CompoundTag root = tagOf(stack);
        if (!root.contains(TAG_AVAILABLE_MODES, Tag.TAG_LIST)) {
            return List.of();
        }
        ListTag snapshots = root.getList(TAG_AVAILABLE_MODES, Tag.TAG_COMPOUND);
        List<ConfigurationModeSnapshot> result = new ArrayList<>();
        for (int index = 0; index < snapshots.size(); index++) {
            CompoundTag snapshot = snapshots.getCompound(index);
            ResourceLocation id = readResourceLocation(snapshot, TAG_MODE);
            ResourceLocation target = readResourceLocation(snapshot, TAG_TARGET);
            if (id == null || target == null || !(BuiltInRegistries.ITEM.get(target) instanceof BlockItem)) {
                continue;
            }
            result.add(new ConfigurationModeSnapshot(id, target,
                    Math.max(0, snapshot.getInt(TAG_CHARGE_COST))));
        }
        return List.copyOf(result);
    }

    public static int getSnapshotChargeCost(ItemStack stack) {
        return Math.max(0, tagOf(stack).getInt(TAG_CHARGE_COST));
    }

    public static int getCharge(ItemStack stack) {
        CompoundTag tag = tagOf(stack);
        if (tag.contains(TAG_CHARGE)) {
            return Math.max(0, tag.getInt(TAG_CHARGE));
        }
        return getDefinition(stack).map(ConfigurationModuleDefinition::initialCharge).orElse(0);
    }

    public static void setCharge(ItemStack stack, int charge) {
        int maxCharge = getMaxCharge(stack);
        updateTag(stack, tag -> {
            tag.putInt(TAG_CHARGE, Math.max(0, Math.min(charge, maxCharge)));
            tag.putInt(TAG_DATA_VERSION, DATA_VERSION);
        });
    }

    public static int getMaxCharge(ItemStack stack) {
        CompoundTag tag = tagOf(stack);
        if (tag.getInt(TAG_MAX_CHARGE) > 0) {
            return tag.getInt(TAG_MAX_CHARGE);
        }
        return getDefinition(stack).map(ConfigurationModuleDefinition::maxCharge).orElse(64);
    }

    public static int getTier(ItemStack stack) {
        return Math.max(0, tagOf(stack).getInt(TAG_TIER));
    }

    public static void applyDefinitionSnapshot(ItemStack stack, ConfigurationModuleDefinition definition) {
        updateTag(stack, tag -> {
            tag.putInt(TAG_MAX_CHARGE, definition.maxCharge());
            tag.putInt(TAG_DATA_VERSION, DATA_VERSION);
            if (!tag.contains(TAG_CHARGE)) {
                tag.putInt(TAG_CHARGE, definition.initialCharge());
            } else if (tag.getInt(TAG_CHARGE) > definition.maxCharge()) {
                tag.putInt(TAG_CHARGE, definition.maxCharge());
            }
        });
    }

    public static void writeSnapshot(ItemStack stack, ConfigurationMode mode) {
        updateTag(stack, tag -> {
            tag.putString(TAG_MODE, mode.id().toString());
            tag.putString(TAG_TARGET, mode.target().toString());
            tag.putInt(TAG_CHARGE_COST, mode.chargeCost());
            tag.remove(LEGACY_TAG_EXTRA_INGREDIENTS);
            tag.putInt(TAG_DATA_VERSION, DATA_VERSION);
        });
        writeAvailableModesSnapshot(stack);
        getDefinition(stack).ifPresent(definition -> applyDefinitionSnapshot(stack, definition));
    }

    private static void writeAvailableModesSnapshot(ItemStack stack) {
        ListTag snapshots = new ListTag();
        for (ConfigurationMode available : getAvailableModes(stack)) {
            CompoundTag snapshot = new CompoundTag();
            snapshot.putString(TAG_MODE, available.id().toString());
            snapshot.putString(TAG_TARGET, available.target().toString());
            snapshot.putInt(TAG_CHARGE_COST, available.chargeCost());
            snapshots.add(snapshot);
        }
        updateTag(stack, tag -> tag.put(TAG_AVAILABLE_MODES, snapshots));
    }

    public static void refreshPlayerModules(net.minecraft.server.level.ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof ConfigurationModuleItem)) {
                continue;
            }
            getDefinition(stack).ifPresent(definition -> applyDefinitionSnapshot(stack, definition));
            ensureSelectedMode(stack);
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static Optional<ConfigurationMode> findMode(List<ConfigurationMode> available, ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        return available.stream().filter(mode -> mode.id().equals(id)).findFirst();
    }

    private static ResourceLocation readResourceLocation(ItemStack stack, String key) {
        CompoundTag tag = tagOf(stack);
        if (!tag.contains(key)) {
            return null;
        }
        return readResourceLocation(tag, key);
    }

    /**
     * 1.21.1 删掉了 ItemStack 上的裸 NBT 读写（getTag / getOrCreateTag / hasTag），
     * 自定义数据统一走 CUSTOM_DATA 组件：读取拿副本，写入必须回写组件。
     */
    static CompoundTag tagOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    static void updateTag(ItemStack stack, java.util.function.Consumer<CompoundTag> action) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, action);
    }

    private static ResourceLocation readResourceLocation(CompoundTag tag, String key) {
        try {
            return ResourceLocation.parse(tag.getString(key));
        } catch (ResourceLocationException ignored) {
            return null;
        }
    }

    private static final class ModuleReloadListener extends SimpleJsonResourceReloadListener {
        private ModuleReloadListener() {
            super(GSON, "configuration_modules");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> entries, @NotNull ResourceManager resourceManager,
                             @NotNull ProfilerFiller profiler) {
            Map<ResourceLocation, ConfigurationModuleDefinition> loaded = new LinkedHashMap<>();
            for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
                try {
                    JsonObject object = GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey().toString());
                    ResourceLocation item = ResourceLocation.parse(GsonHelper.getAsString(object, "item"));
                    Item registeredItem = BuiltInRegistries.ITEM.get(item);
                    if (!(registeredItem instanceof ConfigurationModuleItem)) {
                        throw new JsonParseException("Item is not a registered configuration module: " + item);
                    }
                    int maxCharge = GsonHelper.getAsInt(object, "max_charge", 64);
                    int initialCharge = GsonHelper.getAsInt(object, "initial_charge", 0);
                    ResourceLocation defaultMode = object.has("default_mode")
                            ? ResourceLocation.parse(GsonHelper.getAsString(object, "default_mode")) : null;
                    ResourceLocation fallbackMode = object.has("fallback_mode")
                            ? ResourceLocation.parse(GsonHelper.getAsString(object, "fallback_mode")) : defaultMode;
                    loaded.put(item, new ConfigurationModuleDefinition(item, maxCharge, initialCharge,
                            defaultMode, fallbackMode));
                } catch (JsonParseException | ResourceLocationException | IllegalArgumentException ex) {
                    CreateDelightCore.LOGGER.error("Failed to load configuration module {}", entry.getKey(), ex);
                }
            }
            definitions = Map.copyOf(loaded);
            CreateDelightCore.LOGGER.info("Loaded {} configuration module definitions", definitions.size());
        }
    }

    private static final class ModeReloadListener extends SimpleJsonResourceReloadListener {
        private ModeReloadListener() {
            super(GSON, "configuration_module_modes");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> entries, @NotNull ResourceManager resourceManager,
                             @NotNull ProfilerFiller profiler) {
            List<ConfigurationMode> loaded = new ArrayList<>();
            for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
                try {
                    JsonObject object = GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey().toString());
                    ResourceLocation module = ResourceLocation.parse(GsonHelper.getAsString(object, "module"));
                    Item moduleItem = BuiltInRegistries.ITEM.get(module);
                    if (!(moduleItem instanceof ConfigurationModuleItem)) {
                        throw new JsonParseException("Module is not a registered configuration module: " + module);
                    }
                    ResourceLocation target = ResourceLocation.parse(GsonHelper.getAsString(object, "target"));
                    int chargeCost = GsonHelper.getAsInt(object, "charge_cost", 0);
                    int requiredTier = GsonHelper.getAsInt(object, "required_tier", 0);
                    int sortIndex = GsonHelper.getAsInt(object, "sort_index", 0);
                    String placement = GsonHelper.getAsString(object, "placement", "createdelightcore:block_item");
                    if (!placement.equals("createdelightcore:block_item")) {
                        throw new JsonParseException("Unsupported placement handler: " + placement);
                    }
                    Item targetItem = BuiltInRegistries.ITEM.get(target);
                    if (!(targetItem instanceof BlockItem)) {
                        throw new JsonParseException("Target is not a registered BlockItem: " + target);
                    }
                    loaded.add(new ConfigurationMode(entry.getKey(), module, target, chargeCost, requiredTier,
                            sortIndex));
                } catch (JsonParseException | ResourceLocationException | IllegalArgumentException ex) {
                    CreateDelightCore.LOGGER.error("Failed to load configuration mode {}", entry.getKey(), ex);
                }
            }
            loaded.sort(MODE_ORDER);
            modes = List.copyOf(loaded);
            for (ConfigurationModuleDefinition definition : definitions.values()) {
                List<ConfigurationMode> moduleModes = modes.stream()
                        .filter(mode -> mode.module().equals(definition.item()))
                        .toList();
                if (moduleModes.isEmpty()) {
                    CreateDelightCore.LOGGER.warn("Configuration module {} has no valid modes", definition.item());
                    continue;
                }
                if (definition.defaultMode() != null && findMode(moduleModes, definition.defaultMode()).isEmpty()) {
                    CreateDelightCore.LOGGER.warn("Configuration module {} has missing default mode {}",
                            definition.item(), definition.defaultMode());
                }
                if (definition.fallbackMode() != null && findMode(moduleModes, definition.fallbackMode()).isEmpty()) {
                    CreateDelightCore.LOGGER.warn("Configuration module {} has missing fallback mode {}",
                            definition.item(), definition.fallbackMode());
                }
            }
            CreateDelightCore.LOGGER.info("Loaded {} configuration module modes", modes.size());
        }
    }
}
