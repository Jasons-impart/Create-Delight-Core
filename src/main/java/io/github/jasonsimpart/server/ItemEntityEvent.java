package io.github.jasonsimpart.server;

import io.github.jasonsimpart.Config;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

/**
 * 专用服务器每 5 分钟统计一次各区块的掉落物数量，超过阈值时在聊天栏报告。
 * 与 1.20.1 一致，仅服务端启用，且可被配置关闭。
 */
@EventBusSubscriber(modid = CreateDelightCore.MODID, value = Dist.DEDICATED_SERVER)
public class ItemEntityEvent {

    public static Chunk worldToChunk(String dimension, int x, int z) {
        return new Chunk(dimension, x >> 4, z >> 4);
    }

    private static int lastRunTime = 0;

    @SubscribeEvent
    public static void serverTickEvent(ServerTickEvent.Post event) {
        long preTime = 20 * 60 * 5;
        if (event.getServer().getTickCount() % preTime == 0) {
            if (Config.DISABLE_DROP_REPORT.get()) {
                return;
            }
            if (lastRunTime == event.getServer().getTickCount()) {
                return;
            }
            lastRunTime = event.getServer().getTickCount();
            Map<Chunk, Integer> worldEntityCount = new HashMap<>();
            event.getServer().getAllLevels().forEach(world -> {
                List<ItemEntity> collect = StreamSupport.stream(world.getEntities().getAll().spliterator(), false)
                        .filter(entity -> entity instanceof ItemEntity)
                        .map(entity -> (ItemEntity) entity)
                        .toList();

                collect.forEach(itemEntity -> {
                    Chunk chunk = worldToChunk(world.dimension().location().toString(), (int) itemEntity.getX(), (int) itemEntity.getZ());
                    int count = Config.DROP_REPORT_IGNORE_STACK_COUNT.get() ? 1 : itemEntity.getItem().getCount();
                    worldEntityCount.merge(chunk, count, Integer::sum);
                });
            });
            final boolean[] isStart = {false};
            int threshold = Config.DROP_REPORT_ITEM_THRESHOLD.get();
            worldEntityCount.forEach((chunk, count) -> {
                if (count > threshold) {
                    if (!isStart[0]) {
                        isStart[0] = true;
                        event.getServer().getPlayerList().getPlayers().forEach(player ->
                                player.sendSystemMessage(Component.literal("掉落物报告: ")));
                    }
                    event.getServer().getPlayerList().getPlayers().forEach(player ->
                            player.sendSystemMessage(Component.literal(
                                    "World: " + chunk.dimension() + " Chunk: [" + chunk.x + ", " + chunk.z + "] count: " + count)));
                }
            });
        }
    }

    private record Chunk(String dimension, int x, int z) {
    }
}
