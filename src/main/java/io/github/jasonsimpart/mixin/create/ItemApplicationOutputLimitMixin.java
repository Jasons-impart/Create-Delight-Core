package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemApplicationRecipe.class, remap = false)
public abstract class ItemApplicationOutputLimitMixin {
    @Inject(method = "getMaxOutputCount", at = @At("HEAD"), cancellable = true)
    private void modifyMaxOutputCount(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(32);
    }
}
