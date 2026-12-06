package io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern;

import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class TavernSplash {
    public static final String MANAGED_SPLASH = "createdelightcore:tavern_quality_splash";
    private static final ThreadLocal<ItemStack> SOURCE = new ThreadLocal<>();

    private TavernSplash() {}

    public static int qualityRank(ItemStack stack) {
        var quality = QualityUtils.getQuality(stack);
        return QualityUtils.isValidQuality(quality) ? quality.level() : 0;
    }

    /** Carries the real bottle through Tavern's factory, whose signature only takes BrewLevel. */
    public static void withSource(ItemStack source, Runnable launch) {
        ItemStack previous = SOURCE.get();
        SOURCE.set(source.copyWithCount(1));
        try {
            launch.run();
        } finally {
            if (previous == null) SOURCE.remove();
            else SOURCE.set(previous);
        }
    }

    public static ItemStack takeSource(Item item) {
        ItemStack source = SOURCE.get();
        if (source == null || !source.is(item)) return ItemStack.EMPTY;
        SOURCE.remove();
        return source;
    }

    public static List<MobEffectInstance> rollEffects(ItemStack source, RandomSource random) {
        List<MobEffectInstance> effects = new ArrayList<>();
        for (var entry : TavernQuality.effects(source)) {
            if (random.nextFloat() < entry.getSecond()) effects.add(entry.getFirst());
        }
        return effects;
    }
}
