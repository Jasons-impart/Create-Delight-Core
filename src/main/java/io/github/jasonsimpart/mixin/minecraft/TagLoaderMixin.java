package io.github.jasonsimpart.mixin.minecraft;

import io.github.jasonsimpart.compat.unification.ItemUnification;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

@Mixin(TagLoader.class)
public abstract class TagLoaderMixin {
    @Shadow
    @Final
    private String directory;

    @Shadow
    @Final
    Function<ResourceLocation, Optional<?>> idToValue;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "loadAndBuild", at = @At("RETURN"), cancellable = true)
    private void createdelightcore$unifyItemTags(ResourceManager resourceManager, CallbackInfoReturnable<Map> cir) {
        if (!ItemUnification.isItemTagDirectory(this.directory)) {
            return;
        }
        ItemUnification.ensureLoaded(resourceManager);
        Map<ResourceLocation, Collection<?>> tags = (Map<ResourceLocation, Collection<?>>) cir.getReturnValue();
        if (tags == null) {
            return;
        }
        cir.setReturnValue((Map) ItemUnification.applyToItemTags(tags, this.idToValue));
    }
}
