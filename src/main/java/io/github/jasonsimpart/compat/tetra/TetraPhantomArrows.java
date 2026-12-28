package io.github.jasonsimpart.compat.tetra;

import io.github.jasonsimpart.content.entity.PhantomArrowEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/** Spawns legacy phantom_rain / phantom_persuit PhantomArrowEntity volleys. */
public final class TetraPhantomArrows {
    private TetraPhantomArrows() {
    }

    public static void spawnRain(ServerLevel level, Player player, Entity target, float damage, int count) {
        spawnVolley(level, player, target, damage, count, 0);
    }

    /** Legacy Phantom.execute mode 2 geometry/timing for combined phantom_rain + phantom_persuit volleys. */
    public static void spawnCombined(ServerLevel level, Player player, Entity target, float damage, int count) {
        spawnVolley(level, player, target, damage, count, 2);
    }

    private static void spawnVolley(ServerLevel level, Player player, Entity target, float damage, int count, int tickMultiplier) {
        BlockPos sky = skyPos(level, target, 15, 4);
        if (sky == null) {
            return;
        }
        for (int j = 0; j < count; j++) {
            PhantomArrowEntity arrow = new PhantomArrowEntity(level, player);
            arrow.setPhantomArrowTick(j * tickMultiplier);
            arrow.setPhantomArrowImmu(true);
            arrow.setPhantomArrowDamage(damage);
            arrow.setPhantomArrowTrigger(false);
            Vec3 pos = randomAround(level, sky, 8.0F, 2.0F);
            int tries = 0;
            while (tries < 6 && !level.isEmptyBlock(blockPos(pos)) && level.getFluidState(blockPos(pos)).isEmpty()) {
                tries++;
                pos = randomAround(level, sky, 8.0F, 2.0F);
            }
            if (!level.isEmptyBlock(blockPos(pos)) && level.getFluidState(blockPos(pos)).isEmpty()) {
                continue;
            }
            arrow.setPos(pos.x, pos.y, pos.z);
            Vec3 aim = target.getEyePosition().subtract(pos);
            float randomness = 5.0F + level.getRandom().nextFloat() * 10.0F;
            if (level.getRandom().nextFloat() < 0.5F) {
                randomness = level.getRandom().nextFloat();
            }
            arrow.shoot(aim.x, aim.y, aim.z, 0.01F, randomness);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
        }
    }

    public static void spawnPursuitRound(ServerLevel level, Player player, Entity target, float damage, int count) {
        BlockPos sky = skyPos(level, target, 4, 0);
        if (sky == null) {
            return;
        }
        for (int j = 0; j < count; j++) {
            PhantomArrowEntity arrow = new PhantomArrowEntity(level, player);
            arrow.setPhantomArrowTick(20);
            arrow.setPhantomArrowImmu(true);
            arrow.setPhantomArrowDamage(damage);
            arrow.setPhantomArrowTrigger(false);
            Vec3 pos = randomAround(level, sky, 4.0F, 2.0F);
            int tries = 0;
            while (tries < 10 && !level.isEmptyBlock(blockPos(pos)) && level.getFluidState(blockPos(pos)).isEmpty()) {
                tries++;
                pos = randomAround(level, sky, 4.0F, 2.0F);
            }
            if (!level.isEmptyBlock(blockPos(pos)) && level.getFluidState(blockPos(pos)).isEmpty()) {
                continue;
            }
            arrow.setPos(pos.x, pos.y, pos.z);
            Vec3 aim = target.getEyePosition().subtract(pos);
            arrow.shoot(aim.x, aim.y, aim.z, 0.015F, 0.0F);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
        }
    }

    private static BlockPos skyPos(ServerLevel level, Entity target, int maxFallHeight, int minHeight) {
        BlockPos pos = blockPos(target.getEyePosition());
        int k = 0;
        while (pos.getY() < level.getMaxBuildHeight() && level.isEmptyBlock(pos) && k < maxFallHeight) {
            pos = pos.above();
            k++;
        }
        if (minHeight > 0 && k < minHeight) {
            return null;
        }
        return pos;
    }

    private static Vec3 randomAround(ServerLevel level, BlockPos base, float halfXZ, float halfY) {
        return new Vec3(
                base.getX() + level.getRandom().nextFloat() * (halfXZ * 2.0F) - halfXZ,
                base.getY() + level.getRandom().nextFloat() * (halfY * 2.0F) - halfY,
                base.getZ() + level.getRandom().nextFloat() * (halfXZ * 2.0F) - halfXZ);
    }

    private static BlockPos blockPos(Vec3 vec) {
        return new BlockPos((int) Math.round(vec.x), (int) Math.round(vec.y), (int) Math.round(vec.z));
    }
}
