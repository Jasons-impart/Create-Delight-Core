package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

import javax.annotation.Nullable;

/**
 * Legacy delegating facade retained during migration.
 *
 * @deprecated Use {@link io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers}.
 */
@Deprecated(forRemoval = false)
public final class ItemFluidContainers {
    private ItemFluidContainers() {}

    public static void register(String itemId, String fluidId, double amount, String emptyContainerId) {
        io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers
                .register(itemId, fluidId, amount, emptyContainerId);
    }

    public static void registerIfPresent(String itemId, String fluidId, double amount, String emptyContainerId) {
        io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers
                .registerIfPresent(itemId, fluidId, amount, emptyContainerId);
    }

    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers.onLoadComplete(event);
    }

    @Nullable
    public static io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers.Rule find(ItemStack item) {
        return io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers.find(item);
    }

    @Nullable
    public static io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers.Rule findForItem(Item item) {
        return io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers.findForItem(item);
    }
}
