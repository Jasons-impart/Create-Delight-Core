package io.github.jasonsimpart.compat.qualityfluids;

import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 机器产出物继承品质的规则。
 * <p>
 * 对应 1.20.1 的 {@code QualityFoodFluidsCreateRules}。1.21.1 的物品品质存放在数据组件里，
 * 流体品质通过 {@link QualityFluidApi} 读写，因此这里只负责"取一个代表品质再分发到各输出"。
 */
public final class QualityFluidRules {

    /** 容器倒空：容器上的品质转写到流出的流体。 */
    public static FluidStack applyEmptyingQuality(ItemStack container, FluidStack drained) {
        if (drained == null || drained.isEmpty()) {
            return drained;
        }
        return QualityFluidApi.withQuality(drained, QualityFluidApi.getItemQuality(container));
    }

    /** 灌装：流体的品质转写到被灌装的物品。 */
    public static ItemStack applyFillingQuality(FluidStack fluid, ItemStack filled) {
        if (filled == null || filled.isEmpty()) {
            return filled;
        }
        return QualityFluidApi.applyItemQuality(filled, QualityFluidApi.getQuality(fluid));
    }

    public static ItemStack applyFillingQuality(Quality quality, ItemStack filled) {
        if (filled == null || filled.isEmpty()) {
            return filled;
        }
        return QualityFluidApi.applyItemQuality(filled, quality);
    }

    /** 工作盆同时产物品与流体时的统一入口。 */
    public static List<FluidStack> applyBasinOutputQuality(List<ItemStack> items, List<FluidStack> fluidOutputs,
                                                           List<FluidStack> fluidInputs) {
        Quality quality = rollBasinQuality(items, fluidInputs);
        return applyBasinFluidOutputQuality(quality, fluidOutputs);
    }

    public static List<ItemStack> applyBasinItemOutputQuality(Quality quality, List<ItemStack> outputs) {
        if (outputs == null || outputs.isEmpty() || quality == null) {
            return outputs;
        }
        List<ItemStack> result = new ArrayList<>(outputs.size());
        for (ItemStack stack : outputs) {
            result.add(applyItemOutputQuality(quality, stack));
        }
        return result;
    }

    public static List<FluidStack> applyBasinFluidOutputQuality(Quality quality, List<FluidStack> outputs) {
        if (outputs == null || outputs.isEmpty() || quality == null) {
            return outputs;
        }
        List<FluidStack> result = new ArrayList<>(outputs.size());
        for (FluidStack stack : outputs) {
            result.add(applyFluidOutputQuality(quality, stack));
        }
        return result;
    }

    public static ItemStack applyItemOutputQuality(Quality quality, ItemStack output) {
        if (output == null || output.isEmpty() || quality == null) {
            return output;
        }
        return QualityFluidApi.applyItemQuality(output, quality);
    }

    public static FluidStack applyFluidOutputQuality(Quality quality, FluidStack output) {
        if (output == null || output.isEmpty() || quality == null) {
            return output;
        }
        return QualityFluidApi.withQuality(output, quality);
    }

    /** 取输入里等级最高的品质作为整批产出的品质。 */
    public static Quality rollBasinQuality(List<ItemStack> items, List<FluidStack> fluids) {
        Quality best = Quality.NONE;
        if (items != null) {
            for (ItemStack stack : items) {
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                Quality quality = QualityUtils.getQuality(stack);
                if (QualityUtils.isValidQuality(quality) && quality.level() > best.level()) {
                    best = quality;
                }
            }
        }
        if (fluids != null) {
            for (FluidStack stack : fluids) {
                Quality quality = QualityFluidApi.getQuality(stack);
                if (QualityUtils.isValidQuality(quality) && quality.level() > best.level()) {
                    best = quality;
                }
            }
        }
        return best;
    }

    /**
     * 按品质类型与随机概率决定一次产出是否带上品质。
     *
     * @param chance 命中概率（0~1）
     * @param level  期望等级；小于等于 0 时不产出品质
     * @param force  true 时忽略随机，直接产出
     */
    public static Quality rollQuality(double chance, int level, boolean force) {
        if (level <= 0) {
            return Quality.NONE;
        }
        if (!force && Math.random() > chance) {
            return Quality.NONE;
        }
        return Quality.getRandom(ItemStack.EMPTY, level);
    }

    private QualityFluidRules() {
    }
}
