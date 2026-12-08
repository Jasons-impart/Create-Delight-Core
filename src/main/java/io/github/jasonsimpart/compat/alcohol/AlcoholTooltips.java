package io.github.jasonsimpart.compat.alcohol;
import net.minecraft.world.food.FoodProperties;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import de.cadentem.quality_food.config.ClientConfig;
import de.cadentem.quality_food.core.EffectComponent;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.CreateDelightCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = CreateDelightCore.MODID, value = Dist.CLIENT)
public final class AlcoholTooltips {
    private AlcoholTooltips() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void gather(RenderTooltipEvent.GatherComponents event) {
        if (!OptionalMods.isLoaded(ModIds.QUALITY_FOOD)) return;
        if (ClientConfig.SPEC.isLoaded() && !ClientConfig.EFFECT_TOOLTIPS.get()) return;
        for (var effect : AlcoholDrinks.tooltipEffects(event.getItemStack())) {
            event.getTooltipElements().add(Either.right(new EffectComponent(new FoodProperties.PossibleEffect(() -> effect, 1.0F))));
        }
    }
}
