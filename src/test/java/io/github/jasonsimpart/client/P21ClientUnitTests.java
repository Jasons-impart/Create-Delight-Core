package io.github.jasonsimpart.client;

import io.github.jasonsimpart.client.ponder.FilteringPonderHelpersTest;
import io.github.jasonsimpart.compat.tetra.TetraExtraDropsCompatTest;

public final class P21ClientUnitTests {
    private P21ClientUnitTests() {
    }

    public static void main(String[] args) {
        PackTooltipResourcesTest.run();
        FilteringPonderHelpersTest.run();
        TetraExtraDropsCompatTest.run();
        System.out.println("P2.1 client unit tests passed");
    }
}
