package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.food.FoodProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class AlcoholGameTests {
    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void fireAleReturnsOneTankardForEachConsumedServing(GameTestHelper helper) {
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        var tankard = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("brewinandchewin:tankard"));
        helper.assertTrue(tankard != null && tankard != Items.AIR, "B&C is present in the regression runtime");
        player.getInventory().clearContent();
        player.getAbilities().instabuild = false;
        var drink = new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("irons_spellbooks:fire_ale")), 2);
        try {
            var remaining = drink.finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(remaining.getCount() == 1 && player.getInventory().countItem(tankard) == 1
                            && player.getInventory().countItem(Items.GLASS_BOTTLE) == 0,
                    "The first serving returns exactly one tankard to inventory and no glass bottle");
            var last = remaining.finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(last.is(tankard) && last.getCount() == 1 && player.getInventory().countItem(tankard) == 1,
                    "The last serving returns its tankard directly, without duplicating the previous one");
        } finally {
            player.getInventory().clearContent();
            player.removeAllEffects();
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void fireAleTooltipsMatchItsNativeEffectsWithoutDoubleApplying(GameTestHelper helper) {
        String source = "irons_spellbooks:fire_ale";
        AlcoholDrinks.registerDrink(source, AlcoholDrinks.STANDARD_DURATION);
        AlcoholDrinks.registerTooltipEffect(source, "minecraft:nausea", 100, 3);
        AlcoholDrinks.registerTooltipEffect(source, "minecraft:fire_resistance", 900, 0);
        AlcoholDrinks.registerTooltipEffect(source, "minecraft:haste", 900, 2);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.removeAllEffects();
        player.getAbilities().instabuild = false;
        var drink = new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(source)));
        var shown = AlcoholDrinks.tooltipEffects(drink);
        helper.assertTrue(shown.size() == 4 && AlcoholDrinks.effects(drink).size() == 1,
                "Show the three native effects and drunk, but only apply one managed effect");
        var result = drink.finishUsingItem(helper.getLevel(), player);
        var tankard = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("brewinandchewin:tankard"));
        helper.assertTrue(result.is(tankard != null && tankard != Items.AIR ? tankard : Items.GLASS_BOTTLE),
                "Fire Ale returns the B&C tankard when available, otherwise its native glass container");
        for (var effect : shown) {
            var actual = player.getEffect(effect.getEffect());
            helper.assertTrue(actual != null && actual.getDuration() == effect.getDuration()
                            && actual.getAmplifier() == effect.getAmplifier(),
                    "Tooltip must describe the real native or managed effect: " + effect);
        }
        player.removeAllEffects();
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void managedDrunkMatchesQualityTooltipAndDamage(GameTestHelper helper) {
        AlcoholDrinks.registerDrink("minecraft:honey_bottle", AlcoholDrinks.STANDARD_DURATION);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        try {
            for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                player.removeAllEffects();
                double baseDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                var drink = honeyBottle(quality);
                var tooltip = AlcoholDrinks.tooltipEffects(drink);
                helper.assertTrue(tooltip.size() == 1, "Every serving shows one managed dose");
                int amplifier = 3 - quality.level();
                assertDrunk(helper, tooltip.get(0), 600, amplifier);

                var result = drink.finishUsingItem(helper.getLevel(), player);
                helper.assertTrue(result.is(Items.GLASS_BOTTLE), "Keep the native empty container");
                assertDrunk(helper, player.getEffect(effect("drunk")), 600, amplifier);
                helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == baseDamage + amplifier + 1,
                        "Keep Youkai's damage modifier");
            }
        } finally {
            player.removeAllEffects();
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void refillUsesTheHigherLevelAndItsDuration(GameTestHelper helper) {
        AlcoholDrinks.registerDrink("minecraft:honey_bottle", AlcoholDrinks.STANDARD_DURATION);
        var consumer = EntityType.COW.create(helper.getLevel());
        var drunk = effect("drunk");

        consumer.addEffect(new MobEffectInstance(drunk, 200, 3));
        var strongerCurrent = consumer.getEffect(drunk);
        AlcoholDrinks.applyDrunk(AlcoholDrinks.drunkDose(honeyBottle(Quality.DIAMOND), 3600), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), 200, 3);
        helper.assertTrue(consumer.getEffect(drunk) == strongerCurrent, "Keep the current dose when a weaker drink lasts longer");

        consumer.removeAllEffects();
        consumer.addEffect(new MobEffectInstance(drunk, 2400, 0));
        honeyBottle(Quality.NONE).finishUsingItem(helper.getLevel(), consumer);
        var strongerRefill = consumer.getEffect(drunk);
        assertDrunk(helper, strongerRefill, 600, 3);
        for (int tick = 0; tick < 600; tick++) strongerRefill.tick(consumer, () -> {});
        helper.assertTrue(strongerRefill.getDuration() == 0, "The weaker old dose cannot resume");

        consumer.removeAllEffects();
        consumer.addEffect(new MobEffectInstance(drunk, 200, 4));
        honeyBottle(Quality.NONE).finishUsingItem(helper.getLevel(), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), 200, 4);
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void equalLevelRefillUsesTheLongerDuration(GameTestHelper helper) {
        AlcoholDrinks.registerDrink("minecraft:honey_bottle", AlcoholDrinks.STANDARD_DURATION);
        var consumer = EntityType.COW.create(helper.getLevel());
        var drunk = effect("drunk");

        consumer.addEffect(new MobEffectInstance(drunk, 200, 0));
        honeyBottle(Quality.DIAMOND).finishUsingItem(helper.getLevel(), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), 600, 0);

        consumer.addEffect(new MobEffectInstance(drunk, 2400, 0));
        honeyBottle(Quality.DIAMOND).finishUsingItem(helper.getLevel(), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), 2400, 0);

        consumer.removeAllEffects();
        consumer.addEffect(new MobEffectInstance(drunk, -1, 0));
        honeyBottle(Quality.DIAMOND).finishUsingItem(helper.getLevel(), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), -1, 0);
        honeyBottle(Quality.NONE).finishUsingItem(helper.getLevel(), consumer);
        assertDrunk(helper, consumer.getEffect(drunk), 600, 3);
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void soberBlocksOnlyTheAdditionalDrunkenness(GameTestHelper helper) {
        AlcoholDrinks.registerDrink("minecraft:golden_apple", AlcoholDrinks.STANDARD_DURATION);
        var consumer = EntityType.COW.create(helper.getLevel());
        consumer.addEffect(new MobEffectInstance(effect("sober"), 600));
        new ItemStack(Items.GOLDEN_APPLE).finishUsingItem(helper.getLevel(), consumer);
        helper.assertTrue(!consumer.hasEffect(effect("drunk")), "Sober prevents the additional drunk dose");
        helper.assertTrue(consumer.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION), "Keep native positive effects");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void nativeYoukaiDrunkIsReplacedByTheQualityDose(GameTestHelper helper) throws Exception {
        var item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse("youkaishomecoming:scarlet_mist"));
        helper.assertTrue(item != null, "Load real Youkai drink fixture");
        AlcoholDrinks.registerDrink("youkaishomecoming:scarlet_mist", AlcoholDrinks.STANDARD_DURATION);
        // Simulate startup's removal without making the Core test runtime depend on KubeJS.
        var original = item.getFoodProperties();
        var builder = new FoodProperties.Builder().nutrition(original.getNutrition()).saturationMod(original.getSaturationModifier());
        if (original.canAlwaysEat()) builder.alwaysEat();
        if (original.isFastFood()) builder.fast();
        if (original.isMeat()) builder.meat();
        for (var pair : original.getEffects()) {
            if (pair.getFirst().getEffect() != effect("drunk")) builder.effect(() -> new MobEffectInstance(pair.getFirst()), pair.getSecond());
        }
        var field = java.util.Arrays.stream(Item.class.getDeclaredFields())
                .filter(candidate -> candidate.getType() == FoodProperties.class).findFirst().orElseThrow();
        field.setAccessible(true);
        field.set(item, builder.build());
        try {
            var consumer = EntityType.COW.create(helper.getLevel());
            new ItemStack(item).finishUsingItem(helper.getLevel(), consumer);
            assertDrunk(helper, consumer.getEffect(effect("drunk")), 600, 3);
            helper.assertTrue(consumer.hasEffect(effect("youkaified")), "Keep the drink's other native effect");
        } finally {
            field.set(item, original);
        }
        helper.succeed();
    }

    private static ItemStack honeyBottle(Quality quality) {
        var drink = new ItemStack(Items.HONEY_BOTTLE);
        if (quality != Quality.NONE) QualityUtils.applyQuality(drink, quality);
        return drink;
    }

    private static MobEffect effect(String name) {
        return ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.tryParse("youkaishomecoming:" + name));
    }

    private static void assertDrunk(GameTestHelper helper, MobEffectInstance actual, int duration, int amplifier) {
        helper.assertTrue(actual != null && actual.getDuration() == duration && actual.getAmplifier() == amplifier,
                "Expected drunk duration=" + duration + " amp=" + amplifier + ", got " + actual);
    }
}
