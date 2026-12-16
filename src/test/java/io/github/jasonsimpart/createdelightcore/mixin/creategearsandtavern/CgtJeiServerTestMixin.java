package io.github.jasonsimpart.createdelightcore.mixin.creategearsandtavern;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import net.minecraft.world.SimpleContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keep JVM verification of the unrelated shaker preview from resolving ClientLevel on the GameTest server. */
@Pseudo
@Mixin(targets = "com.yision.creategearsandtavern.compat.jei.CGTJeiPlugin", remap = false)
public abstract class CgtJeiServerTestMixin {
    @Redirect(method = "lambda$createSignatureInput$1", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/crafting/recipe/ShakerRecipe;matches(Lnet/minecraft/world/SimpleContainer;Lnet/minecraft/world/level/Level;)Z"))
    private static boolean createdelightcore$rejectClientPreview(ShakerRecipe recipe, SimpleContainer input,
                                                                 @Coerce Object level) {
        throw new AssertionError("JEI fluid subtype registration must not run client-side shaker previews");
    }
}
