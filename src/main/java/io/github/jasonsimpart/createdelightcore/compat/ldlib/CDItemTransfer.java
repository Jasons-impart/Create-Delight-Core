package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;

/** 按库存实例配置，不替换 LDLib 原有的物品过滤器。 */
public final class CDItemTransfer {
    private CDItemTransfer() {}

    public static void setDistinctItems(ItemStackTransfer storage, boolean enabled) {
        ((DistinctItemStorage) storage).createdelightcore$setDistinctItems(enabled);
    }

    public static boolean isDistinctItems(ItemStackTransfer storage) {
        return ((DistinctItemStorage) storage).createdelightcore$isDistinctItems();
    }
}
