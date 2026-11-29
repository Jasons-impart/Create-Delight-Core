package io.github.jasonsimpart.compat.createmetallurgy;

import fr.lucreeper74.createmetallurgy.content.blocks.industrial_crucible.CrucibleBlockEntity;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = CreateDelightCore.MODID, bus = EventBusSubscriber.Bus.GAME)
public class CrucibleHeatSyncHandler {
    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Watch event) {
        for (BlockEntity blockEntity : event.getChunk().getBlockEntities().values()) {
            if (!(blockEntity instanceof CrucibleBlockEntity crucible) || !crucible.isController()) {
                continue;
            }

            crucible.foundryData.updateTemperature();
            crucible.sendData();
        }
    }
}
