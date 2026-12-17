package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Objects;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class WorldLiquorDamageGameTests {
    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tequilaCapsOrdinaryDamage(GameTestHelper helper) {
        int[] amplifiers = {0, 1, 2, 10};
        float[] remainingHealth = {30.0F, 40.0F, 50.0F, 90.0F};
        for (int i = 0; i < amplifiers.length; i++) {
            var victim = target(helper, EntityType.COW, 100.0F, 100.0F);
            victim.addEffect(new MobEffectInstance(effect("tequila"), 200, amplifiers[i]));
            victim.hurt(victim.damageSources().generic(), 95.0F);
            assertHealth(helper, victim, remainingHealth[i], "Tequila amplifier " + amplifiers[i]);
        }
        var victim = target(helper, EntityType.COW, 100.0F, 100.0F);
        victim.addEffect(new MobEffectInstance(effect("tequila"), 200, 2));
        victim.hurt(victim.damageSources().generic(), 12.0F);
        assertHealth(helper, victim, 88.0F, "An ordinary hit below the cap");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tequilaSkipsInvulnerabilityBypassingDamage(GameTestHelper helper) {
        var voidVictim = target(helper, EntityType.COW, 100.0F, 100.0F);
        voidVictim.addEffect(new MobEffectInstance(effect("tequila"), 200, 2));
        voidVictim.hurt(voidVictim.damageSources().fellOutOfWorld(), 90.0F);
        assertHealth(helper, voidVictim, 10.0F, "Void damage");

        var killVictim = target(helper, EntityType.COW, 100.0F, 100.0F);
        killVictim.addEffect(new MobEffectInstance(effect("tequila"), 200, 2));
        killVictim.kill();
        helper.assertTrue(!killVictim.isAlive(), "The generic kill damage must remain lethal");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void beheadingUsesBossTagAndMaximumHealth(GameTestHelper helper) {
        var attacker = target(helper, EntityType.COW, 10.0F, 10.0F);
        // The original chance exceeds 100% at amplifier 33, so this exercises the proc deterministically.
        attacker.addEffect(new MobEffectInstance(effect("beheading"), 200, 33));
        var attack = attacker.damageSources().mobAttack(attacker);

        var boss = target(helper, EntityType.WARDEN, 100.0F, 80.0F);
        boss.hurt(attack, 1.0F);
        assertHealth(helper, boss, 72.0F, "A tagged boss below the maximum-health threshold");
        assertProtectedMarkersCleared(helper, boss);

        var highHealth = target(helper, EntityType.COW, 201.0F, 150.0F);
        highHealth.hurt(attack, 1.0F);
        assertHealth(helper, highHealth, 135.0F, "An untagged entity above the maximum-health threshold");
        assertProtectedMarkersCleared(helper, highHealth);

        var ordinary = target(helper, EntityType.ZOMBIE, 200.0F, 200.0F);
        ordinary.hurt(attack, 1.0F);
        helper.assertTrue(!ordinary.isAlive(), "An untagged entity at exactly 200 maximum health is beheaded");
        helper.succeed();
    }

    private static MobEffect effect(String path) {
        return Objects.requireNonNull(ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("kaleidoscope_world_liquor", path)));
    }

    private static LivingEntity target(GameTestHelper helper, EntityType<? extends LivingEntity> type, float maxHealth, float health) {
        var entity = Objects.requireNonNull(type.create(helper.getLevel()));
        Objects.requireNonNull(entity.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(maxHealth);
        entity.setHealth(health);
        return entity;
    }

    private static void assertHealth(GameTestHelper helper, LivingEntity entity, float expected, String caseName) {
        helper.assertTrue(Math.abs(entity.getHealth() - expected) < 0.001F,
                caseName + " should leave " + expected + " health, got " + entity.getHealth());
    }

    private static void assertProtectedMarkersCleared(GameTestHelper helper, LivingEntity entity) {
        var data = entity.getPersistentData();
        helper.assertTrue(!data.contains("kaleidoscope_world_liquor_beheading_processing")
                        && !data.contains("kaleidoscope_world_liquor_beheaded"),
                "A protected target must have neither a processing marker nor a head-drop marker after the attack");
    }
}
