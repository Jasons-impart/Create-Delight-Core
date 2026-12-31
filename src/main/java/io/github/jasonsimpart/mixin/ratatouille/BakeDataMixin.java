package io.github.jasonsimpart.mixin.ratatouille;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.forsteri.ratatouille.content.oven.BakeData;
import org.forsteri.ratatouille.content.oven.OvenBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

/**
 * Compatibility repair for Quality Food on Ratatouille ovens.
 *
 * <p>Quality Food's baked-quality mixin uses {@code @Local IItemHandler} at the
 * {@code Inventory.setStackInSlot} call. Mixin resolves an implicit local by exact
 * LVT signature equality; Ratatouille 1.4.0 stores the inventory only as
 * {@code OvenBlockEntity.Inventory}, so the injection fails with
 * {@code Invalid implicit variable discriminator}. This overwrite keeps the exact
 * vanilla Ratatouille behavior but exposes an {@code IItemHandler}-typed local at
 * the call site for that handler. The mixin is gated on both mods by CDCMixinPlugin.
 */
@Mixin(value = BakeData.class, priority = 500)
public abstract class BakeDataMixin {
    @Shadow
    public int fanLevel;

    @Shadow
    public int sizeLevel;

    @Shadow
    public int tempLevel;

    @Overwrite
    public void processFood(OvenBlockEntity oven) {
        List<List<List<OvenBlockEntity.Inventory>>> inventories = oven.inventories;

        if (inventories == null)
            return;

        for (List<List<OvenBlockEntity.Inventory>> x : inventories) {
            for (List<OvenBlockEntity.Inventory> y : x) {
                for (OvenBlockEntity.Inventory inventory : y) {
                    if (inventory == null)
                        continue;
                    if (inventory.tickTillFinishCooking < 0)
                        continue;

                    if (inventory.tickTillFinishCooking > 0)
                        inventory.tickTillFinishCooking -= Math.min(Math.min(fanLevel, sizeLevel), tempLevel);

                    if (inventory.tickTillFinishCooking <= 0) {
                        if (inventory.lastRecipe == null)
                            continue;
                        IItemHandler handler = inventory;
                        ItemStack resultStack = inventory.lastRecipe.getResultItem(RegistryAccess.EMPTY).copy();
                        resultStack.setCount(handler.getStackInSlot(0).getCount());
                        inventory.setStackInSlot(0, resultStack);
                    }
                }
            }
        }

        oven.notifyUpdate();
    }
}
