package io.github.jasonsimpart.content.fluid;

import io.github.jasonsimpart.registry.ModDamageTypes;
import io.github.jasonsimpart.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tick-based basin tests. {@code mbd_single} is 16x8x16, large enough for a 7x7x6
 * footprint (5x5 interior + walls, 2-deep fluid) strictly inside the template.
 */
@PrefixGameTestTemplate(false)
public final class FluidBehaviorTests {
    private static final String TEMPLATE = "mbd_single";
    private static final BlockPos CENTER = new BlockPos(8, 2, 8);

    private FluidBehaviorTests() {
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void slimeBouncesFallingEntity(GameTestHelper helper) {
        fillBasin(helper, ModFluids.SLIME.block().get(), 3, 2);
        helper.assertTrue(ModFluids.SLIME.fluidType().get() instanceof SlimeFluidType, "SLIME must use SlimeFluidType");
        LivingEntity pig = helper.spawn(EntityType.PIG, CENTER.offset(0, 1, 0));
        double spawnY = pig.getY();
        pig.setDeltaMovement(0.35, -1.0, 0.15);
        double[] peakY = {spawnY};
        helper.onEachTick(() -> peakY[0] = Math.max(peakY[0], pig.getY()));
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.isAlive(), "slime bounce must leave the pig alive");
            helper.assertTrue(peakY[0] > spawnY + 0.5, "falling slime entity must rebound above spawnY + 0.5");
        });
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void ferrouslimeBouncesFallingItem(GameTestHelper helper) {
        fillBasin(helper, ModFluids.FERROUSLIME.block().get(), 3, 2);
        helper.assertTrue(ModFluids.FERROUSLIME.fluidType().get() instanceof SlimeFluidType, "FERROUSLIME must use SlimeFluidType");
        ItemEntity item = helper.spawnItem(Items.IRON_INGOT, CENTER.offset(0, 2, 0));
        double spawnY = item.getY();
        item.setDeltaMovement(0.2, -0.8, 0.1);
        double[] peakY = {spawnY};
        helper.onEachTick(() -> peakY[0] = Math.max(peakY[0], item.getY()));
        helper.succeedWhen(() -> {
            helper.assertTrue(item.isAlive(), "ferrouslime bounce must leave the item alive");
            helper.assertTrue(item.getDeltaMovement().y > 0.1 || peakY[0] > spawnY + 0.3,
                    "falling ferrouslime item must bounce (vy > 0.1 or peak Y > spawnY + 0.3)");
        });
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void chorusslimeBouncesFallingBoat(GameTestHelper helper) {
        fillBasin(helper, ModFluids.CHORUSSLIME.block().get(), 5, 2);
        FluidType type = ModFluids.CHORUSSLIME.fluidType().get();
        helper.assertTrue(type instanceof SlimeFluidType, "CHORUSSLIME must use SlimeFluidType");
        Boat boat = helper.spawn(EntityType.BOAT, CENTER.offset(0, 2, 0));
        helper.assertTrue(type.supportsBoating(boat), "chorus slime still supports boating");
        double spawnY = boat.getY();
        boat.setDeltaMovement(0.5, -1.0, 0.0);
        double[] peakY = {spawnY};
        helper.onEachTick(() -> peakY[0] = Math.max(peakY[0], boat.getY()));
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(boat.isAlive(), "chorus slime boat must remain intact");
            helper.assertTrue(boat.getDeltaMovement().y > 0.2 || peakY[0] > spawnY + 0.3,
                    "falling chorus slime boat must bounce upward");
            double horizontal = Math.hypot(boat.getDeltaMovement().x, boat.getDeltaMovement().z);
            double vanillaAndSlime = 0.9 * 0.8;
            helper.assertTrue(horizontal > 0.5 * Math.pow(vanillaAndSlime, 12),
                    "boat damping must be once per tick (vanilla 0.9 * slime 0.8), not 0.8^N from supportsBoating scans");
            helper.assertTrue(horizontal < 0.5 * 0.95, "horizontal velocity must damp over 2-3 ticks");
            helper.succeed();
        });
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void nuclearWasteIrradiatesEntity(GameTestHelper helper) {
        fillBasin(helper, ModFluids.NUCLEAR_WASTE.block().get(), 3, 2);
        helper.assertTrue(ModFluids.NUCLEAR_WASTE.fluidType().get() instanceof RadiationFluidType, "NUCLEAR_WASTE must use RadiationFluidType");
        helper.assertTrue(
                ModDamageTypes.radiation(helper.getLevel()).typeHolder().unwrapKey().orElse(null) == ModDamageTypes.RADIATION,
                "radiation damage type must come from the datapack, not magic()");
        LivingEntity golem = helper.spawn(EntityType.IRON_GOLEM, CENTER.offset(0, 1, 0));
        float health = golem.getHealth();
        double spawnY = golem.getY();
        golem.setDeltaMovement(0.2, -0.5, 0.1);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(golem.isAlive(), "radiation should not kill a high-HP golem on the first pulse");
            helper.assertTrue(golem.getHealth() < health, "nuclear waste must damage living entities");
            helper.assertTrue(golem.getDeltaMovement().lengthSqr() > 1.0E-6 || Math.abs(golem.getY() - spawnY) > 0.05,
                    "irradiated entity must still travel instead of freezing");
            var source = golem.getLastDamageSource();
            helper.assertTrue(source != null && source.typeHolder().unwrapKey().orElse(null) == ModDamageTypes.RADIATION,
                    "last damage must be createdelightcore:radiation");
            if (RadiationFluidType.hasIrradiatedEffect()) {
                var effect = BuiltInRegistries.MOB_EFFECT.getHolder(RadiationFluidType.IRRADIATED_EFFECT);
                helper.assertTrue(effect.isPresent() && golem.hasEffect(effect.get()),
                        "irradiated effect must apply when the registry entry exists");
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void nuclearWasteBurnsItem(GameTestHelper helper) {
        fillBasin(helper, ModFluids.NUCLEAR_WASTE.block().get(), 3, 2);
        ItemEntity item = helper.spawnItem(Items.IRON_INGOT, CENTER.offset(0, 1, 0));
        helper.assertTrue(item.isAlive(), "item starts alive");
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(!item.isAlive() || item.isRemoved(), "nuclear waste must corrode dropped items");
            helper.succeed();
        });
    }

    @GameTest(batch = "fluid_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 80)
    public static void nuclearWasteDamagesBoat(GameTestHelper helper) {
        fillBasin(helper, ModFluids.NUCLEAR_WASTE.block().get(), 3, 2);
        Boat boat = helper.spawn(EntityType.BOAT, CENTER.offset(0, 1, 0));
        helper.assertTrue(boat.isAlive(), "boat starts intact");
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(boat.isAlive(), "once-per-interval radiation must not insta-destroy the boat");
            helper.assertTrue(boat.getDamage() > 0.0F, "nuclear waste must damage boats across ticks");
            helper.succeed();
        });
    }

    private static void fillBasin(GameTestHelper helper, LiquidBlock fluid, int interiorSize, int fluidDepth) {
        int half = interiorSize / 2;
        int wall = half + 1;
        for (int dx = -wall; dx <= wall; dx++) {
            for (int dz = -wall; dz <= wall; dz++) {
                helper.setBlock(CENTER.offset(dx, -1, dz), Blocks.STONE);
                boolean interior = Math.abs(dx) <= half && Math.abs(dz) <= half;
                if (interior) {
                    for (int dy = 0; dy < fluidDepth; dy++) {
                        helper.setBlock(CENTER.offset(dx, dy, dz), fluid);
                    }
                } else {
                    for (int dy = 0; dy < fluidDepth + 1; dy++) {
                        helper.setBlock(CENTER.offset(dx, dy, dz), Blocks.STONE);
                    }
                }
            }
        }
    }
}
