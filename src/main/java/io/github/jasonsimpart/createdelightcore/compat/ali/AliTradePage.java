package io.github.jasonsimpart.createdelightcore.compat.ali;

import java.util.function.Supplier;

/** JEI builds the category layout and its scroll viewport within the same layout request. */
public final class AliTradePage {
    private static final int BORDER = 4;
    private static final ThreadLocal<Integer> HEIGHT = new ThreadLocal<>();

    private AliTradePage() {
    }

    public static int height(int fallback) {
        Integer height = HEIGHT.get();
        return height == null ? fallback : height;
    }

    public static <T> T layout(int availableHeight, Supplier<T> builder) {
        Integer previous = HEIGHT.get();
        HEIGHT.set(Math.max(1, availableHeight - 2 * BORDER));
        try {
            return builder.get();
        } finally {
            if (previous == null) {
                HEIGHT.remove();
            } else {
                HEIGHT.set(previous);
            }
        }
    }
}
