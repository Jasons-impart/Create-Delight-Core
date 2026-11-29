package io.github.jasonsimpart.mixin.sophisticatedbackpacks;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = UpgradeWrapperBase.class, remap = false)
public interface UpgradeWrapperBaseAccessor {
    @Accessor("storageWrapper")
    IStorageWrapper createdelightcore$getStorageWrapper();

    @Accessor("upgrade")
    ItemStack createdelightcore$getUpgrade();
}
