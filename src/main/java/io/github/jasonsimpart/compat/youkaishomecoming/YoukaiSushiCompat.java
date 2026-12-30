package io.github.jasonsimpart.compat.youkaishomecoming;

import dev.xkmc.youkaishomecoming.content.pot.table.food.FoodModelHelper;
import dev.xkmc.youkaishomecoming.content.pot.table.food.FoodTableItemHolder;
import dev.xkmc.youkaishomecoming.content.pot.table.item.TableItemManager;
import dev.xkmc.youkaishomecoming.content.pot.table.model.VariantModelPart;
import dev.xkmc.youkaishomecoming.content.pot.table.model.VariantModelPart.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;

import java.util.function.Supplier;

/**
 * Registers the sushi table ingredient/model mappings that the legacy pack script added in KubeJS.
 * Runs on {@link FMLLoadCompleteEvent} so it is strictly after Youkai's own
 * {@code TableItemManager.init()} / {@code prepareData()} (enqueued from {@code GensokyoLegacy.commonSetup}).
 */
public final class YoukaiSushiCompat {
    private static final String NAMESPACE = "youkaishomecoming";

    private YoukaiSushiCompat() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(YoukaiSushiCompat::onLoadComplete);
    }

    private static void onLoadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(YoukaiSushiCompat::registerMappings);
    }

    private static void registerMappings() {
        VariantModelPart[] sauces = {
                TableItemManager.SUSHI_SAUCE,
                TableItemManager.HOSOMAKI_SAUCE,
                TableItemManager.FUTOMAKI_SAUCE,
                TableItemManager.CAL_SAUCE,
                TableItemManager.CAL_TOP_SAUCE
        };
        VariantModelPart[] rolls = {
                TableItemManager.HOSOMAKI_INGREDIENT,
                TableItemManager.FUTOMAKI_INGREDIENT,
                TableItemManager.CAL_INGREDIENT
        };

        addTagMapping(TableItemManager.CAL_COVER, "roe", "c:roe");
        addTagMapping(TableItemManager.GUNKAN_TOP, "roe", "c:roe");
        addTagMapping(TableItemManager.SUSHI_TOP, "pufferfish", "c:pufferfish");
        addItemMapping(TableItemManager.SUSHI_TOP, "cooked_pufferfish", "crabbersdelight:cooked_pufferfish_slice");
        addItemMapping(TableItemManager.GUNKAN_TOP, "uni", "collectorsreap:uni");
        addTagMapping(TableItemManager.SUSHI_TOP, "tropical", "c:tropical");
        addTagMapping(TableItemManager.SUSHI_TOP, "shrimp", "c:shrimps");
        addTagMapping(TableItemManager.SUSHI_TOP, "clam", "c:foods/raw_clam");
        addItemMapping(TableItemManager.SUSHI_TOP, "radgill", "alexscavesup:radgill");

        addBulkItemMapping(sauces, "mayonnaise", "sauce/mayonnaise", "create_bic_bit:mayonnaise_bottle");
        addBulkItemMapping(rolls, "tendril", "ingredient/tendril", "silentsdelight:sculk_sensor_tendril");
        addBulkItemMapping(rolls, "avocado", "ingredient/avocado", "culturaldelights:cut_avocado");
        addBulkTagMapping(rolls, "chicken", "ingredient/chicken", "c:foods/cooked_chicken");
        addBulkItemMapping(rolls, "tripodfish", "ingredient/tripodfish", "alexscavesup:tripodfish");
        addBulkItemMapping(rolls, "sea_pig", "ingredient/sea_pig", "alexscavesup:sea_pig");
        addBulkItemMapping(rolls, "lanternfish", "ingredient/lanternfish", "alexscavesup:lanternfish");

        mapFoodModel("silentsdelight:sculk_sensor_tendril_roll",
                () -> FoodModelHelper.hosomaki("sculk_sensor_tendril_roll"));
        mapFoodModel("culturaldelights:midori_roll",
                () -> FoodModelHelper.futomaki("midori_roll"));
        mapFoodModel("culturaldelights:chicken_roll",
                () -> FoodModelHelper.futomaki("chicken_roll"));
        mapFoodModel("alexscavesup:deep_sea_sushi_roll",
                () -> FoodModelHelper.futomaki("deep_sea_roll"));
    }

    private static void addTagMapping(VariantModelPart part, String id, String tagId) {
        part.addMapping(id, TagKey.create(Registries.ITEM, ResourceLocation.parse(tagId)));
    }

    private static void addItemMapping(VariantModelPart part, String id, String itemId) {
        ResourceLocation location = ResourceLocation.parse(itemId);
        if (BuiltInRegistries.ITEM.containsKey(location)) {
            part.addMapping(id, BuiltInRegistries.ITEM.get(location));
        }
    }

    private static void addBulkItemMapping(VariantModelPart[] parts, String id, String texturePath, String itemId) {
        ResourceLocation location = ResourceLocation.parse(itemId);
        if (!BuiltInRegistries.ITEM.containsKey(location)) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(location);
        for (VariantModelPart part : parts) {
            Entry entry = part.addMapping(id, item);
            entry.tex(texture(texturePath));
        }
    }

    private static void addBulkTagMapping(VariantModelPart[] parts, String id, String texturePath, String tagId) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(tagId));
        for (VariantModelPart part : parts) {
            Entry entry = part.addMapping(id, tag);
            entry.tex(texture(texturePath));
        }
    }

    private static void mapFoodModel(String itemId, Supplier<FoodTableItemHolder> holder) {
        ResourceLocation location = ResourceLocation.parse(itemId);
        if (BuiltInRegistries.ITEM.containsKey(location)) {
            FoodModelHelper.map(location, holder.get());
        }
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, "block/table/" + path);
    }
}
