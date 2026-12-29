package io.github.jasonsimpart.mixin.create;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = PackageRepackageHelper.class, remap = false)
public abstract class PackageRepackageHelperMixin {
    // repackBasedOnRecipes debits the summary for every pattern entry before building its
    // packages. Fail closed before any debit when a recipe pattern exceeds the 81-slot
    // Packager ceiling; returning an empty list lets repack() fall through to its normal
    // 9-slot packing of the untouched summary.
    @Inject(method = "repackBasedOnRecipes", at = @At("HEAD"), cancellable = true)
    private static void createdelightcore$rejectOversizedRecipePattern(
            InventorySummary summary,
            PackageOrderWithCrafts orderContext,
            String address,
            RandomSource random,
            CallbackInfoReturnable<List<BigItemStack>> cir) {
        if (orderContext == null) {
            return;
        }
        for (PackageOrderWithCrafts.CraftingEntry entry : orderContext.orderedCrafts()) {
            if (entry.pattern().stacks().size() > 81) {
                cir.setReturnValue(new ArrayList<>());
                return;
            }
        }
    }

    // repackBasedOnRecipes allocates one ItemStackHandler per crafting entry and copies
    // min(pattern.stacks().size(), handler.getSlots()) entries into it. Size that handler
    // to the current recipe pattern, bounded by the 9x9 (81-slot) Packager ceiling.
    @ModifyArg(
            method = "repackBasedOnRecipes",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/items/ItemStackHandler;<init>(I)V"),
            index = 0,
            require = 1
    )
    private static int createdelightcore$recipePatternSlots(
            int original,
            @Local PackageOrderWithCrafts.CraftingEntry craftingEntry) {
        return Math.max(original, Math.min(81, craftingEntry.pattern().stacks().size()));
    }
}
