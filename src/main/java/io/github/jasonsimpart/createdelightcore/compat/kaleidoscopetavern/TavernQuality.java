package io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.resources.DrinkEffectDataReloadListener;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.CocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.SignatureCocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.util.ColorUtils;
import com.mojang.datafixers.util.Pair;
import io.github.jasonsimpart.createdelightcore.compat.alcohol.AlcoholDrinks;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tavern drinks use QF quality directly, including ordinary drinks without a quality tag. */
public final class TavernQuality {
    public static final int NORMAL_BREW_LEVEL = 3;
    public static final TagKey<Item> EXTERNAL_FERMENTED_DRINKS = TagKey.create(Registries.ITEM,
            new ResourceLocation("createdelight", "tavern_fermented_drinks"));
    private static final TagKey<Item> EXTERNAL_COCKTAILS = TagKey.create(Registries.ITEM,
            new ResourceLocation("createdelight", "tavern_cocktails"));
    private static final TagKey<Item> SHAKER_MIXERS = TagKey.create(Registries.ITEM,
            new ResourceLocation("createdelight", "tavern_shaker_mixers"));
    private static final String TEXT = "tooltip.createdelightcore.tavern.";
    private static final ResourceLocation SLIGHTLY_TIPSY = ResourceLocation.parse("kaleidoscope_tavern:slightly_tipsy");
    private static final int MYSTERY_DRUNK_DURATION = 180 * 20;

    private TavernQuality() {}

    public static boolean isQualityWine(ItemStack stack) {
        return stack.getItem() instanceof DrinkBlockItem && (isFruitBrewWine(stack)
                || stack.is(EXTERNAL_FERMENTED_DRINKS)
                || isTavernItem(stack) && !stack.is(ModItems.VINEGAR.get()) && !stack.is(ModItems.WATERMELON_JUICE.get()));
    }

    public static boolean isFruitBrewWine(ItemStack stack) {
        return stack.getItem() instanceof DrinkBlockItem && isFromMod(stack, "kaleidoscope_fruit_brew");
    }

    public static boolean isShakerBase(ItemStack stack) {
        return stack.is(TagMod.COCKTAIL_INGREDIENT) && !(stack.getItem() instanceof PotionItem) && !isShakerMixer(stack);
    }

    public static boolean isShakerMixer(ItemStack stack) {
        return stack.is(SHAKER_MIXERS);
    }

    public static boolean isShakerIngredient(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(TagMod.COCKTAIL_INGREDIENT) || isShakerMixer(stack));
    }

    public static boolean requiresShakerQuality(ItemStack stack) {
        return isShakerIngredient(stack) && !(stack.getItem() instanceof PotionItem) && Utils.isValidItem(stack);
    }

    public static boolean isBarrelProduct(ItemStack stack) {
        return isQualityWine(stack) || stack.is(ModItems.VINEGAR.get());
    }

    public static boolean supportsDrinkEffects(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof DrinkBlockItem
                && (isBarrelProduct(stack) || Utils.isValidItem(stack));
    }

    /** External wine keeps its own effects and never receives Tavern's native BrewLevel. */
    public static boolean canAge(ItemStack stack) {
        return isQualityWine(stack) || stack.is(EXTERNAL_FERMENTED_DRINKS);
    }

    public static boolean isBatchProduct(ItemStack stack) {
        return isBarrelProduct(stack) || stack.is(EXTERNAL_FERMENTED_DRINKS);
    }

    public static boolean supportsQuality(ItemStack stack) {
        return !stack.isEmpty() && (isBatchProduct(stack) || stack.getItem() instanceof CocktailBlockItem
                && (isTavernItem(stack) || stack.is(EXTERNAL_COCKTAILS)));
    }

    private static boolean isTavernItem(ItemStack stack) {
        return isFromMod(stack, "kaleidoscope_tavern");
    }

    private static boolean isFromMod(ItemStack stack, String namespace) {
        if (stack.isEmpty()) return false;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(namespace);
    }

    public static ItemStack qualify(ItemStack template, Quality quality) {
        if (template.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = QualityFoodFluidsApi.clearItemQuality(template.copy());
        if (isBarrelProduct(result)) BottleBlockItem.setBrewLevel(result, NORMAL_BREW_LEVEL);
        return QualityFoodFluidsCreateRules.applyItemOutputQuality(quality, result);
    }

    public static Component qualityName(Quality quality) {
        return quality.getTranslation();
    }

    public static Component qualityLine(Quality quality) {
        return Component.translatable(TEXT + "quality", qualityName(quality));
    }

    public static List<Component> barrelTooltip(BarrelBlockEntity barrel) {
        var batch = ((TavernBarrelAccess) barrel).createdelightcore$getQualityBatch();
        if (batch == null) return List.of();
        var fluid = batch.fluidOutput();
        ItemStack output = fluid == null ? barrel.getOutput().getStackInSlot(0) : fluid.assembledOutput();
        if (output.isEmpty()) output = batch.pendingOutput();
        if (output.isEmpty()) return List.of();
        // The recipe preview is unqualified; QFF's hover-name prefix would conflict with the batch quality below.
        Component name = output.getHoverName();
        if (name.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("fluid.quality_food_fluids.with_quality")
                && contents.getArgs().length == 2 && contents.getArgs()[1] instanceof Component baseName) {
            name = baseName.copy().withStyle(name.getStyle());
        }
        boolean fluidReady = fluid != null && !batch.brewing();
        int count = fluidReady ? fluid.servings() : output.getCount();
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable("jade.plugin_kaleidoscope_tavern.item_and_count", name, count));
        lines.add(qualityLine(batch.quality()));
        lines.add(agingLine(batch));
        return lines;
    }

    public static Component agingLine(TavernBarrelBatch batch) {
        if (batch.brewing()) return Component.translatable(TEXT + "brewing", time(batch.brewingTicks()));
        if (!batch.canAge()) return Component.translatable(TEXT + "brewed").withStyle(ChatFormatting.GOLD);
        if (batch.aged()) return Component.translatable(TEXT + "aged").withStyle(ChatFormatting.GOLD);
        return Component.translatable(TEXT + "aging", qualityName(batch.targetQuality()), time(batch.remainingTicks()));
    }

    private static String time(int ticks) {
        int seconds = (int) ((ticks + 19L) / 20);
        return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    public static List<Pair<MobEffectInstance, Float>> effects(ItemStack stack) {
        DrinkEffects drink = prepareEffects(stack);
        if (drink.dose() == null) return drink.companions();
        var effects = new ArrayList<>(drink.companions());
        effects.add(Pair.of(drink.dose(), 1.0F));
        return effects;
    }

    public static List<Pair<MobEffectInstance, Float>> tooltipEffects(ItemStack stack) {
        return supportsDrinkEffects(stack) ? effects(stack) : List.of();
    }

    private static DrinkEffects prepareEffects(ItemStack stack) {
        var data = DrinkEffectDataReloadListener.INSTANCE.get(stack.getItem());
        boolean qualityDrink = supportsDrinkEffects(stack);
        List<DrinkEffectData.Entry> entries = List.of();
        if (stack.getItem() instanceof SignatureCocktailBlockItem) {
            entries = SignatureCocktailBlockItem.getEffects(stack);
        } else if (data != null && !data.effects().isEmpty()) {
            int level = qualityDrink ? NORMAL_BREW_LEVEL : 1;
            entries = data.effects().get(Math.min(level, data.effects().size()) - 1);
        }
        MobEffectInstance dose = null;
        if (isFruitBrewWine(stack) || (qualityDrink && !stack.is(ModItems.VINEGAR.get())
                || stack.getItem() instanceof CocktailBlockItem)
                && entries.stream().anyMatch(entry -> isTipsy(entry) && entry.probability() > 0)) {
            int duration = stack.is(ModItems.MYSTERY_COCKTAIL.get())
                    ? MYSTERY_DRUNK_DURATION : AlcoholDrinks.STANDARD_DURATION;
            dose = AlcoholDrinks.drunkDose(stack, duration);
        }

        // The carrier passes companion effects through QF without scaling the standardized dose.
        var base = new FoodProperties.Builder().nutrition(0).saturationMod(0);
        for (var entry : entries) {
            if (dose != null && (isTipsy(entry) || entry.effect() == dose.getEffect())) continue;
            base.effect(() -> new MobEffectInstance(entry.effect(), entry.duration() * 20, entry.amplifier()),
                    entry.probability());
        }
        return new DrinkEffects(FoodUtils.handleFoodProperties(stack, base.build()).getEffects(), dose);
    }

    private static boolean isTipsy(DrinkEffectData.Entry entry) {
        return SLIGHTLY_TIPSY.equals(ForgeRegistries.MOB_EFFECTS.getKey(entry.effect()));
    }

    public static void drink(ItemStack stack, LivingEntity consumer) {
        if (consumer.level().isClientSide) return;
        DrinkEffects drink = prepareEffects(stack);
        for (var entry : drink.companions()) {
            if (consumer.getRandom().nextFloat() >= entry.getSecond()) continue;
            MobEffectInstance instance = entry.getFirst();
            if (instance.getEffect().isInstantenous()) {
                instance.getEffect().applyInstantenousEffect(consumer, consumer, consumer, instance.getAmplifier(), 1);
            } else {
                consumer.addEffect(new MobEffectInstance(instance));
            }
        }
        if (drink.dose() != null) AlcoholDrinks.applyDrunk(drink.dose(), consumer);
    }

    public static void appendBottleTooltip(ItemStack stack, List<Component> tooltip) {
        Item item = stack.getItem();
        if (!appendWorldLiquorColor(item, tooltip)) {
            ChatFormatting color = ColorUtils.ITEM_COLOR_CACHE.apply(item);
            if (color != ChatFormatting.RESET) {
                tooltip.add(Component.translatable("color.kaleidoscope_tavern.prefix").withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable("color.kaleidoscope_tavern." + color.getName()).withStyle(color)));
            }
        }
        tooltip.add(qualityLine(QualityUtils.getQuality(stack)).copy().withStyle(ChatFormatting.GRAY));
    }

    private static boolean appendWorldLiquorColor(Item item, List<Component> tooltip) {
        if (!ModList.get().isLoaded("kaleidoscope_world_liquor")) return false;
        try {
            Class<?> colors = Class.forName("com.bmt.kaleidoscope_world_liquor.util.ColorUtils");
            int color = (int) colors.getMethod("getCustomColor", Item.class).invoke(null, item);
            if (color == -1) return false;
            String name = (String) colors.getMethod("getCustomColorName", Item.class).invoke(null, item);
            if (name == null) return false;
            tooltip.add(Component.translatable("color.kaleidoscope_tavern.prefix").withStyle(ChatFormatting.GRAY)
                    .append(Component.translatable("color.kaleidoscope_world_liquor." + name)
                            .withStyle(style -> style.withColor(color))));
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    public static void appendCocktailTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(qualityLine(QualityUtils.getQuality(stack)).copy().withStyle(ChatFormatting.GRAY));
        List<MobEffectInstance> certain = new ArrayList<>();
        for (var entry : effects(stack)) {
            if (entry.getSecond() >= 1) certain.add(entry.getFirst());
        }
        if (!certain.isEmpty()) {
            tooltip.add(Component.empty());
            PotionUtils.addPotionTooltip(certain, tooltip, 1);
        }
    }

    private record DrinkEffects(List<Pair<MobEffectInstance, Float>> companions, @Nullable MobEffectInstance dose) {}
}
