package io.github.jasonsimpart.mixin.quality_food;

import de.cadentem.quality_food.core.codecs.QualityType;
import de.cadentem.quality_food.util.FoodUtils;
import net.minecraft.core.HolderSet;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;

/**
 * 即时型效果不需要正持续时间，这里把阈值判断放宽。
 * <p>
 * 1.21.1 的 quality_food fork 把 {@code modifyEffect} 的第三个参数
 * 从 Forge 的 {@code ITag} 换成了 {@code Optional<HolderSet.Named<MobEffect>>}，
 * 同时品质类型参数从 {@code Quality} 变成 {@code QualityType}，因此描述符要跟着改。
 */
@Pseudo
@Mixin(value = FoodUtils.class, remap = false)
public abstract class FoodEffectQualityMixin {
    @ModifyConstant(
            method = "modifyEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lde/cadentem/quality_food/core/codecs/QualityType;Ljava/util/Optional;)Ljava/util/Optional;",
            constant = @Constant(intValue = 0, expandZeroConditions = Constant.Condition.LESS_THAN_OR_EQUAL_TO_ZERO),
            // 1.21.1 的 modifyEffect 里 <=0 的零值比较正好两处（amplifier < 0、duration <= 0）。
            // 注意 allow 是"命中上限"而不是 0=不限：写 0 会变成 "2 succeeded of 0 allowed"。
            require = 2, allow = 2)
    private static int createdelightcore$instantDurationThreshold(int threshold, MobEffectInstance instance,
                                                                  QualityType qualityType,
                                                                  Optional<HolderSet.Named<MobEffect>> blacklist) {
        // 品质缩放仍由 quality_food 负责；即时效果不需要正的持续时间。
        return instance.getEffect().value().isInstantenous() ? -1 : threshold;
    }
}
