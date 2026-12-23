package io.github.jasonsimpart.content.fluid;

import io.github.jasonsimpart.registry.ModDamageTypes;
import io.github.jasonsimpart.util.ModIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Nuclear waste radiation, matching {@code origin/1.20.1} {@code RadiationFluidType}
 * with optional {@code alexscavesup} lookups that never crash when the mod is absent.
 */
public class RadiationFluidType extends FluidType {
    public static final float HORIZONTAL_SLOWDOWN = 0.6F;
    public static final float VERTICAL_SLOWDOWN = 1.0F;
    public static final float RADIATION_DAMAGE = 4.0F;
    public static final int IRRADIATED_DURATION_TICKS = 6000;
    public static final int IRRADIATED_AMPLIFIER = 4;
    public static final float ACID_BURN_VOLUME = 2.0F;
    public static final float ACID_BURN_PITCH = 1.0F;
    public static final ResourceLocation IRRADIATED_EFFECT =
            ResourceLocation.fromNamespaceAndPath(ModIds.ALEXSCAVES, "irradiated");
    public static final ResourceLocation ACID_BURN_SOUND =
            ResourceLocation.fromNamespaceAndPath(ModIds.ALEXSCAVES, "acid_burn");
    public static final ResourceLocation ACID_SUBMERGE_SOUND =
            ResourceLocation.fromNamespaceAndPath(ModIds.ALEXSCAVES, "acid_submerge");
    public static final ResourceLocation ACID_UNSUBMERGE_SOUND =
            ResourceLocation.fromNamespaceAndPath(ModIds.ALEXSCAVES, "acid_unsubmerge");

    public RadiationFluidType(Properties properties) {
        super(properties);
    }

    public static double[] slowdown(double x, double y, double z) {
        return new double[]{x * HORIZONTAL_SLOWDOWN, y * VERTICAL_SLOWDOWN, z * HORIZONTAL_SLOWDOWN};
    }

    public static boolean hasIrradiatedEffect() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(IRRADIATED_EFFECT).isPresent();
    }

    public static boolean hasAcidBurnSound() {
        return BuiltInRegistries.SOUND_EVENT.getOptional(ACID_BURN_SOUND).isPresent();
    }

    public static void applyIrradiatedEffect(LivingEntity entity) {
        BuiltInRegistries.MOB_EFFECT.getHolder(IRRADIATED_EFFECT).ifPresent(effect ->
                entity.addEffect(new MobEffectInstance(effect, IRRADIATED_DURATION_TICKS, IRRADIATED_AMPLIFIER)));
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        Vec3 vec3 = entity.getDeltaMovement();
        entity.setDeltaMovement(SlimeFluidType.vec(slowdown(vec3.x, vec3.y, vec3.z)));
        return false;
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        super.setItemMovement(entity);
        Level level = entity.level();
        if (level.isClientSide()) {
            return;
        }
        if (entity.hurt(ModDamageTypes.radiation(level), RADIATION_DAMAGE)) {
            BuiltInRegistries.SOUND_EVENT.getOptional(ACID_BURN_SOUND).ifPresent(sound ->
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.BLOCKS,
                            ACID_BURN_VOLUME, ACID_BURN_PITCH));
        }
    }

    @Override
    public boolean supportsBoating(Boat boat) {
        return super.supportsBoating(boat);
    }
}
