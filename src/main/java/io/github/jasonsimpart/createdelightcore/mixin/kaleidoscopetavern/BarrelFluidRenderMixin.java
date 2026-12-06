package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.util.RenderUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopetavern.client.render.block.BarrelBlockEntityRender", remap = false)
public abstract class BarrelFluidRenderMixin {
    @WrapOperation(method = "renderFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/capability/templates/FluidTank;getFluidAmount()I"))
    private int createdelightcore$renderFillLevel(FluidTank tank, Operation<Integer> original,
                                                   @Local(argsOnly = true) BarrelBlockEntity barrel) {
        var output = ((TavernBarrelAccess) barrel).createdelightcore$getFluidOutput();
        return output == null ? original.call(tank) : output.amount();
    }

    @WrapOperation(method = "renderFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/capability/templates/FluidTank;getFluid()Lnet/minecraftforge/fluids/FluidStack;"))
    private FluidStack createdelightcore$renderProductFluid(FluidTank tank, Operation<FluidStack> original,
                                                            @Local(argsOnly = true) BarrelBlockEntity barrel,
                                                            @Share("renderedFluid") LocalRef<FluidStack> renderedFluid) {
        var output = ((TavernBarrelAccess) barrel).createdelightcore$getFluidOutput();
        FluidStack stack = output == null ? original.call(tank) : output.visibleFluid();
        renderedFluid.set(stack);
        return stack;
    }

    @WrapOperation(method = "renderFluid", at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/util/RenderUtils;renderFluid(Lnet/minecraft/world/level/material/Fluid;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIF)V"))
    private void createdelightcore$renderWithFluidTint(Fluid fluid, PoseStack pose, MultiBufferSource buffers,
                                                       int light, int size, float height, Operation<Void> original,
                                                       @Share("renderedFluid") LocalRef<FluidStack> renderedFluid) {
        // Tavern's Fluid overload loses the components used by CGT and potion fluids to choose their tint.
        FluidStack stack = renderedFluid.get();
        if (stack == null || stack.isEmpty()) {
            original.call(fluid, pose, buffers, light, size, height);
            return;
        }
        var extensions = IClientFluidTypeExtensions.of(stack.getFluid());
        var texture = extensions.getStillTexture(stack);
        if (texture == null) {
            original.call(fluid, pose, buffers, light, size, height);
            return;
        }
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        RenderUtils.renderSurface(pose, buffers, sprite, extensions.getTintColor(stack), light,
                Mth.clamp(size, 1, 16), height);
    }
}
