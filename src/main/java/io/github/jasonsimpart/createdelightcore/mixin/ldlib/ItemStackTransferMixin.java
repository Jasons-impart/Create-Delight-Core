package io.github.jasonsimpart.createdelightcore.mixin.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctItemStorage;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStackTransfer.class, remap = false)
public abstract class ItemStackTransferMixin implements DistinctItemStorage {
    @Unique private boolean createdelightcore$distinctItems;
    @Unique private int[] createdelightcore$copiedLimits;

    @Override
    public boolean createdelightcore$isDistinctItems() {
        return createdelightcore$distinctItems;
    }

    @Override
    public void createdelightcore$setDistinctItems(boolean enabled) {
        createdelightcore$distinctItems = enabled;
    }

    @Override
    public void createdelightcore$setCopiedLimits(int[] limits) {
        createdelightcore$copiedLimits = limits;
    }

    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true, require = 1)
    private void createdelightcore$checkDistinct(int slot, ItemStack stack, boolean simulate, boolean notifyChanges,
                                                 CallbackInfoReturnable<ItemStack> cir) {
        if (createdelightcore$distinctItems && !stack.isEmpty()
                && !DistinctItemStorage.allows((ItemStackTransfer) (Object) this, slot, stack)) {
            cir.setReturnValue(stack);
        }
    }

    // LDLib copy() 复制物品和过滤器，但丢失了 MBD2 匿名子类的 getSlotLimit。
    @Inject(method = "copy", at = @At("RETURN"), require = 1)
    private void createdelightcore$copyRules(CallbackInfoReturnable<ItemStackTransfer> cir) {
        ItemStackTransfer source = (ItemStackTransfer) (Object) this;
        boolean hasCustomLimits = createdelightcore$copiedLimits != null || source.getClass() != ItemStackTransfer.class;
        if (!createdelightcore$distinctItems && !hasCustomLimits) return;
        DistinctItemStorage copy = (DistinctItemStorage) cir.getReturnValue();
        copy.createdelightcore$setDistinctItems(createdelightcore$distinctItems);
        if (hasCustomLimits) {
            int[] limits = new int[source.getSlots()];
            for (int i = 0; i < limits.length; i++) limits[i] = source.getSlotLimit(i);
            copy.createdelightcore$setCopiedLimits(limits);
        }
    }

    @Inject(method = "getSlotLimit", at = @At("HEAD"), cancellable = true, require = 1)
    private void createdelightcore$copiedLimit(int slot, CallbackInfoReturnable<Integer> cir) {
        int[] limits = createdelightcore$copiedLimits;
        if (limits != null && slot >= 0 && slot < limits.length) cir.setReturnValue(limits[slot]);
    }
}
