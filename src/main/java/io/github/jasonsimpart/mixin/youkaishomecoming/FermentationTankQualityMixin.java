package io.github.jasonsimpart.mixin.youkaishomecoming;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidApi;
import io.github.jasonsimpart.compat.qualityfluids.QualityFluidRules;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import de.cadentem.quality_food.core.codecs.Quality;

/**
 * Roll once from the actual batch before native fermentation replaces its inputs.
 *
 * <p>1.21.1 removed {@code finishRecipe(...)}; the completion path is now inline in {@code tick()},
 * which assembles the result right before it closes the lid and clears the recipe. Capture the batch
 * at that call site and apply the quality at the end of the same tick.</p>
 */
@Pseudo
@Mixin(targets = "dev.xkmc.youkaishomecoming.content.pot.ferment.FermentationTankBlockEntity", remap = false)
public abstract class FermentationTankQualityMixin {
    @Shadow(remap = false)
    private RecipeHolder<?> recipe;

    @Shadow(remap = false)
    public abstract IItemHandler getItemHandler(Direction direction);

    @Inject(method = "tick", at = @At(value = "INVOKE",
            target = "Ldev/xkmc/youkaishomecoming/content/pot/ferment/FermentationRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            shift = At.Shift.BEFORE))
    private void createdelightcore$captureInput(CallbackInfo ci,
                                                @Share("batchQuality") LocalRef<Quality> quality,
                                                @Share("qualityTank") LocalRef<IFluidHandler> tank,
                                                @Share("qualityResults") LocalRef<List<ItemStack>> results) {
        var tileEntity = (BlockEntity) (Object) this;
        var level = tileEntity.getLevel();
        if (level == null) return;

        var holder = recipe;
        if (holder == null) return;
        Object value = holder.value();
        if (!(value instanceof SimpleFermentationRecipeAccessor accessor)) return;

        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, tileEntity.getBlockPos(), null);
        if (handler == null) return;

        List<ItemStack> items = new ArrayList<>();
        IItemHandler inventory = getItemHandler(null);
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack item = inventory.getStackInSlot(slot);
            if (!item.isEmpty()) items.add(item.copy());
        }
        FluidStack fluid = handler.getFluidInTank(0).copy();
        quality.set(QualityFluidRules.rollBasinQuality(items,
                fluid.isEmpty() ? List.of() : List.of(fluid)));
        tank.set(handler);
        results.set(accessor.createdelightcore$getResults());
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void createdelightcore$inheritQuality(CallbackInfo ci,
                                                  @Share("batchQuality") LocalRef<Quality> quality,
                                                  @Share("qualityTank") LocalRef<IFluidHandler> tank,
                                                  @Share("qualityResults") LocalRef<List<ItemStack>> results) {
        if (quality.get() == null || tank.get() == null) return;
        var templates = results.get();
        if (templates == null) return;

        IItemHandler inventory = getItemHandler(null);
        if (!(inventory instanceof net.neoforged.neoforge.items.IItemHandlerModifiable modifiable)) return;
        for (int slot = 0; slot < modifiable.getSlots(); slot++) {
            ItemStack output = modifiable.getStackInSlot(slot);
            if (!output.isEmpty() && templates.stream().anyMatch(template -> template.is(output.getItem()))) {
                modifiable.setStackInSlot(slot, QualityFluidRules.applyItemOutputQuality(quality.get(),
                        QualityFluidApi.clearItemQuality(output)));
            }
        }
        FluidStack output = tank.get().getFluidInTank(0);
        if (QualityFluidApi.canCarryQuality(output)) {
            FluidStack qualified = QualityFluidRules.applyFluidOutputQuality(quality.get(), output.copy());
            // BaseTank returns its live stack; native assemble copied the output template.
            output.remove(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            var qualifiedData = qualified.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (qualifiedData != null) output.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, qualifiedData);
        }
        BlockEntity tile = (BlockEntity) (Object) this;
        tile.setChanged();
        if (tile.getLevel() != null) {
            tile.getLevel().sendBlockUpdated(tile.getBlockPos(), tile.getBlockState(), tile.getBlockState(), 3);
        }
    }
}
