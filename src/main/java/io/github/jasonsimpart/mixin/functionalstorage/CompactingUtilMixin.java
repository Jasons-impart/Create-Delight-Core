package io.github.jasonsimpart.mixin.functionalstorage;

import com.buuz135.functionalstorage.util.CompactingUtil;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = CompactingUtil.class, remap = false)
public abstract class CompactingUtilMixin {
    @Unique
    private static ItemStack createdelightcore$copyWithQuality(ItemStack result, ItemStack source) {
        if (result == null || result.isEmpty() || source == null || source.isEmpty()) {
            return result;
        }
        Quality quality = QualityUtils.getQuality(source);
        if (quality == null || quality == Quality.NONE || quality.level() <= 0) {
            return result;
        }
        ItemStack copy = result.copy();
        QualityUtils.applyQuality(copy, quality);
        return copy;
    }

    @ModifyArg(
            method = "findAllMatchingRecipes",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"),
            index = 0
    )
    private Object createdelightcore$preserveCraftingQuality(Object arg,
                                                             @Local(argsOnly = true) CraftingInput crafting) {
        if (!(arg instanceof ItemStack result) || crafting == null || crafting.size() <= 0) {
            return arg;
        }
        return createdelightcore$copyWithQuality(result, crafting.getItem(0));
    }

    @ModifyArg(
            method = "findUpperTier",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;<init>(Lnet/minecraft/world/item/ItemStack;I)V"
            ),
            index = 0
    )
    private ItemStack createdelightcore$preserveUpperTierQuality(ItemStack result,
                                                                @Local(argsOnly = true) ItemStack stack) {
        return createdelightcore$copyWithQuality(result, stack);
    }

    @ModifyArg(
            method = "findLowerTier",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/buuz135/functionalstorage/util/CompactingUtil$Result;<init>(Lnet/minecraft/world/item/ItemStack;I)V"
            ),
            index = 0
    )
    private ItemStack createdelightcore$preserveLowerTierQuality(ItemStack result,
                                                                @Local(argsOnly = true) ItemStack stack) {
        return createdelightcore$copyWithQuality(result, stack);
    }
}
