package io.github.jasonsimpart.content.recipe;

import com.gumillea.cosmopolitan.core.misc.BerrfectFlavorHelper;
import com.gumillea.cosmopolitan.core.reg.CosmoFluids;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import io.github.jasonsimpart.registry.ModFluids;
import io.github.jasonsimpart.registry.ModRecipeTypes;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 浆果糖浆混合：产出哪种糖浆取决于投入的四颗浆果的口味。
 * <p>
 * 配方本体只在 JEI 里作为展示用（真实产出由 {@link #getFluidResults()} 在压榨时动态决定）。
 */
public class BerrySyrupFluidMixingRecipe extends BasinRecipe {
    public static final int BERRY_COUNT = 4;
    public static final int SYRUP_AMOUNT = 250;
    /**
     * 1.20.1 用的是 Forge 的 {@code forge:berries}，1.21.1 公共标签改名到 {@code c:berries}。
     */
    private static final TagKey<Item> BERRIES_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "berries"));
    private static final Ingredient BERRIES = Ingredient.of(BERRIES_TAG);
    private static final ThreadLocal<Deque<BasinBlockEntity>> APPLYING_BASINS =
            ThreadLocal.withInitial(ArrayDeque::new);

    public BerrySyrupFluidMixingRecipe(com.simibubi.create.content.processing.recipe.ProcessingRecipeParams params) {
        super(ModRecipeTypes.BERRY_SYRUP_FLUID_MIXING, params);
    }

    public static void pushApplyingBasin(BasinBlockEntity basin) {
        APPLYING_BASINS.get().push(basin);
    }

    public static void popApplyingBasin(BasinBlockEntity basin) {
        Deque<BasinBlockEntity> basins = APPLYING_BASINS.get();
        if (!basins.isEmpty() && basins.peek() == basin) {
            basins.pop();
        } else {
            basins.remove(basin);
        }
        if (basins.isEmpty()) {
            APPLYING_BASINS.remove();
        }
    }

    @Override
    public NonNullList<FluidStack> getFluidResults() {
        List<ItemStack> berries = getApplyingBerries();
        if (berries.size() == BERRY_COUNT) {
            return fluidResults(fluidForFlavor(BerrfectFlavorHelper.getFlavorFromIngredients(berries)));
        }
        return representativeFluidResults();
    }

    public NonNullList<FluidStack> getJeiFluidResults() {
        return previewFluidResults();
    }

    private static List<ItemStack> getApplyingBerries() {
        BasinBlockEntity basin = currentBasin();
        if (basin == null) {
            return List.of();
        }

        // 1.21.1 的盆地输入槽直接暴露为 SmartInventory，不需要再走方块能力查询。
        IItemHandler items = basin.getInputInventory();
        if (items == null) {
            return List.of();
        }

        List<ItemStack> berries = new ArrayList<>(BERRY_COUNT);
        int[] extractedItemsFromSlot = new int[items.getSlots()];

        Ingredients:
        for (int ingredient = 0; ingredient < BERRY_COUNT; ingredient++) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stackInSlot = items.getStackInSlot(slot);
                if (stackInSlot.getCount() <= extractedItemsFromSlot[slot]) {
                    continue;
                }
                ItemStack extracted = items.extractItem(slot, 1, true);
                if (!BERRIES.test(extracted)) {
                    continue;
                }
                ItemStack berry = extracted.copy();
                berry.setCount(1);
                berries.add(berry);
                extractedItemsFromSlot[slot]++;
                continue Ingredients;
            }
            return List.of();
        }

        return berries;
    }

    @Nullable
    private static BasinBlockEntity currentBasin() {
        Deque<BasinBlockEntity> basins = APPLYING_BASINS.get();
        return basins.isEmpty() ? null : basins.peek();
    }

    private static NonNullList<FluidStack> previewFluidResults() {
        NonNullList<FluidStack> results = NonNullList.create();
        results.add(syrup(CosmoFluids.SWEET_BERRY_SYRUP.get()));
        results.add(syrup(CosmoFluids.SOUR_BERRY_SYRUP.get()));
        results.add(syrup(CosmoFluids.BITTER_BERRY_SYRUP.get()));
        results.add(syrup(CosmoFluids.SPICY_BERRY_SYRUP.get()));
        results.add(syrup(CosmoFluids.STRANGE_BERRY_SYRUP.get()));
        return results;
    }

    private static NonNullList<FluidStack> representativeFluidResults() {
        return fluidResults(syrup(CosmoFluids.SWEET_BERRY_SYRUP.get()));
    }

    private static NonNullList<FluidStack> fluidResults(FluidStack stack) {
        NonNullList<FluidStack> results = NonNullList.create();
        results.add(stack);
        return results;
    }

    private static FluidStack fluidForFlavor(String flavor) {
        return switch (flavor) {
            case "sour" -> syrup(CosmoFluids.SOUR_BERRY_SYRUP.get());
            case "bitter" -> syrup(CosmoFluids.BITTER_BERRY_SYRUP.get());
            case "spicy" -> syrup(CosmoFluids.SPICY_BERRY_SYRUP.get());
            case "strange" -> syrup(CosmoFluids.STRANGE_BERRY_SYRUP.get());
            default -> syrup(CosmoFluids.SWEET_BERRY_SYRUP.get());
        };
    }

    private static FluidStack syrup(Fluid fluid) {
        return new FluidStack(fluid, SYRUP_AMOUNT);
    }

    /**
     * 构造一条仅供 JEI 展示的糖浆混合配方。
     */
    public static BerrySyrupFluidMixingRecipe create(ResourceLocation id) {
        StandardProcessingRecipe.Builder<BerrySyrupFluidMixingRecipe> builder =
                new StandardProcessingRecipe.Builder<>(BerrySyrupFluidMixingRecipe::new, id);
        for (int i = 0; i < BERRY_COUNT; i++) {
            builder.require(BERRIES);
        }
        builder.require(ModFluids.BASE_SYRUP_FLUID.source().get(), SYRUP_AMOUNT);
        return builder.build();
    }
}
