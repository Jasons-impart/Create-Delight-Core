package io.github.jasonsimpart.mixin.client.createnewage;

import io.github.jasonsimpart.client.ponder.FilteringPonderHelpers;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "org.antarcticgardens.cna.content.ponders.CNAPonders", remap = false)
public abstract class CNAPondersMixin {
    @ModifyVariable(
            method = "registerScenes(Lnet/createmod/ponder/api/registration/PonderSceneRegistrationHelper;)V",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private PonderSceneRegistrationHelper<ResourceLocation> createdelightcore$filterScenes(
            PonderSceneRegistrationHelper<ResourceLocation> helper) {
        return FilteringPonderHelpers.filterCreateNewAgeScenes(helper);
    }

    @ModifyVariable(
            method = "registerTags(Lnet/createmod/ponder/api/registration/PonderTagRegistrationHelper;)V",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private PonderTagRegistrationHelper<ResourceLocation> createdelightcore$filterTags(
            PonderTagRegistrationHelper<ResourceLocation> helper) {
        return FilteringPonderHelpers.filterCreateNewAgeTags(helper);
    }
}
