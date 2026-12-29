package io.github.jasonsimpart.compat.tetra;

import net.minecraft.nbt.CompoundTag;

/** Pure math and {@link CompoundTag} helpers for the charge-only FE capability. */
public final class TetraChargeMath {
    public static final int CAPACITY = 1_000_000;
    public static final String ENERGY_KEY = "energy";
    public static final String MAX_ENERGY_KEY = "maxEnergy";

    private TetraChargeMath() {
    }

    public static int getEnergy(CompoundTag tag) {
        if (tag == null) {
            return 0;
        }
        return clamp(tag.getInt(ENERGY_KEY), 0, CAPACITY);
    }

    public static int getMaxEnergy(CompoundTag tag) {
        return CAPACITY;
    }

    public static int ensureMaxEnergy(CompoundTag tag) {
        if (tag != null && tag.getInt(MAX_ENERGY_KEY) != CAPACITY) {
            tag.putInt(MAX_ENERGY_KEY, CAPACITY);
        }
        return CAPACITY;
    }

    public static int receive(CompoundTag tag, int maxReceive, boolean simulate) {
        if (tag == null || maxReceive <= 0) {
            return 0;
        }
        int stored = clamp(tag.getInt(ENERGY_KEY), 0, CAPACITY);
        int accepted = Math.min(maxReceive, CAPACITY - stored);
        if (!simulate) {
            ensureMaxEnergy(tag);
            if (accepted > 0) {
                tag.putInt(ENERGY_KEY, stored + accepted);
            }
        }
        return accepted;
    }

    public static int extract(CompoundTag tag, int maxExtract, boolean simulate) {
        return 0;
    }

    public static boolean canExtract() {
        return false;
    }

    public static boolean canReceive() {
        return true;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
