package io.github.jasonsimpart.compat.qualityfluids;

import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * 流体品质读写入口。
 * <p>
 * 对应 1.20.1 的 {@code QualityFoodFluidsApi}。流体侧品质改由数据组件承载，
 * 物品侧沿用品 quality_food 自己的 {@code QUALITY_DATA_COMPONENT}。
 */
public final class QualityFluidApi {

    /** 读取流体品质，未标记时返回 {@link Quality#NONE}。 */
    public static Quality getQuality(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Quality.NONE;
        }
        Quality quality = stack.get(QualityFluidComponents.FLUID_QUALITY.get());
        return quality == null ? Quality.NONE : quality;
    }

    public static boolean hasQuality(FluidStack stack) {
        return stack != null && !stack.isEmpty() && stack.has(QualityFluidComponents.FLUID_QUALITY.get());
    }

    /** 返回去掉品质的副本，用于配方/网络比较。 */
    public static FluidStack stripQualityForComparison(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack copy = stack.copy();
        copy.remove(QualityFluidComponents.FLUID_QUALITY.get());
        return copy;
    }

    public static boolean isFluidEqualIgnoringQuality(FluidStack first, FluidStack second) {
        return FluidStack.isSameFluidSameComponents(stripQualityForComparison(first), stripQualityForComparison(second));
    }

    /** 写入品质，返回新副本；{@code quality} 为空或无效时不改动。 */
    public static FluidStack withQuality(FluidStack stack, Quality quality) {
        if (stack == null || stack.isEmpty() || quality == null || !QualityUtils.isValidQuality(quality)) {
            return stack;
        }
        FluidStack copy = stack.copy();
        copy.set(QualityFluidComponents.FLUID_QUALITY.get(), quality);
        return copy;
    }

    public static FluidStack clearQuality(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return stack;
        }
        FluidStack copy = stack.copy();
        copy.remove(QualityFluidComponents.FLUID_QUALITY.get());
        return copy;
    }

    /** 该流体是否允许携带品质。 */
    public static boolean canCarryQuality(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getFluid().is(QualityFluidTags.Fluids.CLEAR_QUALITY_FLUIDS)) {
            return false;
        }
        return stack.getFluid().is(QualityFluidTags.Fluids.QUALITY_FLUIDS);
    }

    public static boolean canHaveWorldQuality(FluidStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.getFluid().is(QualityFluidTags.Fluids.WORLD_QUALITY_FLUIDS);
    }

    public static boolean isAutomaticallyQualityCapableItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(QualityFluidTags.Items.QUALITY_CONTAINERS);
    }

    // ---------------------------------------------------------------- 物品侧

    public static Quality getItemQuality(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Quality.NONE : QualityUtils.getQuality(stack);
    }

    public static ItemStack applyItemQuality(ItemStack stack, Quality quality) {
        if (stack == null || stack.isEmpty() || quality == null || !QualityUtils.isValidQuality(quality)) {
            return stack;
        }
        ItemStack copy = stack.copy();
        QualityUtils.applyQuality(copy, quality);
        return copy;
    }

    public static ItemStack clearItemQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return stack;
        }
        ItemStack copy = stack.copy();
        copy.remove(de.cadentem.quality_food.registry.QFComponents.QUALITY_DATA_COMPONENT.get());
        return copy;
    }

    /** 若物品是品质容器，读取其内部流体的品质。 */
    public static Quality getContainedFluidQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) {
            return Quality.NONE;
        }
        IFluidHandlerItem handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        return handler == null ? Quality.NONE : getContainedFluidQuality(handler);
    }

    public static Quality getContainedFluidQuality(IFluidHandlerItem handler) {
        if (handler == null) {
            return Quality.NONE;
        }
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack contents = handler.getFluidInTank(i);
            if (!contents.isEmpty()) {
                Quality quality = getQuality(contents);
                if (QualityUtils.isValidQuality(quality)) {
                    return quality;
                }
            }
        }
        return Quality.NONE;
    }

    /** 物品自身品质优先，其次看所装流体。 */
    public static Quality getItemOrContainedFluidQuality(ItemStack stack) {
        Quality item = getItemQuality(stack);
        if (QualityUtils.isValidQuality(item)) {
            return item;
        }
        Quality fluid = getContainedFluidQuality(stack);
        return QualityUtils.isValidQuality(fluid) ? fluid : Quality.NONE;
    }

    public static FluidStack copyItemQualityToFluid(ItemStack stack, FluidStack fluid) {
        return withQuality(fluid, getItemOrContainedFluidQuality(stack));
    }

    public static FluidStack copyContainerQualityToFluid(ItemStack stack, FluidStack fluid) {
        return withQuality(fluid, getContainedFluidQuality(stack));
    }

    public static FluidStack copyContainerQualityToFluid(IFluidHandlerItem handler, FluidStack fluid) {
        return withQuality(fluid, getContainedFluidQuality(handler));
    }

    public static ItemStack copyFluidQualityToItem(FluidStack fluid, ItemStack stack) {
        return applyItemQuality(stack, getQuality(fluid));
    }

    // ---------------------------------------------------------------- 世界侧

    public static Quality getWorldQuality(LevelAccessor level, BlockPos pos) {
        if (level == null || pos == null) {
            return Quality.NONE;
        }
        Quality quality = LevelData.get(level, pos);
        return quality == null ? Quality.NONE : quality;
    }

    public static void setWorldQuality(LevelAccessor level, BlockPos pos, Quality quality) {
        if (level == null || pos == null || quality == null) {
            return;
        }
        LevelData.set(level, pos, quality);
    }

    public static void clearWorldQuality(LevelAccessor level, BlockPos pos) {
        if (level == null || pos == null) {
            return;
        }
        LevelData.set(level, pos, Quality.NONE);
    }

    public static FluidStack copyWorldQualityToFluid(LevelAccessor level, BlockPos pos, FluidStack fluid) {
        if (!canHaveWorldQuality(fluid)) {
            return fluid;
        }
        return withQuality(fluid, getWorldQuality(level, pos));
    }

    public static void copyFluidQualityToWorld(FluidStack fluid, LevelAccessor level, BlockPos pos) {
        if (!canHaveWorldQuality(fluid)) {
            return;
        }
        Quality quality = getQuality(fluid);
        if (QualityUtils.isValidQuality(quality)) {
            setWorldQuality(level, pos, quality);
        }
    }

    private QualityFluidApi() {
    }
}
