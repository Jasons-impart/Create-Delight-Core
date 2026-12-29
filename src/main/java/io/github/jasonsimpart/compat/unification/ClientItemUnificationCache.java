package io.github.jasonsimpart.compat.unification;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Set;

/** No client-only class references: safe to load when registering payloads on a dedicated server. */
public final class ClientItemUnificationCache {
    private static volatile Set<ResourceLocation> removedItems = Set.of();
    public static volatile Runnable onUpdate;
    public static volatile Runnable onClear;

    private ClientItemUnificationCache() {
    }

    public static boolean contains(ResourceLocation id) {
        return removedItems.contains(id);
    }

    public static Set<ResourceLocation> removedItems() {
        return removedItems;
    }

    public static void replace(Collection<ResourceLocation> ids) {
        Set<ResourceLocation> next = Set.copyOf(ids);
        boolean changed = !removedItems.equals(next);
        removedItems = next;
        if (changed && onUpdate != null) {
            onUpdate.run();
        }
    }

    public static void clear() {
        removedItems = Set.of();
        if (onClear != null) {
            onClear.run();
        }
    }
}
