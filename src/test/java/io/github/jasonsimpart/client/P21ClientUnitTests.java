package io.github.jasonsimpart.client;

import io.github.jasonsimpart.client.ponder.FilteringPonderHelpersTest;

public final class P21ClientUnitTests {
    private P21ClientUnitTests() {
    }

    public static void main(String[] args) {
        PackTooltipResourcesTest.run();
        FilteringPonderHelpersTest.run();
        System.out.println("P2.1 client unit tests passed");
    }
}
