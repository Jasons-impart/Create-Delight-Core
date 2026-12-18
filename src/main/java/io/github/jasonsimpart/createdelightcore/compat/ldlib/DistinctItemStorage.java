package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.misc.ItemTransferList;
import com.lowdragmc.lowdraglib.side.item.IItemTransfer;
import com.lowdragmc.lowdraglib.side.item.ItemTransferHelper;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public interface DistinctItemStorage {
    boolean createdelightcore$isDistinctItems();

    void createdelightcore$setDistinctItems(boolean enabled);

    void createdelightcore$setCopiedLimits(int[] limits);

    /** MBD2 AutoIO 把一个或多个库存包在 ItemTransferList 中，独占范围只到实际库存。 */
    @Nullable
    static ItemStackTransfer owner(IItemTransfer target, int slot) {
        if (target instanceof ItemTransferList list) {
            for (IItemTransfer child : list.transfers) {
                int slots = child.getSlots();
                if (slot < slots) return owner(child, slot);
                slot -= slots;
            }
        }
        return target instanceof ItemStackTransfer storage && CDItemTransfer.isDistinctItems(storage)
                ? storage : null;
    }

    /** LDLib 的 isItemValid 仍只描述静态过滤。GUI 交换物品也不能绕过同类检查。 */
    static boolean allows(ItemStackTransfer storage, int slot, ItemStack stack) {
        for (int i = 0; i < storage.getSlots(); i++) {
            if (i != slot && ItemTransferHelper.canItemStacksStack(stack, storage.getStackInSlot(i))) {
                return false;
            }
        }
        return true;
    }
}
