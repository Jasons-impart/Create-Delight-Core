package io.github.jasonsimpart.mixin.create;

import com.simibubi.create.compat.jei.category.animations.AnimatedSpout;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Client-only JEI animation guard: Create 6.0.10's spout assumes at least one fluid. */
@Mixin(value = AnimatedSpout.class, remap = false)
public class AnimatedSpoutMixin {
    @Shadow(remap = false)
    private List<FluidStack> fluids;

    @Inject(
            method = "draw(Lnet/minecraft/client/gui/GuiGraphics;II)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 1
    )
    private void createdelightcore$skipEmptyFluidAnimation(
            GuiGraphics graphics,
            int xOffset,
            int yOffset,
            CallbackInfo ci
    ) {
        // Empty tag ingredients can reach JEI before resolving into a fluid stack.
        if (fluids == null || fluids.isEmpty()) {
            ci.cancel();
        }
    }
}
