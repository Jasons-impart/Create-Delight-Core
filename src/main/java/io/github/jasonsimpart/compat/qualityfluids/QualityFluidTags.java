package io.github.jasonsimpart.compat.qualityfluids;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

/**
 * 流体品质相关标签。
 * <p>
 * 命名空间沿用 1.20.1 的 {@code quality_food_fluids}，这样数据包里的既有引用不需要迁移。
 */
public final class QualityFluidTags {
    public static final class Fluids {
        /** 允许携带品质的流体白名单。 */
        public static final TagKey<Fluid> QUALITY_FLUIDS = tag("quality_fluids");
        /** 跟随世界（方块位置）继承品质的流体。 */
        public static final TagKey<Fluid> WORLD_QUALITY_FLUIDS = tag("world_quality_fluids");
        /** 仅源头方块参与世界品质继承。 */
        public static final TagKey<Fluid> SOURCE_ONLY_WORLD_QUALITY_FLUIDS = tag("source_only_world_quality_fluids");
        /** 品质数据由存档级数据承载的世界流体。 */
        public static final TagKey<Fluid> LEVEL_DATA_BACKED_WORLD_FLUIDS = tag("level_data_backed_world_fluids");
        /** 明确禁止携带品质的流体。 */
        public static final TagKey<Fluid> CLEAR_QUALITY_FLUIDS = tag("clear_quality_fluids");

        private static TagKey<Fluid> tag(String path) {
            return TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("quality_food_fluids", path));
        }
    }

    public static final class Items {
        /** 可作为品质容器（灌装后物品品质跟随流体）的物品。 */
        public static final TagKey<Item> QUALITY_CONTAINERS = tag("quality_containers");
        /** 可向流体提供品质的物品。 */
        public static final TagKey<Item> QUALITY_SOURCES = tag("quality_sources");

        private static TagKey<Item> tag(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("quality_food_fluids", path));
        }
    }

    private QualityFluidTags() {
    }
}
