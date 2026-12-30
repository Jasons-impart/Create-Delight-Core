package io.github.jasonsimpart.mixin.jei;

import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;

/**
 * Standalone JEI performance/identity optimization: the AnvilRecipe record's
 * generated hashCode hashes the potentially large output stacks; stream
 * distinct() only needs a stable subset hash, while equals still compares all
 * components (including outputs) to resolve collisions.
 */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe", remap = false)
public abstract class AnvilRecipeMixin {
    @Inject(
            method = "hashCode",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 1
    )
    private void createdelightcore$hashInputs(CallbackInfoReturnable<Integer> cir) {
        IJeiAnvilRecipe recipe = (IJeiAnvilRecipe) this;
        cir.setReturnValue(Objects.hash(recipe.getUid(), recipe.getLeftInputs(), recipe.getRightInputs()));
    }
}
