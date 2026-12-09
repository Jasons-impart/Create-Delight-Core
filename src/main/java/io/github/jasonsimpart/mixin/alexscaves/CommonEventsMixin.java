package io.github.jasonsimpart.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.event.CommonEvents;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSourceAccessor;
import com.google.common.collect.ImmutableSet;
import io.github.jasonsimpart.Config;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = CommonEvents.class, remap = false)
public abstract class CommonEventsMixin {
    /**
     * Skip expanding Overworld's possibleBiomes with Alex's Caves biomes marked disabled_completely,
     * keeping planets and standalone cave dimensions untouched via setResourceKeyMap.
     */
    @Redirect(
            method = "onServerAboutToStart(Lnet/neoforged/neoforge/event/server/ServerAboutToStartEvent;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/github/alexmodguy/alexscaves/server/level/biome/BiomeSourceAccessor;expandBiomesWith(Ljava/util/Set;)V"
            ),
            remap = false
    )
    private void createdelightcore$filterDisabledOverworldBiomes(
            BiomeSourceAccessor accessor,
            Set<Holder<Biome>> biomes) {
        if (!Config.FILTER_DISABLED_ALEXSCAVES_OVERWORLD_BIOMES.get()) {
            accessor.expandBiomesWith(biomes);
            return;
        }
        if (BiomeGenerationConfig.BIOMES.isEmpty()) {
            BiomeGenerationConfig.reloadConfig();
        }
        ImmutableSet.Builder<Holder<Biome>> filtered = ImmutableSet.builder();
        for (Holder<Biome> holder : biomes) {
            boolean disabled = holder.unwrapKey()
                    .map(BiomeGenerationConfig::isBiomeDisabledCompletely)
                    .orElse(false);
            if (!disabled) {
                filtered.add(holder);
            }
        }
        accessor.expandBiomesWith(filtered.build());
    }
}
