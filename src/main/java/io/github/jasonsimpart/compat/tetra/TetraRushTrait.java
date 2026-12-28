package io.github.jasonsimpart.compat.tetra;

import io.github.jasonsimpart.registry.ModSoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Legacy vvaddon rush / 居合连斩 trait. */
public final class TetraRushTrait {
    public static final double RUSH_DISTANCE = 10.0;
    public static final float RUSH_DAMAGE = 10.0F;
    public static final int RUSH_COOLDOWN_TICKS = 40;
    private static final double COLLISION_EPSILON = 0.001;

    private TetraRushTrait() {
    }

    public static void execute(ServerLevel level, Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        Vec3 begin = player.getPosition(1.0F).add(0.0, 0.25, 0.0);
        Vec3 direction = player.getViewVector(1.0F);
        Trail trail = getTrail(level, player, begin, direction);
        player.getCooldowns().addCooldown(stack.getItem(), RUSH_COOLDOWN_TICKS);
        damageEntities(level, player, trail);
        spawnTrailParticles(level, trail);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.KATANA_RUSH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.teleportTo(trail.end.x, trail.end.y, trail.end.z);
    }

    private static Trail getTrail(ServerLevel level, Player player, Vec3 begin, Vec3 direction) {
        List<Vec3> points = new ArrayList<>();
        points.add(begin);
        Vec3 fullTarget = begin.add(direction.scale(RUSH_DISTANCE));
        Vec3 first = clip(level, player, begin, fullTarget);
        points.add(first);
        if (first.distanceTo(fullTarget) >= COLLISION_EPSILON) {
            Vec3 dir = nudgeDirection(direction, first);
            double remaining = fullTarget.distanceTo(first);
            Vec3 secondTarget = first.add(dir.scale(remaining));
            Vec3 second = clip(level, player, first, secondTarget);
            points.add(second);
            if (second.distanceTo(secondTarget) >= COLLISION_EPSILON) {
                dir = nudgeDirection(dir, second);
                remaining = secondTarget.distanceTo(second);
                Vec3 thirdTarget = second.add(dir.scale(remaining));
                points.add(clip(level, player, second, thirdTarget));
            }
        }
        return new Trail(points);
    }

    private static Vec3 clip(ServerLevel level, Player player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    private static Vec3 nudgeDirection(Vec3 direction, Vec3 hit) {
        float xRemainder = Mth.abs((float) hit.x) % 1.0F;
        if (xRemainder > 0.9999F || xRemainder < 0.0001F) {
            direction = direction.multiply(-0.01, 1.0, 1.0);
        }
        float yRemainder = Mth.abs((float) hit.y) % 1.0F;
        if (yRemainder > 0.9999F || yRemainder < 0.0001F) {
            direction = direction.multiply(1.0, -0.01, 1.0);
        }
        float zRemainder = Mth.abs((float) hit.z) % 1.0F;
        if (zRemainder > 0.9999F || zRemainder < 0.0001F) {
            direction = direction.multiply(1.0, 1.0, -0.01);
        }
        return direction;
    }

    private static void damageEntities(ServerLevel level, Player player, Trail trail) {
        AABB area = player.getBoundingBox().inflate(RUSH_DISTANCE);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, candidate -> candidate != player && candidate.isAlive())) {
            if (trailDistance(trail.points, victim.getPosition(1.0F)) <= victim.getBbWidth() + 0.6) {
                victim.hurt(player.damageSources().playerAttack(player), RUSH_DAMAGE);
            }
        }
    }

    private static double trailDistance(List<Vec3> points, Vec3 point) {
        double closest = Double.MAX_VALUE;
        for (int i = 0; i < points.size() - 1; i++) {
            Vec3 a = points.get(i);
            Vec3 b = points.get(i + 1);
            closest = Math.min(closest, TetraTraitMath.pointSegmentDistance(point.x, point.y, point.z, a.x, a.y, a.z, b.x, b.y, b.z));
        }
        return closest;
    }

    private static void spawnTrailParticles(ServerLevel level, Trail trail) {
        for (int i = 0; i < trail.points.size() - 1; i++) {
            Vec3 a = trail.points.get(i);
            Vec3 b = trail.points.get(i + 1);
            double length = a.distanceTo(b);
            int count = Math.max(1, Mth.ceil(length * 4.0));
            for (int step = 0; step <= count; step++) {
                double t = step / (double) count;
                Vec3 pos = a.add(b.subtract(a).scale(t));
                level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.0, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private record Trail(List<Vec3> points, Vec3 end) {
        private Trail(List<Vec3> points) {
            this(List.copyOf(points), points.get(points.size() - 1));
        }
    }
}
