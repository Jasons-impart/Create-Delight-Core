package io.github.jasonsimpart.mixin.moonlight;

import net.mehvahdjukaar.moonlight.api.fluids.SoftFluidStack;
import net.mehvahdjukaar.moonlight.api.fluids.platform.SoftFluidStackImpl;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SoftFluidStackImpl.class, remap = false)
public abstract class SoftFluidStackImplMixin {
    private static final String ORIGINAL_FORGE_FLUID_TAG = "CreatedelightCoreOriginalForgeFluid";

    @Inject(method = "fromForgeFluid", at = @At("RETURN"), cancellable = true)
    private static void createdelightcore$rememberOriginalForgeFluid(FluidStack forgeStack,
                                                                     CallbackInfoReturnable<SoftFluidStack> cir) {
        SoftFluidStack softStack = cir.getReturnValue();
        if (forgeStack.isEmpty() || softStack == null || softStack.isEmpty()) {
            return;
        }

        Fluid originalFluid = forgeStack.getFluid();
        if (originalFluid == softStack.getVanillaFluid()) {
            return;
        }

        ResourceLocation originalId = BuiltInRegistries.FLUID.getKey(originalFluid);
        if (originalId == null) {
            return;
        }

        net.minecraft.world.item.component.CustomData existing =
                softStack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        CompoundTag tag = existing == null ? new CompoundTag() : existing.copyTag();
        tag.putString(ORIGINAL_FORGE_FLUID_TAG, originalId.toString());
        softStack.getComponents().set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(tag));
        cir.setReturnValue(softStack);
    }

    @Inject(method = "toForgeFluid(Lnet/mehvahdjukaar/moonlight/api/fluids/SoftFluidStack;)Lnet/neoforged/neoforge/fluids/FluidStack;",
            at = @At("RETURN"), cancellable = true)
    private static void createdelightcore$restoreOriginalForgeFluid(SoftFluidStack softStack,
                                                                    CallbackInfoReturnable<FluidStack> cir) {
        net.minecraft.world.item.component.CustomData existing =
                softStack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (existing == null || existing.isEmpty()) {
            return;
        }
        CompoundTag tag = existing.copyTag();
        if (!tag.contains(ORIGINAL_FORGE_FLUID_TAG)) {
            return;
        }

        Fluid originalFluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString(ORIGINAL_FORGE_FLUID_TAG)));
        if (originalFluid == null || originalFluid == Fluids.EMPTY) {
            return;
        }

        FluidStack restored = new FluidStack(originalFluid, cir.getReturnValue().getAmount());
        CompoundTag restoredTag = tag.copy();
        restoredTag.remove(ORIGINAL_FORGE_FLUID_TAG);
        if (!restoredTag.isEmpty()) {
            restored.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.of(restoredTag));
        }
        cir.setReturnValue(restored);
    }
}
