package io.github.jasonsimpart.createdelightcore.mixin.ldlib;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.modular.ModularUIContainer;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctItemDataSlot;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctSimulation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

@Mixin(value = ModularUIContainer.class, remap = false)
public abstract class ModularUIContainerMixin extends AbstractContainerMenu {
    protected ModularUIContainerMixin() {
        super(null, -1);
    }

    // 结构成型脚本只在服务端运行。双端按菜单槽顺序为每个多槽库存登记一次，
    // 不能按开关当前值筛选，否则客户端初值为 false 时数据索引会错位。
    @Inject(method = "<init>(Lcom/lowdragmc/lowdraglib/gui/modular/ModularUI;I)V", at = @At("RETURN"), require = 1)
    private void createdelightcore$syncDistinctItems(ModularUI ui, int id, CallbackInfo ci) {
        Set<ItemStackTransfer> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Slot slot : slots) {
            if (slot instanceof SlotWidget.WidgetSlotItemTransfer widget
                    && widget.getItemHandler() instanceof ItemStackTransfer storage
                    && storage.getSlots() > 1 && seen.add(storage)) {
                addDataSlot(new DistinctItemDataSlot(storage));
            }
        }
    }

    // 第二轮才分配空槽。快捷移动按模拟量先扣背包，不能把同一库存的多个空槽都算进去。
    @WrapOperation(method = "mergeItemStack", require = 1,
            at = @At(value = "INVOKE", ordinal = 1, remap = true,
                    target = "Lnet/minecraft/world/inventory/Slot;getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int createdelightcore$countEmptyOnce(Slot slot, ItemStack stack, Operation<Integer> original,
            @Local(argsOnly = true) boolean simulate, @Share("used") LocalRef<Set<ItemStackTransfer>> used) {
        int limit = original.call(slot, stack);
        if (simulate && limit > 0 && slot instanceof SlotWidget.WidgetSlotItemTransfer widget
                && !DistinctSimulation.claim(widget.getItemHandler(), slot.getSlotIndex(), used)) {
            return 0;
        }
        return limit;
    }
}
