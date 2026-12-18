package io.github.jasonsimpart.compat.qualityfluids;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import de.cadentem.quality_food.core.codecs.Quality;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 工作盆产出的品质继承。
 * <p>
 * 1.20.1 版本用一套 ticket/上下文栈在配方处理期间挂起品质信息（{@code begin}/{@code end}/
 * {@code ensureTicket}）。1.21.1 侧没有对应的处理回调时序差异需要缓存，改为在写回产出的那一刻
 * 现取输入品质，因此上下文栈相关方法保留为空实现，只让语义入口一致。
 */
public final class BasinRecipeQualityContext {

    /** 1.20.1 用于记录一次配方处理上下文，1.21.1 无需缓存。 */
    public static void begin(BasinBlockEntity basin, Recipe<?> recipe, boolean simulate) {
        // 无状态：产出时直接读取工作盆输入
    }

    public static void end() {
        // 无状态
    }

    /**
     * 把输入品质写到本批产出上。
     *
     * @param outputItems  可变物品产出列表，命中时原地替换元素
     * @param outputFluids 可变流体产出列表，命中时原地替换元素
     * @return 是否发生了改动
     */
    public static boolean applyToOutputs(BasinBlockEntity basin, List<ItemStack> outputItems,
                                         List<FluidStack> outputFluids, boolean simulate) {
        if (basin == null || simulate) {
            return false;
        }
        Quality quality = rollQualityFromBasin(basin);
        if (quality == Quality.NONE) {
            return false;
        }
        boolean changed = false;
        if (outputItems != null) {
            for (int i = 0; i < outputItems.size(); i++) {
                ItemStack original = outputItems.get(i);
                ItemStack qualified = QualityFluidRules.applyItemOutputQuality(quality, original);
                if (qualified != original) {
                    outputItems.set(i, qualified);
                    changed = true;
                }
            }
        }
        if (outputFluids != null) {
            for (int i = 0; i < outputFluids.size(); i++) {
                FluidStack original = outputFluids.get(i);
                FluidStack qualified = QualityFluidRules.applyFluidOutputQuality(quality, original);
                if (qualified != original) {
                    outputFluids.set(i, qualified);
                    changed = true;
                }
            }
        }
        return changed;
    }

    public static void finishOutputs(BasinBlockEntity basin, List<ItemStack> outputItems,
                                     List<FluidStack> outputFluids, boolean simulate, boolean changed) {
        // 无状态
    }

    public static void ensureTicket(BasinBlockEntity basin, Recipe<?> recipe) {
        // 无状态
    }

    private static Quality rollQualityFromBasin(BasinBlockEntity basin) {
        List<ItemStack> items = new ArrayList<>();
        var inventory = basin.getInputInventory();
        if (inventory != null) {
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    items.add(stack);
                }
            }
        }
        List<FluidStack> fluids = new ArrayList<>();
        if (basin.inputTank != null) {
            IFluidHandler handler = basin.inputTank.getPrimaryHandler();
            for (int i = 0; i < handler.getTanks(); i++) {
                FluidStack stack = handler.getFluidInTank(i);
                if (!stack.isEmpty()) {
                    fluids.add(stack);
                }
            }
        }
        return QualityFluidRules.rollBasinQuality(items, fluids);
    }

    private BasinRecipeQualityContext() {
    }
}
