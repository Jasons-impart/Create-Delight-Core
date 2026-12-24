package io.github.jasonsimpart.compat.collectorsreap;

import io.github.jasonsimpart.util.ModIds;

/**
 * Plain Java checks for Collectors Reap fruit bush orphaned-upper-half guard.
 * Does not start Minecraft.
 */
public final class FruitBushBlockGuardTest {
    private FruitBushBlockGuardTest() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        expect("collectorsreap", ModIds.COLLECTORS_REAP, "mod id should match Collectors Reap");

        // Lower half: never blocked, whether the below block matches or not.
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(true, false, true),
                "(hasHalf=true, upper=false, belowMatches=true) should allow");
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(true, false, false),
                "(hasHalf=true, upper=false, belowMatches=false) should allow");

        // Upper half with matching lower bush: allow.
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(true, true, true),
                "(hasHalf=true, upper=true, belowMatches=true) should allow");

        // Orphaned upper half: block.
        expect(true, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(true, true, false),
                "(hasHalf=true, upper=true, belowMatches=false) should block");

        // Missing HALF property: never block, never crash.
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(false, false, false),
                "(hasHalf=false, upper=false, belowMatches=false) should allow");
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(false, true, false),
                "(hasHalf=false, upper=true, belowMatches=false) should allow");
        expect(false, FruitBushBlockGuard.shouldBlockOrphanedUpperHalf(false, true, true),
                "(hasHalf=false, upper=true, belowMatches=true) should allow");

        System.out.println("Collectors Reap fruit bush guard: 8 scenarios passed");
    }

    private static void expect(boolean expected, boolean actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }

    private static void expect(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
