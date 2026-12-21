package io.github.jasonsimpart.content.humidity;

import net.neoforged.fml.common.EventBusSubscriber;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = CreateDelightCore.MODID)
public final class SmartHumidityRegulatorEvents {
    private SmartHumidityRegulatorEvents() { }

    @SubscribeEvent
    public static void syncHumidity(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level
                && OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            if (level.getGameTime() % 20 == 0) SmartHumidityRegulatorSeasonCompat.syncReadings(level);
        }
    }

    @SubscribeEvent
    public static void levelUnloaded(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS))
            SmartHumidityRegulatorSeasonCompat.levelUnloaded(level);
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            var pos = event.getChunk().getPos();
            SmartHumidityRegulatorSeasonCompat.chunkUnloaded(level, pos.x, pos.z);
        }
    }
}
