package io.github.jasonsimpart.createdelightcore.mixin.ldlib;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.item.IItemTransfer;
import com.lowdragmc.lowdraglib.side.item.forge.ItemTransferHelperImpl;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctSimulation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.function.Predicate;

/**
 * LDLib 1.0.50 的 importToTarget / exportToTarget 按模拟结果抽取后，
 * 会丢掉真实 insertItem 的余量。过滤器使模拟能进 64、实际只能进 8 时
 * 会吞掉剩余物品（官网反馈 9SSZBK，典型为合金电炉锻造钢输入总线 AutoIO）。
 *
 * 独占库存的批量模拟每种物品只计算一个槽。真实插入后先把余量退回源槽，再尝试源容器其余槽，
 * maxAmount 只减去目标实际接受的数量。源仍拒收时由服务端掉落并记录位置。
 */
@Mixin(ItemTransferHelperImpl.class)
public abstract class ItemTransferHelperImplMixin {
    @WrapOperation(method = {
            "insertItem(Lcom/lowdragmc/lowdraglib/side/item/IItemTransfer;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;",
            "insertToEmpty(Lcom/lowdragmc/lowdraglib/side/item/IItemTransfer;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"
    }, require = 3, remap = false,
            at = @At(value = "INVOKE", target = "Lcom/lowdragmc/lowdraglib/side/item/IItemTransfer;insertItem(ILnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack createdelightcore$countOnce(IItemTransfer target, int slot, ItemStack stack,
            boolean simulate, boolean notifyChanges, Operation<ItemStack> original,
            @Share("used") LocalRef<Set<ItemStackTransfer>> used) {
        ItemStack rest = original.call(target, slot, stack, simulate, notifyChanges);
        if (simulate && rest.getCount() < stack.getCount() && !DistinctSimulation.claim(target, slot, used)) {
            return stack;
        }
        return rest;
    }

    @Inject(
            method = "exportToTarget",
            require = 1,
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void createdelightcore$exportToTargetKeepRemainder(
            IItemTransfer source,
            int maxAmount,
            Predicate<ItemStack> predicate,
            Level level,
            BlockPos pos,
            @Nullable Direction direction,
            CallbackInfo ci
    ) {
        ci.cancel();
        if (maxAmount <= 0) return;
        if (level.getBlockState(pos).hasBlockEntity()) {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                var cap = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, direction).resolve();
                if (cap.isPresent()) {
                    var target = cap.get();
                    for (int srcIndex = 0; srcIndex < source.getSlots(); srcIndex++) {
                        ItemStack sourceStack = source.extractItem(srcIndex, Integer.MAX_VALUE, true, false);
                        if (sourceStack.isEmpty() || !predicate.test(sourceStack)) {
                            continue;
                        }
                        ItemStack remainder = ItemTransferHelperImpl.insertItem(target, sourceStack, true);
                        int amountToInsert = sourceStack.getCount() - remainder.getCount();
                        if (amountToInsert > 0) {
                            sourceStack = source.extractItem(srcIndex, Math.min(maxAmount, amountToInsert), false, true);
                            int extracted = sourceStack.getCount();
                            ItemStack leftover = ItemTransferHelperImpl.insertItem(target, sourceStack, false);
                            int accepted = Math.max(0, extracted - leftover.getCount());
                            if (!leftover.isEmpty()) {
                                leftover = returnLeftoverToTransfer(source, srcIndex, leftover);
                                if (!leftover.isEmpty()) {
                                    // MBD2 传入目标位置及朝向机器的面。通用 IItemTransfer 不提供源坐标。
                                    BlockPos dropPos = direction == null ? pos : pos.relative(direction);
                                    logAndDropLeftover(level, level.hasChunkAt(dropPos) ? dropPos : pos, leftover);
                                }
                            }
                            maxAmount -= accepted;
                            if (maxAmount <= 0) {
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    @Inject(
            method = "importToTarget",
            require = 1,
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void createdelightcore$importToTargetKeepRemainder(
            IItemTransfer target,
            int maxAmount,
            Predicate<ItemStack> predicate,
            Level level,
            BlockPos pos,
            @Nullable Direction direction,
            CallbackInfo ci
    ) {
        ci.cancel();
        if (maxAmount <= 0) return;
        if (level.getBlockState(pos).hasBlockEntity()) {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                var cap = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, direction).resolve();
                if (cap.isPresent()) {
                    var source = cap.get();
                    for (int srcIndex = 0; srcIndex < source.getSlots(); srcIndex++) {
                        ItemStack sourceStack = source.extractItem(srcIndex, Integer.MAX_VALUE, true);
                        if (sourceStack.isEmpty() || !predicate.test(sourceStack)) {
                            continue;
                        }
                        ItemStack remainder = ItemTransferHelperImpl.insertItem(target, sourceStack, true);
                        int amountToInsert = sourceStack.getCount() - remainder.getCount();
                        if (amountToInsert > 0) {
                            sourceStack = source.extractItem(srcIndex, Math.min(maxAmount, amountToInsert), false);
                            int extracted = sourceStack.getCount();
                            ItemStack leftover = ItemTransferHelperImpl.insertItem(target, sourceStack, false);
                            int accepted = Math.max(0, extracted - leftover.getCount());
                            if (!leftover.isEmpty()) {
                                leftover = returnLeftoverToHandler(source, srcIndex, leftover);
                                if (!leftover.isEmpty()) {
                                    logAndDropLeftover(level, pos, leftover);
                                }
                            }
                            maxAmount -= accepted;
                        }
                        if (maxAmount <= 0) {
                            return;
                        }
                    }
                }
            }
        }
    }

    @Unique
    private static ItemStack returnLeftoverToTransfer(IItemTransfer source, int srcIndex, ItemStack leftover) {
        leftover = source.insertItem(srcIndex, leftover, false, true);
        if (leftover.isEmpty()) {
            return leftover;
        }
        int slots = source.getSlots();
        for (int i = 0; i < slots; i++) {
            if (i == srcIndex) {
                continue;
            }
            leftover = source.insertItem(i, leftover, false, true);
            if (leftover.isEmpty()) {
                return leftover;
            }
        }
        return leftover;
    }

    @Unique
    private static ItemStack returnLeftoverToHandler(IItemHandler source, int srcIndex, ItemStack leftover) {
        leftover = source.insertItem(srcIndex, leftover, false);
        if (leftover.isEmpty()) {
            return leftover;
        }
        int slots = source.getSlots();
        for (int i = 0; i < slots; i++) {
            if (i == srcIndex) {
                continue;
            }
            leftover = source.insertItem(i, leftover, false);
            if (leftover.isEmpty()) {
                return leftover;
            }
        }
        return leftover;
    }

    @Unique
    private static void logAndDropLeftover(Level level, BlockPos pos, ItemStack leftover) {
        if (level.isClientSide) return;
        CreateDelightCore.LOGGER.warn(
                "[Create Delight] LDLib could not return items to source; dropping at {}: {}",
                pos,
                leftover
        );
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), leftover);
    }
}
