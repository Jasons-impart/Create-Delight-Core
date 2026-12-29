package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = PackageItem.class, remap = false)
public abstract class PackageItemMixin {
    // Only resize the reader. Keep Create's normal packing limit and preserve gaps
    // because fillItemStackHandler writes every index up to the last occupied slot.
    @ModifyConstant(method = "getContents", constant = @Constant(intValue = PackageItem.SLOTS), require = 1)
    private static int createdelightcore$contentsCapacity(int original, ItemStack box) {
        var contents = box.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY);
        return Math.max(original, contents.getSlots());
    }
}
