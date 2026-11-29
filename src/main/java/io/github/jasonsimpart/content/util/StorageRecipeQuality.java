package io.github.jasonsimpart.content.util;

import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.registry.QFComponents;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * 存储类配方（压缩/解压等）的品质继承策略。
 * <p>
 * 1.21.1 的 quality_food 取消了 {@code StorageRecipeCache}，改由 {@code ServerConfig} 的
 * 保留清单驱动，因此这里只按保留/排除两个清单判定。绝不修改配方 result 模板。
 */
public final class StorageRecipeQuality {
    private StorageRecipeQuality() {
    }

    public static boolean isConversion(RecipeHolder<?> holder, RegistryAccess access) {
        return holder != null && access != null && ServerConfig.isRetainQualityRecipe(holder, access);
    }

    public static boolean isConversion(RecipeHolder<?> holder, Level level) {
        return holder != null && level != null && isConversion(holder, level.registryAccess());
    }

    /** 只有配方对象、拿不到 holder 的调用点（多数 mixin）走这里，按对象身份反查。 */
    public static boolean isConversion(Recipe<?> recipe, Level level) {
        return isConversion(io.github.jasonsimpart.util.RecipeIdentity.holderOf(recipe, level), level);
    }

    public static boolean isExplicitlyExcluded(Recipe<?> recipe, Level level) {
        return isExplicitlyExcluded(io.github.jasonsimpart.util.RecipeIdentity.holderOf(recipe, level));
    }

    public static ItemStack convert(ItemStack result, Container inputs, Recipe<?> recipe, Level level) {
        return convert(result, inputs, io.github.jasonsimpart.util.RecipeIdentity.holderOf(recipe, level), level);
    }

    /** 显式排除：出现在 {@code no_quality_recipes} 清单里。 */
    public static boolean isExplicitlyExcluded(RecipeHolder<?> holder) {
        return holder != null && ServerConfig.NO_QUALITY_RECIPES.get().contains(holder.id().toString());
    }

    public static ItemStack convert(ItemStack result, Container inputs, RecipeHolder<?> holder, Level level) {
        ItemStack output = result.copy();
        if (output.isEmpty() || holder == null || level == null) {
            return output;
        }
        if (!isConversion(holder, level)) {
            return output;
        }
        // 继承前先剥掉上游可能已经写入的品质，保证 NONE 保持 NONE。
        output.remove(QFComponents.QUALITY_DATA_COMPONENT.get());
        QualityUtils.handleConversion(output, inputs, holder, level.registryAccess());
        return output;
    }
}
