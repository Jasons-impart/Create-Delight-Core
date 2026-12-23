package io.github.jasonsimpart.content.fluid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Slime, ferrous slime and chorus slime bounce. Velocity math matches
 * {@code origin/1.20.1} {@code SlimeFluidType}. Helpers stay free of entity
 * state so offline unit tests can cover every threshold.
 */
public class SlimeFluidType extends FluidType {
    /** Same bound as {@code y < -(double) 0.4F} on 1.20.1. */
    public static final double BOUNCE_THRESHOLD = -(double) 0.4F;
    public static final double HORIZONTAL_SCALE = 0.8;
    public static final float ENTITY_VERTICAL_SCALE = -0.8F;
    public static final float ITEM_VERTICAL_SCALE = -0.6F;
    public static final float BOAT_VERTICAL_SCALE = -0.8F;

    public SlimeFluidType(Properties properties) {
        super(properties);
    }

    public static boolean shouldBounce(double y) {
        return y < BOUNCE_THRESHOLD;
    }

    public static double[] bounceEntity(double x, double y, double z) {
        if (shouldBounce(y)) {
            return new double[]{HORIZONTAL_SCALE * x, ENTITY_VERTICAL_SCALE * y, HORIZONTAL_SCALE * z};
        }
        return new double[]{x, y, z};
    }

    public static double[] bounceItem(double x, double y, double z) {
        if (shouldBounce(y)) {
            return new double[]{HORIZONTAL_SCALE * x, ITEM_VERTICAL_SCALE * y, HORIZONTAL_SCALE * z};
        }
        return new double[]{x, y, z};
    }

    public static double[] bounceBoat(double x, double y, double z) {
        if (shouldBounce(y)) {
            return new double[]{HORIZONTAL_SCALE * x, BOAT_VERTICAL_SCALE * y, HORIZONTAL_SCALE * z};
        }
        return new double[]{HORIZONTAL_SCALE * x, y, HORIZONTAL_SCALE * z};
    }

    static Vec3 vec(double[] components) {
        return new Vec3(components[0], components[1], components[2]);
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        Vec3 vec3 = entity.getDeltaMovement();
        if (shouldBounce(vec3.y)) {
            entity.resetFallDistance();
        }
        entity.setDeltaMovement(vec(bounceEntity(vec3.x, vec3.y, vec3.z)));
        return false;
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        Vec3 vec3 = entity.getDeltaMovement();
        if (shouldBounce(vec3.y)) {
            entity.setDeltaMovement(vec(bounceItem(vec3.x, vec3.y, vec3.z)));
            return;
        }
        super.setItemMovement(entity);
    }

    @Override
    public boolean supportsBoating(Boat boat) {
        return super.supportsBoating(boat);
    }
}
