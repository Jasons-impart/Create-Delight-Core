package io.github.jasonsimpart.content.fluid;

import io.github.jasonsimpart.util.ModIds;

/**
 * Plain Java checks for slime bounce, radiation helpers, and tick-interval math.
 * Does not start Minecraft.
 */
public final class FluidBehaviorUnitTests {
    private FluidBehaviorUnitTests() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        slimeEntityBelowThreshold();
        slimeEntityAboveThreshold();
        slimeItemBelowThreshold();
        slimeItemAboveThreshold();
        slimeBoatBelowThreshold();
        slimeBoatAboveThreshold();
        slimeThresholdEdge();
        radiationSlowdown();
        radiationConstants();
        helperEdgeCases();
        eventTickHelpers();
        effectiveBoatVerticalVelocity();
        System.out.println("Fluid behavior helpers: 12 scenarios passed");
    }

    private static void slimeEntityBelowThreshold() {
        double[] bounced = SlimeFluidType.bounceEntity(0.5, -0.8, -0.25);
        equal(0.8 * 0.5, bounced[0], "entity bounce x");
        equal(-0.8F * -0.8, bounced[1], "entity bounce y");
        equal(0.8 * -0.25, bounced[2], "entity bounce z");
    }

    private static void slimeEntityAboveThreshold() {
        double[] kept = SlimeFluidType.bounceEntity(0.5, -0.2, -0.25);
        equal(0.5, kept[0], "entity rest x");
        equal(-0.2, kept[1], "entity rest y");
        equal(-0.25, kept[2], "entity rest z");
    }

    private static void slimeItemBelowThreshold() {
        double[] bounced = SlimeFluidType.bounceItem(0.5, -0.8, -0.25);
        equal(0.8 * 0.5, bounced[0], "item bounce x");
        equal(-0.6F * -0.8, bounced[1], "item bounce y");
        equal(0.8 * -0.25, bounced[2], "item bounce z");
    }

    private static void slimeItemAboveThreshold() {
        double[] kept = SlimeFluidType.bounceItem(-0.4, -0.1, 1.2);
        equal(-0.4, kept[0], "item rest x");
        equal(-0.1, kept[1], "item rest y");
        equal(1.2, kept[2], "item rest z");
    }

    private static void slimeBoatBelowThreshold() {
        double[] bounced = SlimeFluidType.bounceBoat(0.5, -0.8, -0.25);
        equal(0.8 * 0.5, bounced[0], "boat bounce x");
        equal(-0.8F * -0.8, bounced[1], "boat bounce y");
        equal(0.8 * -0.25, bounced[2], "boat bounce z");
    }

    private static void slimeBoatAboveThreshold() {
        double[] damped = SlimeFluidType.bounceBoat(0.5, 0.1, -0.25);
        equal(0.8 * 0.5, damped[0], "boat damp x");
        equal(0.1, damped[1], "boat damp keeps y");
        equal(0.8 * -0.25, damped[2], "boat damp z");
        double x = 0.5;
        double expected = 0.5;
        for (int tick = 0; tick < 5; tick++) {
            x = SlimeFluidType.bounceBoat(x, 0.1, 0.0)[0];
            expected *= 0.8;
        }
        equal(expected, x, "once-per-tick boat damping is 0.8^ticks, not 0.8^(N scans)");
    }

    private static void slimeThresholdEdge() {
        if (SlimeFluidType.shouldBounce(SlimeFluidType.BOUNCE_THRESHOLD)) {
            throw new AssertionError("y == -(double)0.4F must not bounce");
        }
        if (SlimeFluidType.shouldBounce(-0.4)) {
            throw new AssertionError("exact double -0.4 is above the 0.4F threshold");
        }
        if (!SlimeFluidType.shouldBounce(-0.41)) {
            throw new AssertionError("y = -0.41 must bounce");
        }
        double[] atThreshold = SlimeFluidType.bounceEntity(1.0, SlimeFluidType.BOUNCE_THRESHOLD, 1.0);
        equal(1.0, atThreshold[0], "entity at threshold keeps x");
        equal(SlimeFluidType.BOUNCE_THRESHOLD, atThreshold[1], "entity at threshold keeps y");
        double[] boatAtThreshold = SlimeFluidType.bounceBoat(1.0, SlimeFluidType.BOUNCE_THRESHOLD, 1.0);
        equal(0.8, boatAtThreshold[0], "boat at threshold still damps x");
        equal(SlimeFluidType.BOUNCE_THRESHOLD, boatAtThreshold[1], "boat at threshold keeps y");
    }

    private static void radiationSlowdown() {
        double[] slowed = RadiationFluidType.slowdown(1.0, -0.5, -2.0);
        equal(1.0 * 0.6F, slowed[0], "radiation x");
        equal(-0.5 * 1.0F, slowed[1], "radiation y");
        equal(-2.0 * 0.6F, slowed[2], "radiation z");
        double[] still = RadiationFluidType.slowdown(0.0, 0.0, 0.0);
        equal(0.0, still[0], "zero x");
        equal(0.0, still[1], "zero y");
        equal(0.0, still[2], "zero z");
    }

    private static void radiationConstants() {
        equalFloat(0.6F, RadiationFluidType.HORIZONTAL_SLOWDOWN, "horizontal slowdown");
        equalFloat(1.0F, RadiationFluidType.VERTICAL_SLOWDOWN, "vertical slowdown");
        equalFloat(4.0F, RadiationFluidType.RADIATION_DAMAGE, "radiation damage");
        equal(6000, RadiationFluidType.IRRADIATED_DURATION_TICKS, "irradiated duration");
        equal(4, RadiationFluidType.IRRADIATED_AMPLIFIER, "irradiated amplifier");
        equalString(ModIds.ALEXSCAVES + ":irradiated", RadiationFluidType.IRRADIATED_EFFECT.toString(), "irradiated id");
        equalString(ModIds.ALEXSCAVES + ":acid_burn", RadiationFluidType.ACID_BURN_SOUND.toString(), "acid burn id");
        equalString(ModIds.ALEXSCAVES + ":acid_submerge", RadiationFluidType.ACID_SUBMERGE_SOUND.toString(), "acid submerge id");
        equalString(ModIds.ALEXSCAVES + ":acid_unsubmerge", RadiationFluidType.ACID_UNSUBMERGE_SOUND.toString(), "acid unsubmerge id");
    }

    private static void helperEdgeCases() {
        double[] negative = SlimeFluidType.bounceEntity(-2.0, -1.0, 2.0);
        equal(0.8 * -2.0, negative[0], "negative x bounce");
        equal(-0.8F * -1.0, negative[1], "fast fall bounce y");
        double[] itemRest = SlimeFluidType.bounceItem(0.0, 0.0, 0.0);
        equal(0.0, itemRest[1], "zero item y");
        if (SlimeFluidType.shouldBounce(Double.NaN)) {
            throw new AssertionError("NaN must not bounce");
        }
        if (!SlimeFluidType.shouldBounce(Double.NEGATIVE_INFINITY)) {
            throw new AssertionError("negative infinity must bounce");
        }
        double[] radiationUp = RadiationFluidType.slowdown(-3.0, 4.0, 5.0);
        equal(-3.0 * 0.6F, radiationUp[0], "negative radiation x");
        equal(4.0 * 1.0F, radiationUp[1], "upward radiation y");
    }

    private static void eventTickHelpers() {
        equal(10, FluidBehaviorEvents.RADIATION_DAMAGE_INTERVAL_TICKS, "radiation interval");
        if (!FluidBehaviorEvents.shouldDealRadiationThisTick(0)) {
            throw new AssertionError("tick 0 must apply radiation");
        }
        if (FluidBehaviorEvents.shouldDealRadiationThisTick(1)) {
            throw new AssertionError("tick 1 must not apply radiation");
        }
        if (!FluidBehaviorEvents.shouldDealRadiationThisTick(10)) {
            throw new AssertionError("tick 10 must apply radiation");
        }
        if (FluidBehaviorEvents.shouldDealRadiationThisTick(-1)) {
            throw new AssertionError("negative ticks must floor-mod, not crash, and skip unless aligned");
        }
        if (!FluidBehaviorEvents.shouldDealRadiationThisTick(-10)) {
            throw new AssertionError("floorMod(-10, 10) == 0 must apply radiation");
        }
        if (FluidBehaviorEvents.isSlimeFluid(null) || FluidBehaviorEvents.isRadiationFluid(null)) {
            throw new AssertionError("null fluid types are not slime or radiation");
        }
    }

    private static void effectiveBoatVerticalVelocity() {
        equal(-1.0, FluidBehaviorEvents.effectiveBoatVerticalVelocity(0.0, -1.0),
                "pre-tick falling y wins over post-tick zero from floatBoat");
        equal(-0.5, FluidBehaviorEvents.effectiveBoatVerticalVelocity(-0.5, -0.2),
                "more negative post-tick y is kept");
        equal(0.1, FluidBehaviorEvents.effectiveBoatVerticalVelocity(0.1, null),
                "null pre-tick y keeps post-tick y");
        equal(-2.0, FluidBehaviorEvents.effectiveBoatVerticalVelocity(-2.0, -2.0),
                "equal pre and post y");
        equal(-0.4, FluidBehaviorEvents.effectiveBoatVerticalVelocity(0.3, -0.4),
                "pre bounce threshold is preserved when post is upward");
    }

    private static void equal(double expected, double actual, String message) {
        if (Double.doubleToLongBits(expected) != Double.doubleToLongBits(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equal(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equalFloat(float expected, float actual, String message) {
        if (Float.floatToIntBits(expected) != Float.floatToIntBits(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void equalString(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
