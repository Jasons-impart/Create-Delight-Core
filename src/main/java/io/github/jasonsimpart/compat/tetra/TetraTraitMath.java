package io.github.jasonsimpart.compat.tetra;

/** Pure formulas for the legacy vvaddon Tetra traits. */
public final class TetraTraitMath {
    public static final double LOW_BLOOD_THRESHOLD = 0.3;
    public static final double HIGH_BLOOD_THRESHOLD = 0.8;
    public static final float BLOOD_BONUS = 0.2F;
    public static final float CERTUS_CHARGE_BONUS = 0.5F;
    public static final float COMBO_STEP = 0.03F;
    public static final int COMBO_MAX = 5;
    public static final double HEIGHT_LIMIT = 5.0;
    public static final double SNIPER_MAX_DISTANCE = 50.0;
    public static final double HITAWAY_VERTICAL = 0.4;
    public static final int HOMOLOGY_MAX_COUNT = 64;
    public static final double HOMOLOGY_REPAIR_PER_ITEM = 0.025;

    private TetraTraitMath() {
    }

    public static float bloodLowBonus(double health, double maxHealth) {
        if (maxHealth <= 0.0) {
            return 0.0F;
        }
        return health / maxHealth < LOW_BLOOD_THRESHOLD ? BLOOD_BONUS : 0.0F;
    }

    public static float bloodFullBonus(double health, double maxHealth) {
        if (maxHealth <= 0.0) {
            return 0.0F;
        }
        return health / maxHealth > HIGH_BLOOD_THRESHOLD ? BLOOD_BONUS : 0.0F;
    }

    public static float heightBonus(double playerY, double targetY) {
        double dy = Math.max(-HEIGHT_LIMIT, Math.min(HEIGHT_LIMIT, playerY - targetY));
        return (float) (1.0 + dy / 10.0);
    }

    public static float sniperBonus(double distance) {
        double d = Math.min(distance, SNIPER_MAX_DISTANCE);
        if (d >= 30.0) {
            return (float) (d / 25.0);
        }
        if (d >= 10.0) {
            return (float) (0.9 + d / 100.0);
        }
        return (float) (0.5 + d / 20.0);
    }

    public static float comboBonus(int count) {
        return count * COMBO_STEP;
    }

    public static int nextComboCount(int count) {
        return Math.min(count + 1, COMBO_MAX);
    }

    public static double[] hitawayVelocity(double targetX, double targetZ, double otherX, double otherZ) {
        double dx = targetX - otherX;
        double dz = targetZ - otherZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 1e-4) {
            return new double[]{0.0, HITAWAY_VERTICAL, 0.0};
        }
        double strength = 2.0 / Math.max(1.0, distance);
        return new double[]{-strength * dx / distance, HITAWAY_VERTICAL, -strength * dz / distance};
    }

    public static double expMultiplier(int tier) {
        return switch (tier) {
            case 1 -> 0.2;
            case 2 -> 0.5;
            case 3 -> 1.0;
            default -> 0.0;
        };
    }

    public static int expBonus(int xpReward, double multiplier) {
        return (int) Math.ceil(xpReward * multiplier);
    }

    public static int steppedEffectAmplifier(int currentAmplifier, int maxAmplifier) {
        return currentAmplifier >= maxAmplifier ? -1 : currentAmplifier + 1;
    }

    public static int homologyRepair(int count) {
        int capped = Math.min(count, HOMOLOGY_MAX_COUNT);
        return (int) Math.floor(HOMOLOGY_REPAIR_PER_ITEM * capped);
    }

    public static float lastActiveBonus(double[] bonuses, boolean[] active) {
        double bonus = 0.0;
        for (int i = 0; i < Math.min(bonuses.length, active.length); i++) {
            if (active[i]) {
                bonus = bonuses[i];
            }
        }
        return (float) bonus;
    }

    public static float finalDamageMultiplier(float bonus) {
        return 1.0F + bonus;
    }

    public static double pointSegmentDistance(double px, double py, double pz,
                                              double ax, double ay, double az,
                                              double bx, double by, double bz) {
        double abx = bx - ax;
        double aby = by - ay;
        double abz = bz - az;
        double lengthSquared = abx * abx + aby * aby + abz * abz;
        if (lengthSquared < 1e-12) {
            return Math.sqrt((px - ax) * (px - ax) + (py - ay) * (py - ay) + (pz - az) * (pz - az));
        }
        double t = ((px - ax) * abx + (py - ay) * aby + (pz - az) * abz) / lengthSquared;
        t = Math.max(0.0, Math.min(1.0, t));
        double cx = ax + t * abx;
        double cy = ay + t * aby;
        double cz = az + t * abz;
        return Math.sqrt((px - cx) * (px - cx) + (py - cy) * (py - cy) + (pz - cz) * (pz - cz));
    }
}
