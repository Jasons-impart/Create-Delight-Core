package io.github.jasonsimpart.network;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.content.humidity.SmartHumidityRegulatorSeasonCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Map;

/** 客户端缓存的湿度房间目标值（1.20.1 同名类的 NeoForge 版）。 */
public final class ClientHumidityRoomCache {
    private static ClientLevel cachedLevel;
    private static Map<Long, Float> values = Map.of();

    private ClientHumidityRoomCache() {
    }

    public static void accept(ResourceLocation dimension, Map<Long, Float> snapshot) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.dimension().location().equals(dimension)) {
            cachedLevel = level;
            values = Map.copyOf(snapshot);
            if (OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
                com.teamtea.eclipticseasons.client.render.worldui.GrowthInfoClientCache.clear();
            }
        }
    }

    public static Float target(Level level, BlockPos pos) {
        return level == cachedLevel ? SmartHumidityRegulatorSeasonCompat.target(values, pos) : null;
    }
}
