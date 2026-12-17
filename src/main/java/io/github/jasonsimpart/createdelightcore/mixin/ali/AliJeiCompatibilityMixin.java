package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.yanny.ali.jei.compatibility.JeiCompatibility;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = JeiCompatibility.class, remap = false)
public abstract class AliJeiCompatibilityMixin {
    @Redirect(method = "lambda$registerData$14", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/resources/ResourceLocation;getPath()Ljava/lang/String;", remap = true),
            require = 1, allow = 1)
    private static String createdelightcore$keepProfessionNamespace(ResourceLocation professionId) {
        String path = professionId.getPath();
        return ResourceLocation.DEFAULT_NAMESPACE.equals(professionId.getNamespace())
                ? path : professionId.getNamespace() + "." + path;
    }
}
