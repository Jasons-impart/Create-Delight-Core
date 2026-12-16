package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.food.FoodProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.ModList;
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
    public static void fireAleQualityMatchesConsumptionAndSources(GameTestHelper helper) {
        String source = "irons_spellbooks:fire_ale";
        String walking = "blackknightarmor:magma_walking";
        AlcoholDrinks.registerDrink(source, AlcoholDrinks.STANDARD_DURATION);
        AlcoholDrinks.registerQualityBonus(source, "minecraft:fire_resistance", 900, 0, true);
        AlcoholDrinks.registerQualityBonus(source, "minecraft:haste", 900, 0, false);
        AlcoholDrinks.registerQualityBonus(source, walking, 900, 0, true);
        var magma = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse(walking));
        helper.assertTrue((magma != null) == ModList.get().isLoaded("blackknightarmor"), "Resolve optional magma walking");
        var sources = AlcoholDrinks.tooltipEffectSources();
        for (String id : List.of("minecraft:fire_resistance", "minecraft:haste", walking, "minecraft:nausea")) {
            boolean expected = !id.equals("minecraft:nausea") && (!id.equals(walking) || magma != null);
            long count = sources.getOrDefault(id, List.of()).stream().filter(source::equals).count();
            helper.assertTrue(count == (expected ? 1 : 0), "Unexpected fire ale JEED sources for " + id);
        }
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getAbilities().instabuild = false;
        var ale = ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(source));
        try {
            TavernQualityGameTests.withPackQualityConfig(() -> {
                assertFireAle(helper, ale, magma, Quality.NONE, 900, 0);
                assertFireAle(helper, ale, magma, Quality.IRON, 1350, 0);
                assertFireAle(helper, ale, magma, Quality.GOLD, 1350, 1);
                assertFireAle(helper, ale, magma, Quality.DIAMOND, 2700, 2);
                var config = ServerConfig.QUALITY_CONFIG.get(Quality.GOLD);
                config.durationMultiplier.set(2.0);
                config.amplifierAddition.set(2);
                assertFireAle(helper, ale, magma, Quality.GOLD, 1800, 2);
            });
            player.removeAllEffects();
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 3));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1500, 4));
            new ItemStack(ale).finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(player.hasEffect(MobEffects.CONFUSION) && player.getEffect(MobEffects.CONFUSION).getDuration() == 80,
                    "Do not remove or refresh a pre-existing nausea dose");
            helper.assertTrue(player.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 4,
                    "Keep stronger haste");
        } finally {
            player.removeAllEffects();
        }
        helper.succeed();
    }

    private static void assertFireAle(GameTestHelper helper, Item ale, MobEffect magma, Quality quality,
                                      int duration, int hasteAmplifier) {
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.removeAllEffects();
        var drink = new ItemStack(ale);
        if (quality != Quality.NONE) QualityUtils.applyQuality(drink, quality);
        helper.assertTrue(QualityUtils.getQuality(drink) == quality, "Missing fire ale quality " + quality);
        var shown = AlcoholDrinks.tooltipEffects(drink);
        helper.assertTrue(shown.size() == (magma == null ? 3 : 4)
                && shown.stream().map(MobEffectInstance::getEffect).distinct().count() == shown.size(),
                "Show each registered effect once");
        var result = drink.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(result.is(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("brewinandchewin:tankard"))),
                "Fire ale returns its tankard");
        helper.assertTrue(!player.hasEffect(MobEffects.CONFUSION), "Native nausea must not run");
        assertDrunk(helper, player.getEffect(effect("drunk")), 600, 3 - quality.level());
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED) && player.hasEffect(MobEffects.FIRE_RESISTANCE)
                && (magma == null || player.hasEffect(magma)), "Missing fire ale bonus");
        for (var effect : shown) {
            var actual = player.getEffect(effect.getEffect());
            if (!AlcoholDrinks.isDrunkEffect(effect.getEffect())) {
                int amplifier = effect.getEffect() == MobEffects.DIG_SPEED ? hasteAmplifier : 0;
                helper.assertTrue(effect.getDuration() == duration && effect.getAmplifier() == amplifier,
                        "Wrong fire ale tooltip for " + quality + ": " + effect);
            }
            helper.assertTrue(actual != null && actual.getDuration() == effect.getDuration()
                            && actual.getAmplifier() == effect.getAmplifier(),
                    "Fire ale tooltip must match consumption: " + effect);
        }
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
