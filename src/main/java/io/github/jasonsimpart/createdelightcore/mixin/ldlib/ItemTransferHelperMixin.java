package io.github.jasonsimpart.createdelightcore.mixin.ldlib;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.item.IItemTransfer;
import com.lowdragmc.lowdraglib.side.item.ItemTransferHelper;
import io.github.jasonsimpart.createdelightcore.compat.ldlib.DistinctSimulation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(value = ItemTransferHelper.class, remap = false)
public abstract class ItemTransferHelperMixin {
    @WrapOperation(method = {"insertItem", "insertItemStacked"}, require = 3,
            at = @At(value = "INVOKE", target = "Lcom/lowdragmc/lowdraglib/side/item/IItemTransfer;insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack createdelightcore$countOnce(IItemTransfer target, int slot, ItemStack stack,
            boolean simulate, Operation<ItemStack> original, @Share("used") LocalRef<Set<ItemStackTransfer>> used) {
        ItemStack rest = original.call(target, slot, stack, simulate);
        if (simulate && rest.getCount() < stack.getCount() && !DistinctSimulation.claim(target, slot, used)) {
            return stack;
        }
        return rest;
    }
}
