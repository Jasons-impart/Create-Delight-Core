package io.github.jasonsimpart.compat.tetra;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reflection bridge for {@code HoloItemsGuiPaginationMixin}. Mutil 1.21.1-6.3.1
 * is not on Core's offline compile classpath (the Tetra port artifact contains
 * no Mutil classes), so the client mixin accesses the verified Mutil/Tetra GUI
 * members without adding an uncached compileOnly dependency.
 *
 * <p>All reflected members are resolved lazily. If Tetra or Mutil changes in a
 * future update, the bridge logs a single warning and reports
 * {@link #isAvailable()} as {@code false} so pagination degrades to the
 * unpaginated vanilla Tetra GUI instead of crashing {@code HoloItemsGui}.</p>
 */
public final class TetraHoloGuiBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger(TetraHoloGuiBridge.class);
    private static final AtomicBoolean RUNTIME_WARNED = new AtomicBoolean();

    private static volatile boolean initialized;
    private static volatile Refs refs;

    private TetraHoloGuiBridge() {
    }

    public static boolean isAvailable() {
        return refs() != null;
    }

    public static Object createPageButton(int x, int y, int width, int height, String text, Runnable onClick) {
        Refs current = refs();
        if (current == null) {
            return null;
        }
        try {
            return current.button.newInstance(x, y, width, height, text, onClick);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            degraded("createPageButton", exception);
            return null;
        }
    }

    public static Object createPageLabel(int x, int y, String text) {
        Refs current = refs();
        if (current == null) {
            return null;
        }
        try {
            return current.label.newInstance(x, y, text);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            degraded("createPageLabel", exception);
            return null;
        }
    }

    public static void attachTopCenter(Object element) {
        if (element == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.setAttachment, element, current.topCenter);
    }

    public static void addChild(Object parent, Object child) {
        if (parent == null || child == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.addChild, parent, child);
    }

    public static Object getItemContainer(Object holoItemsGui) {
        if (holoItemsGui == null) {
            return null;
        }
        Refs current = refs();
        if (current == null) {
            return null;
        }
        try {
            return current.itemContainer.get(holoItemsGui);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            degraded("getItemContainer", exception);
            return null;
        }
    }

    public static List<?> getChildren(Object container) {
        if (container == null) {
            return List.of();
        }
        Refs current = refs();
        if (current == null) {
            return List.of();
        }
        try {
            List<?> children = (List<?>) current.getChildren.invoke(container, current.holoItemGui);
            return children == null ? List.of() : children;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            degraded("getChildren", exception);
            return List.of();
        }
    }

    public static void setVisible(Object element, boolean visible) {
        if (element == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.setVisible, element, visible);
    }

    public static void setOpacity(Object element, float opacity) {
        if (element == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.setOpacity, element, opacity);
    }

    public static void setEnabled(Object button, boolean enabled) {
        if (button == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.setEnabled, button, enabled);
    }

    public static void setString(Object label, String text) {
        if (label == null) {
            return;
        }
        Refs current = refs();
        if (current == null) {
            return;
        }
        invoke(current.setString, label, text);
    }

    private static Refs refs() {
        Refs current = refs;
        if (current != null) {
            return current;
        }
        synchronized (TetraHoloGuiBridge.class) {
            if (!initialized) {
                initialized = true;
                try {
                    refs = new Refs();
                } catch (Throwable throwable) {
                    LOGGER.warn("Tetra hologram GUI pagination bridge unavailable; "
                            + "continuing with unpaginated Tetra GUI", throwable);
                }
            }
            return refs;
        }
    }

    private static void invoke(Method method, Object target, Object... arguments) {
        try {
            method.invoke(target, arguments);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            degraded(method.getName(), exception);
        }
    }

    private static void degraded(String operation, Throwable throwable) {
        if (RUNTIME_WARNED.compareAndSet(false, true)) {
            LOGGER.warn("Tetra hologram GUI pagination bridge failed during {}; "
                    + "continuing with unpaginated Tetra GUI", operation, throwable);
        }
    }

    private static final class Refs {
        private final Constructor<?> button;
        private final Constructor<?> label;
        private final Method addChild;
        private final Method setAttachment;
        private final Method getChildren;
        private final Method setVisible;
        private final Method setOpacity;
        private final Method setEnabled;
        private final Method setString;
        private final Field itemContainer;
        private final Class<?> holoItemGui;
        private final Object topCenter;

        private Refs() throws ReflectiveOperationException {
            Class<?> guiElement = load("se.mickelus.mutil.gui.GuiElement");
            Class<?> guiAttachment = load("se.mickelus.mutil.gui.GuiAttachment");
            Class<?> guiButton = load("se.mickelus.mutil.gui.GuiButton");
            Class<?> guiStringOutline = load("se.mickelus.mutil.gui.GuiStringOutline");
            Class<?> holoItemsGui = load(
                    "se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemsGui");
            this.holoItemGui = load(
                    "se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemGui");
            this.button = constructor(guiButton,
                    int.class, int.class, int.class, int.class, String.class, Runnable.class);
            this.label = constructor(guiStringOutline,
                    int.class, int.class, String.class);
            this.addChild = method(guiElement, "addChild", guiElement);
            this.setAttachment = method(guiElement, "setAttachment", guiAttachment);
            this.getChildren = method(guiElement, "getChildren", Class.class);
            this.setVisible = method(guiElement, "setVisible", boolean.class);
            this.setOpacity = method(guiElement, "setOpacity", float.class);
            this.setEnabled = method(guiButton, "setEnabled", boolean.class);
            this.setString = method(guiStringOutline, "setString", String.class);
            this.itemContainer = field(holoItemsGui, "itemContainer");
            this.topCenter = enumValue(guiAttachment, "topCenter");
        }

        private static Class<?> load(String name) throws ClassNotFoundException {
            return Class.forName(name);
        }

        private static Constructor<?> constructor(Class<?> type, Class<?>... parameters)
                throws ReflectiveOperationException {
            return type.getConstructor(parameters);
        }

        private static Method method(Class<?> type, String name, Class<?>... parameters)
                throws ReflectiveOperationException {
            return type.getMethod(name, parameters);
        }

        private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        }

        private static Object enumValue(Class<?> enumType, String name) {
            Object[] constants = enumType.getEnumConstants();
            if (constants != null) {
                for (Object constant : constants) {
                    if (((Enum<?>) constant).name().equals(name)) {
                        return constant;
                    }
                }
            }
            throw new IllegalStateException("Missing enum constant " + enumType.getName() + "." + name);
        }
    }
}
