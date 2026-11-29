package io.github.jasonsimpart.mixin.youkaishomecoming;

import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidApi;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import de.cadentem.quality_food.core.codecs.Quality;

/** Youkai's bottle capabilities construct their fluid without copying item NBT. */
@Pseudo
@Mixin(targets = {
        "dev.xkmc.youkaishomecoming.content.item.fluid.SakeFluidWrapper",
        "dev.xkmc.youkaishomecoming.content.item.fluid.SlipFluidWrapper"
}, remap = false)
public abstract class SakeFluidQualityMixin {
    @Shadow(remap = false) protected ItemStack container;

    @Inject(method = "getFluid", at = @At("RETURN"), cancellable = true)
    private void createdelightcore$inheritBottleQuality(CallbackInfoReturnable<FluidStack> cir) {
        FluidStack fluid = cir.getReturnValue();
        if (fluid.isEmpty()) return;
        var container = ((IFluidHandlerItem) this).getContainer();
        // Partially filled slip bottles already store the fluid and its quality in SakeFluid.
        var itemTag = io.github.jasonsimpart.content.util.ItemNbt.get(container);
        if (itemTag != null && itemTag.contains("SakeFluid", 10)) return;
        // The high-level emptying helper also reads this capability, which would recurse here.
        if (QualityFluidApi.canCarryQuality(fluid)) {
            cir.setReturnValue(QualityFluidApi.withQuality(fluid, QualityUtils.getQuality(container)));
        }
    }

    @Inject(method = "setFluid", at = @At("RETURN"))
    private void createdelightcore$inheritFilledFluidQuality(FluidStack fluid, CallbackInfo ci) {
        // A full slip bottle is replaced by a fresh item and no longer has embedded fluid NBT.
        // This capability owns its container; write only its quality without re-entering fluid helpers.
        io.github.jasonsimpart.compat.qualityfood.QualityBridge.clear(container);
        Quality quality = QualityFluidApi.getQuality(fluid);
        if (quality != Quality.NONE) QualityUtils.applyQuality(container, quality);
    }
}
