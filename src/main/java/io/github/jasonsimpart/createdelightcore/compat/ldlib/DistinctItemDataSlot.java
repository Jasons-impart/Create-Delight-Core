package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import net.minecraft.world.inventory.DataSlot;

/** 原版菜单在打开时发送初值，此后只发送变更。客户端预测与服务端操作使用同一个开关。 */
public final class DistinctItemDataSlot extends DataSlot {
    private final ItemStackTransfer storage;

    public DistinctItemDataSlot(ItemStackTransfer storage) {
        this.storage = storage;
    }

    @Override
    public int get() {
        return CDItemTransfer.isDistinctItems(storage) ? 1 : 0;
    }

    @Override
    public void set(int value) {
        CDItemTransfer.setDistinctItems(storage, value != 0);
    }
}
