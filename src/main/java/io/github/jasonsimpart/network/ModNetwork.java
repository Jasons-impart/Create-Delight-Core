package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.disabled.DisabledCreativeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Set;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModNetwork::registerPayloadHandlers);
        NeoForge.EVENT_BUS.addListener(ModNetwork::syncFuelMaps);
        NeoForge.EVENT_BUS.addListener(ModNetwork::syncCreativeTabs);
        NeoForge.EVENT_BUS.addListener(ModNetwork::clearCreativeTabs);
    }

    private static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        event.registrar(CreateDelightCore.MODID)
                .versioned(PROTOCOL_VERSION)
                .playToServer(MiningKeyHintPayload.TYPE, MiningKeyHintPayload.STREAM_CODEC, MiningKeyHintPayload::handle)
                .playToServer(ChainCasingModifierPayload.TYPE, ChainCasingModifierPayload.STREAM_CODEC, ChainCasingModifierPayload::handle)
                .playToClient(SyncFoodValuesPayload.TYPE, SyncFoodValuesPayload.STREAM_CODEC, SyncFoodValuesPayload::handle)
                .playToClient(SyncFuelMapsPayload.TYPE, SyncFuelMapsPayload.STREAM_CODEC, SyncFuelMapsPayload::handle)
                .playToClient(SyncDisabledCreativeTabsPayload.TYPE, SyncDisabledCreativeTabsPayload.STREAM_CODEC,
                        SyncDisabledCreativeTabsPayload::handle)
                // 1.20.1 移植：配置模块选型 + 湿度房间同步
                .playToServer(SelectConfigurationModePayload.TYPE, SelectConfigurationModePayload.STREAM_CODEC,
                        SelectConfigurationModePayload::handle)
                .playToClient(SyncHumidityRoomsPayload.TYPE, SyncHumidityRoomsPayload.STREAM_CODEC,
                        SyncHumidityRoomsPayload::handle)
                // 1.20.1 移植：订单系统
                .playToServer(RequestOrderBoardPacket.TYPE, RequestOrderBoardPacket.STREAM_CODEC,
                        RequestOrderBoardPacket::handle)
                .playToServer(AcceptOrderBoardCandidatePacket.TYPE, AcceptOrderBoardCandidatePacket.STREAM_CODEC,
                        AcceptOrderBoardCandidatePacket::handle)
                .playToServer(RerollOrderBoardPacket.TYPE, RerollOrderBoardPacket.STREAM_CODEC,
                        RerollOrderBoardPacket::handle)
                .playToServer(RequestOrderCandidatesPacket.TYPE, RequestOrderCandidatesPacket.STREAM_CODEC,
                        RequestOrderCandidatesPacket::handle)
                .playToServer(SetOrderRequestPacket.TYPE, SetOrderRequestPacket.STREAM_CODEC,
                        SetOrderRequestPacket::handle)
                .playToClient(SyncOrderBoardPacket.TYPE, SyncOrderBoardPacket.STREAM_CODEC,
                        SyncOrderBoardPacket::handle)
                .playToClient(SyncOrderCandidatesPacket.TYPE, SyncOrderCandidatesPacket.STREAM_CODEC,
                        SyncOrderCandidatesPacket::handle);
    }

    private static void syncCreativeTabs(OnDatapackSyncEvent event) {
        var payload = new SyncDisabledCreativeTabsPayload(List.copyOf(DisabledCreativeTabs.snapshot()));
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
        } else {
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
        }
    }

    private static void clearCreativeTabs(ServerStoppedEvent event) {
        DisabledCreativeTabs.replace(Set.of());
    }

    private static void syncFuelMaps(OnDatapackSyncEvent event) {
        SyncFuelMapsPayload payload = SyncFuelMapsPayload.snapshot();
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
            return;
        }

        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }
}
