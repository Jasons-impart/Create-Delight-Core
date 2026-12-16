package io.github.jasonsimpart.client.ponder;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Set;

/** Matches disabled Ponder storyboard, tag, or component ids by path, namespaced id, or first path segment. */
public final class PonderIdFilter {
    private final Set<String> disabled;
    private final String defaultNamespace;

    public PonderIdFilter(Collection<String> disabled, String defaultNamespace) {
        this.disabled = Set.copyOf(disabled);
        this.defaultNamespace = defaultNamespace;
    }

    public boolean test(ResourceLocation id) {
        return id != null && test(id.toString());
    }

    public boolean test(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        int colon = value.indexOf(':');
        String namespace = colon >= 0 ? value.substring(0, colon) : null;
        String path = colon >= 0 ? value.substring(colon + 1) : value;
        if (matchesNamespaced(value, namespace, path)) {
            return true;
        }
        return matchesBare(namespace, path);
    }

    private boolean matchesNamespaced(String value, String namespace, String path) {
        if (namespace == null) {
            return false;
        }
        if (disabled.contains(value)) {
            return true;
        }
        int slash = path.indexOf('/');
        return slash > 0 && disabled.contains(namespace + ':' + path.substring(0, slash));
    }

    private boolean matchesBare(String namespace, String path) {
        if (namespace != null && !namespace.equals(defaultNamespace)) {
            return false;
        }
        if (disabled.contains(path)) {
            return true;
        }
        int slash = path.indexOf('/');
        return slash > 0 && disabled.contains(path.substring(0, slash));
    }
}
