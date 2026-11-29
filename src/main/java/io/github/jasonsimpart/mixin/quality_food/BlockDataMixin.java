package io.github.jasonsimpart.mixin.quality_food;

import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.Deque;
import java.util.Set;
import java.util.TreeSet;
import de.cadentem.quality_food.core.attachments.BlockData;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.codecs.QualityType;
import net.minecraft.core.Holder;

/** Keeps CDR's cooking quality roll while following Quality Food's 2.4 cooking queue API. */
@Mixin(value = BlockData.class, remap = false)
public class BlockDataMixin {
    @Final
    @Shadow
    private Deque<BlockData.CookingEntry> cookingQueue;

    /** quality_food 1.21.1 fork dropped its own RANDOM; keep one private stream here. */
    @Unique
    private static final RandomSource createdelightcore$RANDOM = RandomSource.create();

    @Inject(method = "useQuality", at = @At("HEAD"), cancellable = true)
    private void useQualityMixin(ItemStack stack, Player player, Level level, CallbackInfo ci) {
        if (cookingQueue.isEmpty()) {
            return;
        }

        Set<Holder<QualityType>> qualities = new TreeSet<>(Comparator.comparingInt(holder -> holder.value().level()));
        double qualityBonus = 0;

        for (int i = 0; i < stack.getCount(); i++) {
            BlockData.CookingEntry entry = cookingQueue.poll();

            // Ignore entries whose quality can no longer be resolved by Quality Food.
            if (entry != null) {
                qualityBonus += entry.bonus();
                qualities.add(entry.type());
            }
        }

        double finalBonus = stack.getCount() == 0 ? 0 : qualityBonus / stack.getCount();
        Holder<QualityType> base = qualities.stream().findFirst().orElse(null);

        // Use the lowest stored ingredient quality as the base quality.
        if (base != null) {
            QualityUtils.applyQuality(stack, base);
        }

        Quality selected = Quality.NONE;
        for (Quality quality : QualityBridge.all()) {
            if (quality.level() == 0) {
                continue;
            }

            double chance = createdelightcore$RANDOM.nextDouble();
            chance = Modification.luck(player).apply(chance);
            chance = Modification.additive((float) finalBonus / (quality.level() * quality.level())).apply(chance);

            if (chance > 1 - QualityBridge.chance(quality)) {
                selected = quality;
            }
        }

        if (selected != Quality.NONE) {
            QualityUtils.applyQuality(stack, selected, true);
        }

        ci.cancel();
    }
}
