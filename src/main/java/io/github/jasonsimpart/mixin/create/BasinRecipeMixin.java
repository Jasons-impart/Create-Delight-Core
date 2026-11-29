

package io.github.jasonsimpart.mixin.create;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.util.QualityUtils;
import java.util.List;

import de.cadentem.quality_food.util.Utils;
import io.github.jasonsimpart.content.recipe.BerrySyrupFluidMixingRecipe;
import io.github.jasonsimpart.content.util.QualityFoodUtil;
import io.github.jasonsimpart.content.util.StorageRecipeQuality;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.ArrayList;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;

@Mixin(
        value = {BasinRecipe.class},
        remap = false,
        priority = 1100 //覆盖quality food自己写的mixin
)
public abstract class BasinRecipeMixin {

    public BasinRecipeMixin() {
    }

    @Inject(
            method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("HEAD")
    )
    private static void createdelightcore$pushApplyingBasin(BasinBlockEntity basin, Recipe<?> recipe, boolean test, CallbackInfoReturnable<Boolean> cir) {
        BerrySyrupFluidMixingRecipe.pushApplyingBasin(basin);
    }

    @Inject(
            method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("RETURN")
    )
    private static void createdelightcore$popApplyingBasin(BasinBlockEntity basin, Recipe<?> recipe, boolean test, CallbackInfoReturnable<Boolean> cir) {
        BerrySyrupFluidMixingRecipe.popApplyingBasin(basin);
    }

    @ModifyVariable(
            method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;",
                    ordinal = 0,
                    shift = Shift.BY,
                    by = 2
            )
    )
    private static ItemStack quality_food$storeInput(ItemStack stack, @Local Ingredient ingredient,
            @Share("count") LocalIntRef count, @Share("weight") LocalDoubleRef weight,
            @Share("storageInputs") LocalRef<List<ItemStack>> inputs) {
        if (Utils.isValidItem(stack) && ingredient.test(stack)) {
            if (inputs.get() == null) inputs.set(new ArrayList<>());
            inputs.get().add(stack.copyWithCount(1));
            count.set(count.get() + 1);
            weight.set(weight.get() + QualityBridge.weight(QualityUtils.getQuality(stack)));
        }
        return stack;
    }

    @ModifyArg(
            method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;acceptOutputs(Ljava/util/List;Ljava/util/List;Z)Z"
            ),
            index = 0
    )
    private static List<ItemStack> quality_food$applyQuality(List<ItemStack> stacks,
            @Share("count") LocalIntRef count, @Share("weight") LocalDoubleRef weight,
            @Share("storageInputs") LocalRef<List<ItemStack>> inputs,
            @Local(argsOnly = true) Recipe<?> recipe, @Local(argsOnly = true) BasinBlockEntity basin) {
        List<ItemStack> consumed = inputs.get();
        inputs.set(null); // Separate Create's simulation pass and each subsequent batch.
        net.minecraft.world.level.Level level = basin.getLevel();
        net.minecraft.world.item.crafting.RecipeHolder<?> holder =
                io.github.jasonsimpart.util.RecipeIdentity.holderOf(recipe, level);
        if (holder == null || level == null) {
            return stacks;
        }
        if (StorageRecipeQuality.isConversion(holder, level)) {
            SimpleContainer snapshot = new SimpleContainer(consumed == null ? new ItemStack[0]
                    : consumed.toArray(ItemStack[]::new));
            return stacks.stream().map(stack -> StorageRecipeQuality.convert(stack, snapshot,
                    holder, level)).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        }
        if (StorageRecipeQuality.isExplicitlyExcluded(holder)) return stacks;
        if (ServerConfig.isNoQualityRecipe(holder, level.registryAccess())) return stacks;
        stacks.forEach((stack) -> QualityFoodUtil.applyQuality(stack, count.get(), weight.get(), null));
        return stacks;
    }
}
