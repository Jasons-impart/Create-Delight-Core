package io.github.jasonsimpart.createdelightcore.content.util;

import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static de.cadentem.quality_food.util.QualityUtils.isValidQuality;

public class QualityFoodUtil {
    private static final RandomSource RANDOM = RandomSource.create();

    public static ItemStack rollPotOutputQuality(ItemStack result, IItemHandler inventory, int ingredientSlots,
                                                 int servings) {
        var inputs = new ArrayList<ItemStack>();
        for (int slot = 0; slot < ingredientSlots; slot++) {
            var input = inventory.getStackInSlot(slot);
            if (!input.isEmpty()) inputs.add(input.copyWithCount(servings));
        }
        var quality = QualityFoodFluidsCreateRules.rollBasinQuality(inputs, List.of());
        return QualityFoodFluidsCreateRules.applyItemOutputQuality(quality,
                QualityFoodFluidsApi.clearItemQuality(result.copy()));
    }

    public static ItemStack stripQualityCopy(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        if (copy.getTag() != null) {
            copy.getTag().remove(QualityUtils.QUALITY_TAG);
            if (copy.getTag().isEmpty()) {
                copy.setTag(null);
            }
        }
        return copy;
    }

    public static void applyQuality(ItemStack stack, int count, double weight, @Nullable Player player) {

        if (count == 0) {
            QualityUtils.applyQuality(stack, player);
        } else {
            Quality selected = Quality.NONE;
            double averageWeight = weight / (double) count;

            for (Quality quality : Quality.values()) {
                if (quality.level() != 0) {
                    double chance = QualityConfig.calculateChance(quality, averageWeight);
                    chance = Modification.luck(player).apply(chance);
                    if (chance > 0.0 && chance >= RANDOM.nextDouble()) {
                        selected = quality;
                    }
                }
            }

            if (stack.getTag() != null) {
                stack.getTag().remove(QualityUtils.QUALITY_TAG);
                if (stack.getTag().isEmpty())
                    stack.setTag(null);
            }
            QualityUtils.applyQuality(stack, selected);
        }
    }

}
