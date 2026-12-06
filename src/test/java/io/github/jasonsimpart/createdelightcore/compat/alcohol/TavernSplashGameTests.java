package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.DrinkBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.deco.StorageBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.resources.DrinkEffectDataReloadListener;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class TavernSplashGameTests {
    private static final BlockPos BOTTLE = new BlockPos(1, 2, 1);

    @GameTest(template = "humidity_regulator_empty")
    public static void brokenBottlesUseQfEffectsWithoutBrewLevel(GameTestHelper helper) {
        withTestWineEffects(() -> {
            for (Quality quality : List.of(Quality.DIAMOND, Quality.NONE, Quality.IRON, Quality.GOLD)) {
                ItemStack bottle = wine(quality);
                helper.assertTrue(BottleBlockItem.getBrewLevel(bottle) == 0, "Test wine should lack BrewLevel");
                var splash = hitBottles(helper, bottle);
                assertSplashEffects(helper, splash, bottle);
                splash.discard();
            }
            ItemStack highest = wine(Quality.DIAMOND);
            var extraEffects = new ListTag();
            var bonus = new MobEffectInstance(MobEffects.LUCK, 600).save(new CompoundTag());
            bonus.putDouble(QualityUtils.EFFECT_PROBABILITY_KEY, 1);
            extraEffects.add(bonus);
            highest.getOrCreateTagElement(QualityUtils.QUALITY_TAG).put(QualityUtils.EFFECT_TAG, extraEffects);
            var splash = hitBottles(helper, wine(Quality.IRON), highest, wine(Quality.DIAMOND));
            assertSplashEffects(helper, splash, highest);
            helper.assertTrue(PotionUtils.getCustomEffects(splash.getItem()).stream()
                    .anyMatch(instance -> instance.getEffect() == MobEffects.LUCK),
                    "Equal quality should use the first diamond bottle, including its QF bonus effect");
            splash.discard();
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void drinkWithoutQfSupportKeepsNativeSplash(GameTestHelper helper) {
        var item = ModItems.WATERMELON_JUICE.get();
        ItemStack bottle = new ItemStack(item);
        BottleBlockItem.setBrewLevel(bottle, 2);
        var data = DrinkEffectDataReloadListener.INSTANCE;
        var previous = data.get(item);
        data.put(item, new DrinkEffectData(item, List.of(
                List.of(new DrinkEffectData.Entry(MobEffects.NIGHT_VISION, 20, 0, 1)),
                List.of(new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 40, 1, 1)))));
        try {
            var splash = hitBottles(helper, bottle);
            helper.assertTrue(PotionUtils.getCustomEffects(splash.getItem())
                    .equals(List.of(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 1))),
                    "An unsupported drink should use its native BrewLevel");
            splash.discard();
        } finally {
            if (previous == null) data.remove(item);
            else data.put(item, previous);
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void poweredRackUsesTheBottleItPops(GameTestHelper helper) {
        withTestWineEffects(() -> {
            var rack = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse("kaleidoscope_tavern:tilted_rack"));
            helper.setBlock(BOTTLE, rack);
            var storage = (StorageBlockEntity) helper.getBlockEntity(BOTTLE);
            ItemStack bottle = wine(Quality.GOLD);
            storage.getItems().setStackInSlot(1, bottle);
            storage.refresh();
            helper.setBlock(BOTTLE.west(), Blocks.REDSTONE_BLOCK);
            var splash = onlySplash(helper);
            helper.assertTrue(storage.getItems().getStackInSlot(1).isEmpty(), "Redstone should pop the gold bottle");
            helper.assertTrue(splash.getDeltaMovement().lengthSqr() > 0, "Keep the rack's launch velocity");
            assertSplashEffects(helper, splash, bottle);
            splash.discard();
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void splashAppliesInstantEffectsAndManagedDrunkAtImpact(GameTestHelper helper) {
        withTestWineEffects(() -> {
            var splash = hitBottles(helper, wine(Quality.DIAMOND));
            var near = helper.spawn(EntityType.PIG, new Vec3(1.5, 1.0, 1.5));
            var far = helper.spawn(EntityType.PIG, new Vec3(3.5, 1.0, 1.5));
            var sober = helper.spawn(EntityType.PIG, new Vec3(1.5, 1.0, 2.5));
            var alreadyDrunk = helper.spawn(EntityType.PIG, new Vec3(2.5, 1.0, 1.5));
            var drunk = effect("youkaishomecoming:drunk");
            near.setHealth(5);
            sober.addEffect(new MobEffectInstance(effect("youkaishomecoming:sober"), 600));
            alreadyDrunk.addEffect(new MobEffectInstance(drunk, 100, 2));
            helper.setBlock(BOTTLE.below(2), Blocks.STONE);
            Vec3 impact = Vec3.atBottomCenterOf(helper.absolutePos(BOTTLE.below())).add(0, 0.25, 0);
            splash.setPos(impact);
            splash.setDeltaMovement(0, -1, 0);
            splash.tick();

            helper.assertTrue(splash.isRemoved(), "The splash should collide with the floor");
            helper.assertTrue(near.getHealth() > 5, "Instant healing should apply on impact");
            var closeDose = near.getEffect(drunk);
            var distantDose = far.getEffect(drunk);
            helper.assertTrue(closeDose != null && distantDose != null && closeDose.getAmplifier() == 0
                    && closeDose.getDuration() > distantDose.getDuration(), "Diamond drunk should decay with distance");
            helper.assertTrue(!sober.hasEffect(drunk) && sober.hasEffect(MobEffects.MOVEMENT_SPEED),
                    "Sober should block only drunk");
            var oldDose = alreadyDrunk.getEffect(drunk);
            helper.assertTrue(oldDose != null && oldDose.getAmplifier() == 2 && oldDose.getDuration() == 100,
                    "A weaker splash should leave the stronger dose intact");
        });
        helper.succeed();
    }

    private static void withTestWineEffects(Runnable test) {
        var item = ModItems.WINE.get();
        var data = DrinkEffectDataReloadListener.INSTANCE;
        var previous = data.get(item);
        var ordinary = List.of(new DrinkEffectData.Entry(effect("kaleidoscope_tavern:slightly_tipsy"), 72, 2, 1),
                new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 60, 0, 1),
                new DrinkEffectData.Entry(MobEffects.HEAL, 0, 0, 1));
        var nativeHighTier = List.of(new DrinkEffectData.Entry(MobEffects.NIGHT_VISION, 60, 0, 1));
        data.put(item, new DrinkEffectData(item, List.of(nativeHighTier, nativeHighTier, ordinary, nativeHighTier)));
        try {
            test.run();
        } finally {
            if (previous == null) data.remove(item);
            else data.put(item, previous);
        }
    }

    private static ItemStack wine(Quality quality) {
        ItemStack bottle = new ItemStack(ModItems.WINE.get());
        QualityUtils.applyQuality(bottle, quality);
        return bottle;
    }

    private static ThrownPotion hitBottles(GameTestHelper helper, ItemStack... bottles) {
        helper.setBlock(BOTTLE, ((BlockItem) bottles[0].getItem()).getBlock());
        var placed = (DrinkBlockEntity) helper.getBlockEntity(BOTTLE);
        for (var bottle : bottles) {
            helper.assertTrue(placed.addItem(bottle), "The drink block should accept the test bottle");
        }
        placed.refresh();
        var level = helper.getLevel();
        var pos = helper.absolutePos(BOTTLE);
        var projectile = EntityType.SNOWBALL.create(level);
        level.getBlockState(pos).onProjectileHit(level, level.getBlockState(pos),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false), projectile);
        return onlySplash(helper);
    }

    private static ThrownPotion onlySplash(GameTestHelper helper) {
        var potions = helper.getLevel().getEntitiesOfClass(ThrownPotion.class,
                new AABB(helper.absolutePos(BOTTLE)).inflate(2));
        helper.assertTrue(potions.size() == 1, "Expected one splash, found " + potions.size());
        return potions.get(0);
    }

    private static void assertSplashEffects(GameTestHelper helper, ThrownPotion potion, ItemStack bottle) {
        var actual = PotionUtils.getCustomEffects(potion.getItem());
        var expected = TavernQuality.effects(bottle).stream().filter(entry -> entry.getSecond() >= 1)
                .map(entry -> entry.getFirst()).toList();
        helper.assertTrue(actual.equals(expected), "Splash must carry the same guaranteed effects as drinking " + bottle);
        var drunk = effect("youkaishomecoming:drunk");
        var dose = actual.stream().filter(instance -> instance.getEffect() == drunk).findFirst().orElseThrow();
        helper.assertTrue(dose.getAmplifier() == 3 - QualityUtils.getQuality(bottle).level(),
                "The splash should carry the source quality's drunk amplifier");
    }

    private static MobEffect effect(String id) {
        return ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse(id));
    }
}
