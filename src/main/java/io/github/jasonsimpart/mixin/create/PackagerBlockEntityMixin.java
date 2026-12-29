package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PackagerBlockEntity.class, remap = false)
public abstract class PackagerBlockEntityMixin {
    @Inject(method = "unwrapBox", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$rejectOversizedPackage(ItemStack box, boolean simulate,
                                                          CallbackInfoReturnable<Boolean> cir) {
        // Manual PackagerBlock.useItemOn unpacking calls unwrapBox directly and never goes
        // through PackagerItemHandler.insertItem. Enforce the same 9x9 package ceiling here
        // before any unpacking side effects can occur.
        ItemContainerContents contents = box.get(AllDataComponents.PACKAGE_CONTENTS);
        if (contents != null && contents.getSlots() > 9 * 9) {
            cir.setReturnValue(false);
        }
    }
}
