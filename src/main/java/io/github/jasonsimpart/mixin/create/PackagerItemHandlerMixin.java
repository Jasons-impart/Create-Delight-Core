package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.packager.PackagerItemHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PackagerItemHandler.class, remap = false)
public abstract class PackagerItemHandlerMixin {
    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$rejectOversizedPackage(int slot, ItemStack stack, boolean simulate,
                                                        CallbackInfoReturnable<ItemStack> cir) {
        // The mechanical craft encoder supports a 9x9 grid. Leave larger packages
        // with the sender, including during simulated insertion.
        ItemContainerContents contents = stack.get(AllDataComponents.PACKAGE_CONTENTS);
        if (contents != null && contents.getSlots() > 9 * 9) {
            cir.setReturnValue(stack);
        }
    }
}
