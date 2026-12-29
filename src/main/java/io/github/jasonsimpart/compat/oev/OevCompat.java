package io.github.jasonsimpart.compat.oev;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import net.minecraft.world.item.ItemStack;
import java.util.concurrent.atomic.AtomicBoolean;

/** Soft-loaded bridge to One Enough Value's item valuation API. */
public final class OevCompat {
    private static volatile boolean apiUnavailable;
    private static final AtomicBoolean apiUnavailableFailureLogged = new AtomicBoolean();
    private static final AtomicBoolean runtimeFailureLogged = new AtomicBoolean();

    private OevCompat() {
    }

    /** Returns OEV's per-item unit value for the stack, or -1 when unvalued or OEV is unavailable. */
    public static int getValue(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !OptionalMods.isLoaded(ModIds.ONE_ENOUGH_VALUE)) return -1;
        if (apiUnavailable) return -1;
        try {
            return Loaded.getValue(stack);
        } catch (LinkageError exception) {
            apiUnavailable = true;
            if (apiUnavailableFailureLogged.compareAndSet(false, true)) {
                CreateDelightCore.LOGGER.warn("One Enough Value API is unavailable; skipping OEV item valuation", exception);
            }
            return -1;
        } catch (RuntimeException exception) {
            if (runtimeFailureLogged.compareAndSet(false, true)) {
                CreateDelightCore.LOGGER.warn("One Enough Value item valuation failed", exception);
            }
            return -1;
        }
    }

    private static final class Loaded {
        private Loaded() {
        }

        private static int getValue(ItemStack stack) {
            var manager = com.sighs.oneenoughvalue.manager.ItemValueManager.instance;
            return manager == null ? -1 : manager.getValue(stack);
        }
    }
}
