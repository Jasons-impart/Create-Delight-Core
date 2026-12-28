package io.github.jasonsimpart.compat.tetra;

/** Pure formulas for the four core Tetra effects. */
public final class TetraCoreEffectMath {
    private TetraCoreEffectMath() {
    }

    public static boolean hasChargeEnergy(int energy, float efficiency) {
        return energy >= efficiency;
    }

    public static int chargeFlatDamage(int energy, float efficiency, int level) {
        return hasChargeEnergy(energy, efficiency) ? level : 0;
    }

    public static int chargeEnergyAfter(int energy, float efficiency) {
        return hasChargeEnergy(energy, efficiency) ? Math.max(0, energy - (int) efficiency) : energy;
    }

    public static float forstallMultiplier(int level, int countdown) {
        return level > 0 && countdown <= 0 ? level : 1.0F;
    }

    public static int forstallResetTicks(float efficiency) {
        return Math.round(efficiency * 20.0F);
    }

    public static int forstallNextCountdown(int countdown) {
        return countdown > 0 ? countdown - 1 : 0;
    }

    public static boolean forstallPlaysSound(int countdownBeforeDecrement) {
        return countdownBeforeDecrement == 1;
    }

    public static float lifeDrainHeal(int level, float amount) {
        return level > 0 ? (float) (level / 100.0 * amount) : 0.0F;
    }

    public static int fiberProliferationCount(int level, float efficiency, double roll) {
        if (level <= 0) {
            return 0;
        }
        return roll < level / 100.0 ? Math.max(1, (int) efficiency) : 0;
    }
}
