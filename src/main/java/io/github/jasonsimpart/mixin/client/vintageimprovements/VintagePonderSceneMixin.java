package io.github.jasonsimpart.mixin.client.vintageimprovements;

import io.github.jasonsimpart.client.ponder.FilteringPonderHelpers;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.negodya1.vintageimprovements.infrastructure.ponder.VintagePonderScene", remap = false)
public abstract class VintagePonderSceneMixin {
    @ModifyVariable(
            method = "register(Lnet/createmod/ponder/api/registration/PonderSceneRegistrationHelper;)V",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private static PonderSceneRegistrationHelper<ResourceLocation> createdelightcore$filterScenes(
            PonderSceneRegistrationHelper<ResourceLocation> helper) {
        return FilteringPonderHelpers.filterVintageScenes(helper);
    }
}
