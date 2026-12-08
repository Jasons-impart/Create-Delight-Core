package io.github.jasonsimpart.createdelightcore.mixin.quality_food;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

@Pseudo
@Mixin(value = FoodUtils.class, remap = false)
public abstract class FoodEffectQualityMixin {
    @Unique
    private static final Set<ResourceLocation> CREATEDELIGHTCORE_DURATION_ONLY_EFFECTS = Set.of(
            ResourceLocation.parse("minecraft:night_vision"),
            ResourceLocation.parse("minecraft:fire_resistance"),
            ResourceLocation.parse("minecraft:water_breathing"),
            ResourceLocation.parse("minecraft:invisibility"),
            ResourceLocation.parse("minecraft:slow_falling"),
            ResourceLocation.parse("minecraft:glowing"),
            ResourceLocation.parse("minecraft:blindness"),
            ResourceLocation.parse("kaleidoscope_tavern:ardent_heat"),
            ResourceLocation.parse("kaleidoscope_tavern:grass_stealth"),
            ResourceLocation.parse("kaleidoscope_tavern:xp_drain"),
            ResourceLocation.parse("kaleidoscope_tavern:bloody_mary"),
            ResourceLocation.parse("kaleidoscope_tavern:tomb_raider"),
            ResourceLocation.parse("kaleidoscope_world_liquor:reverse_gravity"),
            ResourceLocation.parse("kaleidoscope_world_liquor:captain_gift"),
            ResourceLocation.parse("kaleidoscope_world_liquor:creative_flight"),
            ResourceLocation.parse("kaleidoscope_world_liquor:frost_walker"),
            ResourceLocation.parse("kaleidoscope_world_liquor:hostile_detection"),
            ResourceLocation.parse("kaleidoscope_world_liquor:treasure_sense"),
            ResourceLocation.parse("smc:ohh_ye_ye"),
            ResourceLocation.parse("fruitsdelight:astringent"),
            ResourceLocation.parse("fruitsdelight:sliding"),
            ResourceLocation.parse("fruitsdelight:rage_aura"),
            ResourceLocation.parse("fruitsdelight:leaf_piercing"),
            ResourceLocation.parse("fruitsdelight:shrinking"),
            ResourceLocation.parse("fruitsdelight:suspicious_smell")
    );

    @Unique
    private static final Map<ResourceLocation, Set<ResourceLocation>> CREATEDELIGHTCORE_PRIMARY_DRINK_EFFECTS = Map.ofEntries(
            createdelightcore$entry("kaleidoscope_world_liquor:shrimp_cocktail", "kaleidoscope_world_liquor:level_boost"),
            createdelightcore$entry("kaleidoscope_world_liquor:jerk", "kaleidoscope_world_liquor:explosion"),
            createdelightcore$entry("kaleidoscope_world_liquor:around_the_world", "kaleidoscope_world_liquor:crazy"),
            createdelightcore$entry("kaleidoscope_world_liquor:maotai", "minecraft:levitation"),
            createdelightcore$entry("kaleidoscope_world_liquor:long_island_iced_tea", "kaleidoscope_world_liquor:respawn"),
            createdelightcore$entry("kaleidoscope_tavern:rum", "minecraft:bad_omen"),
            createdelightcore$entry("kaleidoscope_tavern:screwdriver", "kaleidoscope_tavern:upside_down"),
            createdelightcore$entry("dungeonsdelight:ghastly_spirits", "minecraft:levitation"),
            createdelightcore$entry("brewinandchewin:withering_dross",
                    "minecraft:weakness", "minecraft:slowness", "minecraft:wither", "minecraft:blindness"),
            createdelightcore$entry("brewinandchewin:dread_nog", "minecraft:bad_omen"),
            createdelightcore$entry("youkaishomecoming:scarlet_mist", "youkaishomecoming:youkaified"),
            createdelightcore$entry("kaleidoscope_fruit_brew:persimmon_wine", "fruitsdelight:astringent"),
            createdelightcore$entry("kaleidoscope_fruit_brew:mangosteen_wine", "fruitsdelight:sliding"),
            createdelightcore$entry("kaleidoscope_fruit_brew:mango_wine", "fruitsdelight:rage_aura"),
            createdelightcore$entry("kaleidoscope_fruit_brew:glowberry_wine", "minecraft:glowing"),
            createdelightcore$entry("kaleidoscope_world_liquor:absolut_vodka", "kaleidoscope_world_liquor:reverse_gravity"),
            createdelightcore$entry("brewinandchewin:glittering_grenadine", "minecraft:glowing")
    );

    @ModifyConstant(
            method = "modifyEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lde/cadentem/quality_food/core/Quality;Lnet/minecraftforge/registries/tags/ITag;)Ljava/util/Optional;",
            constant = @Constant(intValue = 0, expandZeroConditions = Constant.Condition.LESS_THAN_OR_EQUAL_TO_ZERO),
            require = 1, allow = 1)
    private static int createdelightcore$instantDurationThreshold(int threshold, MobEffectInstance instance,
                                                                  Quality quality, ITag<MobEffect> blacklist) {
        // QF still owns amplifier/probability scaling; instantaneous effects do not need a positive duration.
        return instance.getEffect().isInstantenous() ? -1 : threshold;
    }

    @WrapOperation(
            method = "modifyEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lde/cadentem/quality_food/core/Quality;Lnet/minecraftforge/registries/tags/ITag;)Ljava/util/Optional;",
            at = @At(value = "INVOKE",
                    target = "Lde/cadentem/quality_food/config/QualityConfig;getAmplifierAddition(Lde/cadentem/quality_food/core/Quality;)I",
                    ordinal = 0),
            require = 1, allow = 1)
    private static int createdelightcore$preserveDurationOnlyAmplifier(Quality quality, Operation<Integer> original,
                                                                       @Local(argsOnly = true) MobEffectInstance instance) {
        ResourceLocation effectId = ForgeRegistries.MOB_EFFECTS.getKey(instance.getEffect());
        return effectId != null && CREATEDELIGHTCORE_DURATION_ONLY_EFFECTS.contains(effectId)
                ? 0 : original.call(quality);
    }

    @WrapOperation(
            method = "handleFoodProperties(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/food/FoodProperties;",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V",
                    ordinal = 0
            ),
            require = 1)
    private static void createdelightcore$preservePrimaryDrinkEffects(
            List<Pair<MobEffectInstance, Float>> effects,
            Consumer<Pair<MobEffectInstance, Float>> action,
            Operation<Void> original,
            @Local(argsOnly = true) ItemStack stack,
            @Local Quality quality,
            @Local FoodProperties.Builder builder,
            @Local ITag<MobEffect> blacklist) {
        if (!QualityUtils.isValidQuality(quality) || stack.isEmpty()) {
            original.call(effects, action);
            return;
        }
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null) {
            original.call(effects, action);
            return;
        }
        Set<ResourceLocation> primaryEffects = CREATEDELIGHTCORE_PRIMARY_DRINK_EFFECTS.get(itemId);
        if (primaryEffects == null) {
            original.call(effects, action);
            return;
        }
        Consumer<Pair<MobEffectInstance, Float>> wrapped = entry -> {
            MobEffectInstance instance = entry.getFirst();
            MobEffect effect = instance.getEffect();
            ResourceLocation effectId = ForgeRegistries.MOB_EFFECTS.getKey(effect);
            if (effectId == null || !primaryEffects.contains(effectId)
                    || (!blacklist.isEmpty() && blacklist.contains(effect))) {
                action.accept(entry);
                return;
            }
            int duration = (int) (instance.getDuration() * QualityConfig.getDurationMultiplier(quality));
            int amplifier = instance.getAmplifier();
            if (!CREATEDELIGHTCORE_DURATION_ONLY_EFFECTS.contains(effectId)) {
                amplifier += QualityConfig.getAmplifierAddition(quality);
            }
            boolean validDuration = effect.isInstantenous() ? duration >= 0 : duration > 0;
            if (amplifier < 0 || !validDuration) {
                return;
            }
            float probability = entry.getSecond() + QualityConfig.getProbabilityAddition(quality);
            if (probability <= 0.0F) {
                return;
            }
            int clampedAmplifier = Math.min(255, amplifier);
            builder.effect(() -> new MobEffectInstance(effect, duration, clampedAmplifier),
                    Mth.clamp(probability, 0.0F, 1.0F));
        };
        original.call(effects, wrapped);
    }

    @Unique
    private static Map.Entry<ResourceLocation, Set<ResourceLocation>> createdelightcore$entry(String drinkId, String... effectIds) {
        ResourceLocation[] parsed = new ResourceLocation[effectIds.length];
        for (int i = 0; i < effectIds.length; i++) {
            parsed[i] = ResourceLocation.parse(effectIds[i]);
        }
        return Map.entry(ResourceLocation.parse(drinkId), Set.of(parsed));
    }
}
