package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Startup configuration shared by consumption, tooltips and client-only JEED recipes. */
public final class AlcoholDrinks {
    public static final int STANDARD_DURATION = 30 * 20;
    private static final ResourceLocation DRUNK = id("youkaishomecoming:drunk");
    private static final ResourceLocation SOBER = id("youkaishomecoming:sober");
    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    private static final Set<String> FLUIDS = new LinkedHashSet<>();

    private AlcoholDrinks() {}

    /** Sources are item IDs or #item tags. The duration is in ticks. */
    public static void registerDrink(String source, int duration) {
        ResourceLocation sourceId = id(source.startsWith("#") ? source.substring(1) : source);
        if (duration <= 0) throw new IllegalArgumentException("Invalid alcohol dose for " + source);
        if (PROFILES.containsKey(source)) return;
        if (!source.startsWith("#") && !ForgeRegistries.ITEMS.containsKey(sourceId)) {
            throw new IllegalArgumentException("Unknown alcohol item: " + source);
        }
        PROFILES.put(source, new Profile(source, duration));
    }

    public static void registerBonus(String source, String effect, int duration, int amplifier) {
        registerBonus(source, effect, duration, amplifier, Scaling.FIXED);
    }

    public static void registerQualityBonus(String source, String effect, int duration, int amplifier, boolean durationOnly) {
        if (!ModList.get().isLoaded("quality_food") || !ForgeRegistries.MOB_EFFECTS.containsKey(id(effect))) return;
        registerBonus(source, effect, duration, amplifier, durationOnly ? Scaling.DURATION_ONLY : Scaling.QUALITY);
    }

    private static void registerBonus(String source, String effect, int duration, int amplifier, Scaling scaling) {
        Profile profile = PROFILES.get(source);
        if (profile == null) throw new IllegalArgumentException("Register drink before its bonus: " + source);
        if (duration <= 0 || amplifier < 0) throw new IllegalArgumentException("Invalid bonus for " + source);
        var bonus = new Bonus(id(effect), duration, amplifier, scaling);
        profile.bonuses.removeIf(existing -> existing.effect.equals(bonus.effect));
        profile.bonuses.add(bonus);
    }

    public static void registerFluid(String fluid) {
        FLUIDS.add(id(fluid).toString());
    }

    /** Describes effects applied by a native drink action; consumption must not apply them again. */
    public static void registerTooltipEffect(String source, String effect, int duration, int amplifier) {
        Profile profile = PROFILES.get(source);
        if (profile == null) throw new IllegalArgumentException("Register drink before its tooltip: " + source);
        if (duration <= 0 || amplifier < 0) throw new IllegalArgumentException("Invalid tooltip effect for " + source);
        var tooltip = new Bonus(id(effect), duration, amplifier, Scaling.FIXED);
        profile.nativeTooltips.removeIf(existing -> existing.effect.equals(tooltip.effect));
        profile.nativeTooltips.add(tooltip);
    }

    public static Map<String, List<String>> tooltipEffectSources() {
        Map<String, List<String>> sources = new LinkedHashMap<>();
        PROFILES.forEach((source, profile) -> {
            Set<ResourceLocation> effects = new LinkedHashSet<>();
            profile.nativeTooltips.forEach(tooltip -> effects.add(tooltip.effect));
            for (Bonus bonus : profile.bonuses) {
                if (bonus.scaling != Scaling.FIXED) effects.add(bonus.effect);
            }
            for (ResourceLocation effect : effects) {
                sources.computeIfAbsent(effect.toString(), key -> new ArrayList<>()).add(source);
            }
        });
        return sources;
    }

    public static boolean hasQualityBonuses(ItemStack stack) {
        Profile profile = profile(stack);
        return profile != null && ForgeRegistries.MOB_EFFECTS.containsKey(DRUNK)
                && profile.bonuses.stream().anyMatch(bonus -> bonus.scaling != Scaling.FIXED && bonus.create(stack) != null);
    }

    public static boolean hasProfile(ItemStack stack) {
        return profile(stack) != null;
    }

    /** Returns unscaled base companion/tooltip effects (excluding drunk) for signature cocktail mixing. */
    public static List<MobEffectInstance> baseCompanionEffects(ItemStack stack) {
        Profile profile = profile(stack);
        if (profile == null) return List.of();
        Map<MobEffect, MobEffectInstance> effects = new LinkedHashMap<>();
        for (Bonus bonus : profile.bonuses) {
            addBaseEffect(effects, bonus);
        }
        for (Bonus tooltip : profile.nativeTooltips) {
            addBaseEffect(effects, tooltip);
        }
        return List.copyOf(effects.values());
    }

    private static void addBaseEffect(Map<MobEffect, MobEffectInstance> effects, Bonus bonus) {
        MobEffect type = ForgeRegistries.MOB_EFFECTS.getValue(bonus.effect);
        if (type == null || isDrunkEffect(type) || effects.containsKey(type)) return;
        effects.put(type, new MobEffectInstance(type, bonus.duration, bonus.amplifier));
    }

    public static List<String> sources() { return List.copyOf(PROFILES.keySet()); }
    public static List<String> fluids() { return List.copyOf(FLUIDS); }

    /** New instances are essential: native effect application may mutate instances. */
    public static List<MobEffectInstance> effects(ItemStack stack) {
        Profile profile = profile(stack);
        if (profile == null) return List.of();
        MobEffectInstance dose = drunkDose(stack, profile.duration);
        if (dose == null) return List.of();
        List<MobEffectInstance> result = new ArrayList<>();
        result.add(dose);
        for (Bonus bonus : profile.bonuses) {
            MobEffectInstance instance = bonus.create(stack);
            if (instance != null) result.add(instance);
        }
        return result;
    }

    public static List<MobEffectInstance> tooltipEffects(ItemStack stack) {
        List<MobEffectInstance> result = new ArrayList<>(effects(stack));
        Profile profile = profile(stack);
        if (profile != null) for (Bonus tooltip : profile.nativeTooltips) {
            MobEffectInstance instance = tooltip.create(stack);
            if (instance != null) result.add(instance);
        }
        return result;
    }

    private static Profile profile(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Profile profile = null;
        // Native wine tags define the complete fixed profile, including companion effects.
        for (Profile candidate : PROFILES.values()) {
            if (candidate.tag != null && stack.is(candidate.tag)) {
                profile = candidate;
                break;
            }
        }
        if (profile == null) profile = PROFILES.get(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString());
        return profile;
    }

    @Nullable
    public static MobEffectInstance drunkDose(ItemStack stack, int duration) {
        MobEffect drunk = ForgeRegistries.MOB_EFFECTS.getValue(DRUNK);
        if (drunk == null) return null;
        int amplifier = 3;
        if (ModList.get().isLoaded("quality_food")) {
            amplifier = switch (QualityUtils.getQuality(stack)) {
                case IRON -> 2;
                case GOLD -> 1;
                case DIAMOND -> 0;
                default -> 3;
            };
        }
        return new MobEffectInstance(drunk, duration, amplifier);
    }

    /** Called once, after the native drink has applied its effects and returned its container. */
    public static void consume(List<MobEffectInstance> effects, LivingEntity consumer) {
        if (consumer.level().isClientSide || effects.isEmpty()) return;
        applyDrunk(effects.get(0), consumer);
        for (int i = 1; i < effects.size(); i++) consumer.addEffect(new MobEffectInstance(effects.get(i)));
    }

    public static void applyDrunk(MobEffectInstance dose, LivingEntity consumer) {
        applyDrunk(dose, consumer, null);
    }

    public static boolean isDrunkEffect(MobEffect effect) {
        return DRUNK.equals(ForgeRegistries.MOB_EFFECTS.getKey(effect));
    }

    public static boolean applyDrunk(MobEffectInstance dose, LivingEntity consumer, @Nullable Entity source) {
        if (consumer.level().isClientSide) return false;
        MobEffect sober = ForgeRegistries.MOB_EFFECTS.getValue(SOBER);
        if (sober != null && consumer.hasEffect(sober)) return false;
        MobEffect drunk = dose.getEffect();
        MobEffectInstance current = consumer.getEffect(drunk);
        if (current != null) {
            int currentLevel = current.getAmplifier();
            int doseLevel = dose.getAmplifier();
            if (currentLevel > doseLevel) return false;
            if (currentLevel == doseLevel && (current.isInfiniteDuration()
                    || (!dose.isInfiniteDuration() && current.getDuration() >= dose.getDuration()))) return false;

            // Replace the entire effect chain so a previous dose cannot resume later.
            consumer.removeEffect(drunk);
        }
        return consumer.addEffect(new MobEffectInstance(drunk, dose.getDuration(), dose.getAmplifier()), source);
    }

    private static ResourceLocation id(String value) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) throw new IllegalArgumentException("Invalid alcohol resource ID: " + value);
        return id;
    }


    private static final class Profile {
        final TagKey<Item> tag;
        final int duration;
        final List<Bonus> bonuses = new ArrayList<>();
        final List<Bonus> nativeTooltips = new ArrayList<>();

        Profile(String source, int duration) {
            this.tag = source.startsWith("#") ? TagKey.create(Registries.ITEM, id(source.substring(1))) : null;
            this.duration = duration;
        }
    }

    private enum Scaling { FIXED, QUALITY, DURATION_ONLY }

    private record Bonus(ResourceLocation effect, int duration, int amplifier, Scaling scaling) {
        @Nullable
        MobEffectInstance create(ItemStack stack) {
            MobEffect type = ForgeRegistries.MOB_EFFECTS.getValue(effect);
            if (type == null) return null;
            var base = new MobEffectInstance(type, duration, amplifier);
            if (scaling == Scaling.FIXED) return base;
            var scaled = FoodUtils.modifyEffect(base, QualityUtils.getQuality(stack)).orElse(null);
            if (scaled == null || scaling == Scaling.QUALITY) return scaled;
            return new MobEffectInstance(type, scaled.getDuration(), amplifier);
        }
    }
}
