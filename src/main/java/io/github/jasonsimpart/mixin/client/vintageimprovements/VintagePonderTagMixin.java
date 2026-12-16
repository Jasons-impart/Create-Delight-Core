package io.github.jasonsimpart.mixin.client.vintageimprovements;

import io.github.jasonsimpart.client.ponder.FilteringPonderHelpers;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.negodya1.vintageimprovements.infrastructure.ponder.VintagePonderTag", remap = false)
public abstract class VintagePonderTagMixin {
    @ModifyVariable(
            method = "register(Lnet/createmod/ponder/api/registration/PonderTagRegistrationHelper;)V",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private static PonderTagRegistrationHelper<ResourceLocation> createdelightcore$filterTags(
            PonderTagRegistrationHelper<ResourceLocation> helper) {
        return FilteringPonderHelpers.filterVintageTags(helper);
    }
}
