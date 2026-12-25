package io.github.jasonsimpart.compat.qualityfluids;

import de.cadentem.quality_food.core.codecs.Quality;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 流体品质数据组件。
 * <p>
 * 1.20.1 的实现把品质写进 {@code FluidStack} 的 NBT（{@code quality_food_fluids:{quality,version}}）。
 * 1.21.1 的 {@code FluidStack} 已实现 {@code MutableDataComponentHolder}，因此改为数据组件承载，
 * 不再有字符串键，也不再需要版本号做 NBT 迁移。
 */
public final class QualityFluidComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents("createdelightcore");

    /** 挂在 {@code FluidStack} 上的品质。没有该组件等价于 {@link Quality#NONE}。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Quality>> FLUID_QUALITY =
            COMPONENTS.registerComponentType("fluid_quality", builder -> builder
                    .persistent(Quality.CODEC)
                    .networkSynchronized(Quality.STREAM_CODEC));

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }

    private QualityFluidComponents() {
    }
}
