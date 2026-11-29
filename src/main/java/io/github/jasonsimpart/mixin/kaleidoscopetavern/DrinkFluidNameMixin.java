package io.github.jasonsimpart.mixin.kaleidoscopetavern;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CGT adds native aging names to these virtual fluids; QF quality is displayed separately. */
@Pseudo
@Mixin(targets = "com.yision.creategearsandtavern.content.fluids.drink.KaleidoscopeDrinkFluid$KaleidoscopeDrinkFluidType",
        remap = false)
public abstract class DrinkFluidNameMixin {
    @Inject(method = "getDescription(Lnet/neoforged/neoforge/fluids/FluidStack;)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true)
    private void createdelightcore$plainDrinkName(FluidStack stack, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(((FluidType) (Object) this).getDescription());
    }
}
