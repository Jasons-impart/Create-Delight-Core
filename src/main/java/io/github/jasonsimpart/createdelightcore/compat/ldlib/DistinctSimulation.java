package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.item.IItemTransfer;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** 每次批量模拟只处理一种物品。首次接受后，同一库存的其余空槽不能再计入容量。 */
public final class DistinctSimulation {
    private DistinctSimulation() {}

    public static boolean claim(IItemTransfer target, int slot, LocalRef<Set<ItemStackTransfer>> used) {
        ItemStackTransfer storage = DistinctItemStorage.owner(target, slot);
        if (storage == null) return true;
        if (used.get() == null) used.set(Collections.newSetFromMap(new IdentityHashMap<>()));
        return used.get().add(storage);
    }
}
