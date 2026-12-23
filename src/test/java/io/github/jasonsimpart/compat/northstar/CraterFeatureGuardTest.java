package io.github.jasonsimpart.compat.northstar;

/**
 * Plain Java checks for crater falling-block skip logic.
 * Does not start Minecraft.
 */
public final class CraterFeatureGuardTest {
    private CraterFeatureGuardTest() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        expect(true, CraterFeatureGuard.shouldSkipUnsupportedFallingPlacement(true, true),
                "(true, true) should skip");
        expect(false, CraterFeatureGuard.shouldSkipUnsupportedFallingPlacement(true, false),
                "(true, false) should place");
        expect(false, CraterFeatureGuard.shouldSkipUnsupportedFallingPlacement(false, true),
                "(false, true) should place");
        expect(false, CraterFeatureGuard.shouldSkipUnsupportedFallingPlacement(false, false),
                "(false, false) should place");
        System.out.println("Crater feature guard: 4 scenarios passed");
    }

    private static void expect(boolean expected, boolean actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " expected " + expected + " but was " + actual);
        }
    }
}
