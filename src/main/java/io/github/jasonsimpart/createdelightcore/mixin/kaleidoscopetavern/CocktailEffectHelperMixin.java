package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.util.CocktailEffectHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = CocktailEffectHelper.class, remap = false)
public abstract class CocktailEffectHelperMixin {
    @WrapOperation(method = "collectFromStorage", at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/BottleBlockItem;getBrewLevel(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int createdelightcore$qualityWineEffectLevel(ItemStack stack, Operation<Integer> original) {
        // Create filling and old bottles may lack BrewLevel. Use the same effect tier as direct drinking.
        return TavernQuality.isQualityWine(stack) ? TavernQuality.NORMAL_BREW_LEVEL : original.call(stack);
    }
}
