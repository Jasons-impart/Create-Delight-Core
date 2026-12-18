package io.github.jasonsimpart.createdelightcore.mixin.ldlib;

import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.CDItemTransfer;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctItemStorage;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SlotWidget.class, remap = false)
public abstract class SlotWidgetMixin {
    @Shadow protected Slot slotReference;

    // WidgetSlotItemTransfer.mayPlace 在手放、交换和快捷移动时均先调用 canPutStack。
    @Inject(method = "canPutStack", at = @At("RETURN"), cancellable = true, require = 1)
    private void createdelightcore$checkSlot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && slotReference instanceof SlotWidget.WidgetSlotItemTransfer slot
                && slot.getItemHandler() instanceof ItemStackTransfer storage && CDItemTransfer.isDistinctItems(storage)
                && !DistinctItemStorage.allows(storage, slot.getSlotIndex(), stack)) {
            cir.setReturnValue(false);
        }
    }
}
