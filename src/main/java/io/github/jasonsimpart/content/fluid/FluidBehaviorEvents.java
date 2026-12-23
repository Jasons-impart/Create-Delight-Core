package io.github.jasonsimpart.content.fluid;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.registry.ModDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.IdentityHashMap;

/**
 * Once-per-tick slime boat bounce and nuclear-waste damage. {@code FluidType.move}
 * only adjusts living velocity; server players never run {@code LivingEntity.travel}.
 */
@EventBusSubscriber(modid = CreateDelightCore.MODID)
public final class FluidBehaviorEvents {
    /** Matches living invulnerability so boats are not shredded by repeated scans. */
    public static final int RADIATION_DAMAGE_INTERVAL_TICKS = 10;

    private static final ThreadLocal<IdentityHashMap<Boat, Double>> PRE_TICK_BOAT_Y =
            ThreadLocal.withInitial(IdentityHashMap::new);

    private FluidBehaviorEvents() {
    }

    public static boolean isSlimeFluid(FluidType type) {
        return type instanceof SlimeFluidType;
    }

    public static boolean isRadiationFluid(FluidType type) {
        return type instanceof RadiationFluidType;
    }

    public static boolean shouldSimulateBoatPhysics(Boat boat) {
        return boat.isControlledByLocalInstance();
    }

    public static boolean shouldDealRadiationThisTick(long gameTime) {
        return Math.floorMod(gameTime, RADIATION_DAMAGE_INTERVAL_TICKS) == 0;
    }

    /**
     * {@code Boat.floatBoat} and floor collisions can zero {@code deltaMovement.y}
     * before {@code EntityTickEvent.Post}. Prefer the more negative pre-tick value
     * so falling boats still bounce.
     */
    public static double effectiveBoatVerticalVelocity(double postY, Double preY) {
        return preY != null ? Math.min(postY, preY) : postY;
    }

    @SubscribeEvent
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Boat boat
                && shouldSimulateBoatPhysics(boat)
                && SlimeFluidType.shouldBounce(boat.getDeltaMovement().y)) {
            PRE_TICK_BOAT_Y.get().put(boat, boat.getDeltaMovement().y);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity instanceof Boat boat) {
            tickBoat(boat);
            return;
        }
        if (!entity.level().isClientSide() && entity instanceof LivingEntity living) {
            tickLivingRadiation(living);
        }
    }

    private static void tickBoat(Boat boat) {
        Double preY = PRE_TICK_BOAT_Y.get().remove(boat);
        if (shouldSimulateBoatPhysics(boat) && boat.isInFluidType(FluidBehaviorEvents::touchingSlime)) {
            Vec3 velocity = boat.getDeltaMovement();
            double effectiveY = effectiveBoatVerticalVelocity(velocity.y, preY);
            boat.setDeltaMovement(SlimeFluidType.vec(SlimeFluidType.bounceBoat(velocity.x, effectiveY, velocity.z)));
        }
        if (!boat.level().isClientSide()
                && shouldDealRadiationThisTick(boat.tickCount)
                && boat.isInFluidType(FluidBehaviorEvents::touchingRadiation)) {
            boat.hurt(ModDamageTypes.radiation(boat.level()), RadiationFluidType.RADIATION_DAMAGE);
        }
    }

    private static void tickLivingRadiation(LivingEntity living) {
        if (!shouldDealRadiationThisTick(living.tickCount) || !living.isInFluidType(FluidBehaviorEvents::touchingRadiation)) {
            return;
        }
        DamageSource source = ModDamageTypes.radiation(living.level());
        if (living.isSpectator() || living.isInvulnerableTo(source)) {
            return;
        }
        if (living.hurt(source, RadiationFluidType.RADIATION_DAMAGE)) {
            RadiationFluidType.applyIrradiatedEffect(living);
        }
    }

    private static boolean touchingSlime(FluidType type, Double height) {
        return isSlimeFluid(type) && height > 0.0;
    }

    private static boolean touchingRadiation(FluidType type, Double height) {
        return isRadiationFluid(type) && height > 0.0;
    }
}
