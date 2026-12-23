package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.item.IItemTransfer;
import com.lowdragmc.lowdraglib.side.item.ItemTransferHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** 按库存实例配置，不替换 LDLib 原有的物品过滤器。 */
public final class CDItemTransfer {
    private CDItemTransfer() {}

    public record SlotMoveResult(int extracted, int accepted, ItemStack unreturnedRemainder) {
        public static final SlotMoveResult NONE = new SlotMoveResult(0, 0, ItemStack.EMPTY);

        public int refunded() {
            return Math.max(0, extracted - accepted - unreturnedRemainder.getCount());
        }

        public boolean hasUnreturnedRemainder() {
            return !unreturnedRemainder.isEmpty();
        }
    }

    public static void setDistinctItems(ItemStackTransfer storage, boolean enabled) {
        ((DistinctItemStorage) storage).createdelightcore$setDistinctItems(enabled);
    }

    public static boolean isDistinctItems(ItemStackTransfer storage) {
        return ((DistinctItemStorage) storage).createdelightcore$isDistinctItems();
    }

    public static ItemStackTransfer snapshot(@Nullable ItemStackTransfer source) {
        return source == null ? new ItemStackTransfer(0) : source.copy();
    }

    public static boolean canInsertAll(@Nullable ItemStackTransfer target, @Nullable List<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty()) return true;
        if (target == null) {
            for (ItemStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) return false;
            }
            return true;
        }
        ItemStackTransfer copy = snapshot(target);
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) continue;
            ItemStack remainder = ItemTransferHelper.insertItemStacked(copy, stack.copy(), false);
            if (!remainder.isEmpty()) return false;
        }
        return true;
    }

    public static List<ItemStack> insertAll(@Nullable IItemTransfer target, @Nullable List<ItemStack> stacks) {
        List<ItemStack> remainders = new ArrayList<>();
        if (stacks == null || stacks.isEmpty()) return remainders;
        if (target == null) {
            for (ItemStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) remainders.add(stack.copy());
            }
            return remainders;
        }
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) continue;
            ItemStack remainder = ItemTransferHelper.insertItemStacked(target, stack.copy(), false);
            if (!remainder.isEmpty()) remainders.add(remainder);
        }
        return remainders;
    }

    public static SlotMoveResult moveSlot(@Nullable IItemTransfer source, int slot, int maxAmount,
                                          @Nullable IItemTransfer target, boolean allowPartial) {
        return moveSlot(source, slot, maxAmount, target, null, allowPartial);
    }

    public static SlotMoveResult moveSlot(@Nullable IItemTransfer source, int slot, int maxAmount,
                                          @Nullable IItemTransfer target,
                                          @Nullable UnaryOperator<ItemStack> transform, boolean allowPartial) {
        if (source == null || target == null || maxAmount <= 0 || slot < 0 || slot >= source.getSlots()) {
            return SlotMoveResult.NONE;
        }
        ItemStack simExtract = source.extractItem(slot, maxAmount, true, false);
        if (simExtract.isEmpty()) return SlotMoveResult.NONE;

        ItemStack transformedCandidate = transform == null ? simExtract.copy() : transform.apply(simExtract.copy());
        if (transformedCandidate == null || transformedCandidate.isEmpty()
                || transformedCandidate.getCount() != simExtract.getCount()) {
            return SlotMoveResult.NONE;
        }

        ItemStack simRemainder = ItemTransferHelper.insertItemStacked(target, transformedCandidate.copy(), true);
        int canAccept = Math.max(0, transformedCandidate.getCount() - simRemainder.getCount());
        if (canAccept <= 0 || (!allowPartial && canAccept < simExtract.getCount())) {
            return SlotMoveResult.NONE;
        }

        int toExtract;
        if (canAccept < simExtract.getCount()) {
            ItemStack simExtract2 = source.extractItem(slot, canAccept, true, false);
            if (simExtract2.isEmpty() || (!allowPartial && simExtract2.getCount() < canAccept)) {
                return SlotMoveResult.NONE;
            }
            toExtract = simExtract2.getCount();
        } else {
            toExtract = canAccept;
        }

        ItemStack actualExtracted = source.extractItem(slot, toExtract, false, true);
        if (actualExtracted.isEmpty()) return SlotMoveResult.NONE;

        int extractedCount = actualExtracted.getCount();
        ItemStack toInsert = transform == null ? actualExtracted.copy() : transform.apply(actualExtracted.copy());
        if (toInsert == null || toInsert.isEmpty() || toInsert.getCount() != extractedCount) {
            ItemStack unreturned = returnToSource(source, slot, actualExtracted.copy());
            return new SlotMoveResult(extractedCount, 0, unreturned);
        }

        ItemStack leftover = ItemTransferHelper.insertItemStacked(target, toInsert.copy(), false);
        int accepted = Math.max(0, Math.min(extractedCount, extractedCount - leftover.getCount()));
        int refundCount = Math.max(0, extractedCount - accepted);
        if (refundCount <= 0) {
            return new SlotMoveResult(extractedCount, accepted, ItemStack.EMPTY);
        }

        ItemStack unreturned = returnToSource(source, slot, actualExtracted.copyWithCount(refundCount));
        return new SlotMoveResult(extractedCount, accepted, unreturned);
    }

    public static void dropRemainder(@Nullable Level level, @Nullable BlockPos pos, @Nullable ItemStack remainder) {
        if (level == null || pos == null || level.isClientSide || remainder == null || remainder.isEmpty()) return;
        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remainder.copy());
    }

    private static ItemStack returnToSource(IItemTransfer source, int preferredSlot, ItemStack stack) {
        ItemStack remaining = stack;
        if (preferredSlot >= 0 && preferredSlot < source.getSlots()) {
            remaining = source.insertItem(preferredSlot, remaining, false, true);
            if (remaining.isEmpty()) return ItemStack.EMPTY;
        }
        int slots = source.getSlots();
        for (int i = 0; i < slots; i++) {
            if (i == preferredSlot) continue;
            remaining = source.insertItem(i, remaining, false, true);
            if (remaining.isEmpty()) return ItemStack.EMPTY;
        }
        return remaining;
    }
}
