package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlazeBurnerBlock.class)
public class BlazeBurnerBlockMixin {
    @Redirect(method = "tryInsert", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private static void tryInsert(ItemStack instance, int p_41775_) {
        var handler = instance.getCapability(Capabilities.FluidHandler.ITEM);
        if (handler == null) {
            instance.shrink(p_41775_);
        } else if (instance.hasCraftingRemainingItem()) {
            instance.shrink(p_41775_);
        }
    }
}
