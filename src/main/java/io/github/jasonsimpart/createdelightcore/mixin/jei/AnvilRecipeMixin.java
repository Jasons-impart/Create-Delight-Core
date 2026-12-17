package io.github.jasonsimpart.createdelightcore.mixin.jei;

import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;

@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.anvil.AnvilRecipe", remap = false)
public abstract class AnvilRecipeMixin {
    // Stream.distinct() hashes every recipe. The record's outputs are a transforming
    // list that builds enchanted stacks on access. A subset of record fields suffices
    // for hashCode, while equals still compares outputs in case of collisions.
    @Inject(method = "hashCode", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$hashInputs(CallbackInfoReturnable<Integer> cir) {
        IJeiAnvilRecipe recipe = (IJeiAnvilRecipe) this;
        cir.setReturnValue(Objects.hash(recipe.getUid(), recipe.getLeftInputs(), recipe.getRightInputs()));
    }
}
