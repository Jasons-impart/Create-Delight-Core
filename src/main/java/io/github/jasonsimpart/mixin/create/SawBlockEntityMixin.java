package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.processing.recipe.ProcessingInventory;
import com.simibubi.create.foundation.item.ItemHelper;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = SawBlockEntity.class, remap = false)
public abstract class SawBlockEntityMixin {
    @Shadow
    public ProcessingInventory inventory;

    @Inject(method = "applyRecipe", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$refuseOversizedPackage(CallbackInfo ci) {
        ItemStack box = inventory.getStackInSlot(0);
        if (!PackageItem.isPackage(box)) {
            return;
        }
        // Simulate the merge applyRecipe will perform, before it clears the inventory.
        // getContents returns clones, and addToList mutates its argument, so copy again.
        var contents = PackageItem.getContents(box);
        List<ItemStack> merged = new ArrayList<>();
        for (int slot = 0; slot < contents.getSlots(); slot++) {
            ItemStack content = contents.getStackInSlot(slot);
            if (!content.isEmpty()) {
                ItemHelper.addToList(content.copy(), merged);
            }
        }
        if (merged.size() > inventory.getSlots() - 1) {
            // Slot 0 is reserved for the input; applyRecipe would clear it and place at most
            // slots 1..31. Cancel here so the intact package stays in slot 0. tick() still
            // marks the recipe applied and starts its 20-tick finish countdown, then ejects
            // slot 0 unchanged, so applyRecipe is not re-invoked in a loop.
            ci.cancel();
        }
    }
}
