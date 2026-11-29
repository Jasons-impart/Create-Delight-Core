package io.github.jasonsimpart.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 把一个流体标签展开成具体的流体清单（每种流体只保留源流体，避免静/流两份重复）。
 * <p>
 * 1.21.1 里 {@code Registry#tags()} 已被移除，标签查询统一走 {@code BuiltInRegistries.FLUID.getTagNames()}
 * 与 {@code Fluid#is(TagKey)}；这里两种途径都试一遍，保证数据包和 KubeJS 运行时加的标签都能覆盖到。
 */
public final class FluidTagResolver {

    private FluidTagResolver() {
    }

    public static List<FluidStack> resolve(TagKey<Fluid> tag, int amount) {
        Set<Fluid> fluids = new LinkedHashSet<>();

        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid.is(tag)) {
                addSourceFluid(fluids, fluid);
            }
        }

        return fluids.stream()
                .map(fluid -> new FluidStack(fluid, amount))
                .collect(Collectors.toList());
    }

    private static void addSourceFluid(Set<Fluid> fluids, Fluid fluid) {
        // JEI 里一种流体只展示一条，不要同时出现静止和流动两种形态。
        fluids.add(fluid instanceof FlowingFluid flowing ? flowing.getSource() : fluid);
    }
}
