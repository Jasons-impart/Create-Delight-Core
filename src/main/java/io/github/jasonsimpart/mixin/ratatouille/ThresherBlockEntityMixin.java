package io.github.jasonsimpart.mixin.ratatouille;

import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;
import org.forsteri.ratatouille.content.thresher.ThresherBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import de.cadentem.quality_food.core.codecs.Quality;

@Mixin(ThresherBlockEntity.class)
public class ThresherBlockEntityMixin {
    @Unique
    private static final ThreadLocal<Quality> create_Delight_Core$INPUT = new ThreadLocal<>();
    @Inject(method = "process", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    public void process$storeInput(CallbackInfo ci, @Local ItemStack itemStack) {
        create_Delight_Core$INPUT.set(QualityUtils.getQuality(itemStack));
    }
    @ModifyArg(method = "lambda$process$1", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/items/ItemHandlerHelper;insertItemStacked(Lnet/neoforged/neoforge/items/IItemHandler;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"), index = 1, remap = false)
    public ItemStack applyQuality(ItemStack stack) {
        QualityUtils.applyQuality(stack, create_Delight_Core$INPUT.get());
        return stack;
    }
}








