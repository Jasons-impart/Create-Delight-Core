package io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/** Unifies external 250 mB cocktail drinks and milk bottles with CGT's shaker fluid view. */
public final class TavernShakerFluids {
    public static final int SLOT_AMOUNT = 250;

    private TavernShakerFluids() {}

    public static FluidStack toSourceFluid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return FluidStack.EMPTY;
        var probe = stack.copyWithCount(1);
        var handler = probe.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (handler == null || handler.getTanks() <= 0 || handler.getTankCapacity(0) != SLOT_AMOUNT) {
            return FluidStack.EMPTY;
        }
        FluidStack held = handler.getFluidInTank(0);
        if (held.isEmpty() || held.getAmount() != SLOT_AMOUNT) {
            return FluidStack.EMPTY;
        }
        return ModList.get().isLoaded("quality_food_fluids")
                ? QualityFoodFluidsApi.copyItemQualityToFluid(probe, held)
                : held.copy();
    }

    public static Optional<ItemStack> toExternalIngredient(FluidStack resource) {
        if (resource == null || resource.isEmpty() || resource.getAmount() < SLOT_AMOUNT) {
            return Optional.empty();
        }
        boolean qffLoaded = ModList.get().isLoaded("quality_food_fluids");
        if (qffLoaded) {
            if (QualityFoodFluidsApi.clearQuality(resource).hasTag()) return Optional.empty();
        } else if (resource.hasTag()) {
            return Optional.empty();
        }
        var tagManager = ForgeRegistries.ITEMS.tags();
        if (tagManager == null) return Optional.empty();
        var tag = tagManager.getTag(TagMod.COCKTAIL_INGREDIENT);
        Fluid fluid = resource.getFluid();
        for (Item item : tag) {
            if (item instanceof BottleBlockItem || item instanceof PotionItem) continue;
            if (!matchesFluid(item, fluid)) continue;
            ItemStack result = new ItemStack(item);
            if (qffLoaded) {
                Quality quality = QualityFoodFluidsApi.getQuality(resource);
                if (quality.level() > 0) {
                    result = QualityFoodFluidsApi.applyItemQuality(result, quality);
                }
            }
            return BottleBlockItem.isValidForShaker(result) ? Optional.of(result) : Optional.empty();
        }
        return Optional.empty();
    }

    private static boolean matchesFluid(Item item, Fluid fluid) {
        ItemFluidContainers.Rule rule = ItemFluidContainers.findForItem(item);
        if (rule != null) {
            return rule.amount() == SLOT_AMOUNT && fluid.isSame(rule.fluid());
        }
        var probe = item.getDefaultInstance().copyWithCount(1);
        var handler = probe.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (handler == null || handler.getTanks() <= 0 || handler.getTankCapacity(0) != SLOT_AMOUNT) {
            return false;
        }
        FluidStack held = handler.getFluidInTank(0);
        return !held.isEmpty() && held.getAmount() == SLOT_AMOUNT && fluid.isSame(held.getFluid());
    }
}
