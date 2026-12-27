package io.github.jasonsimpart.createdelightcore.network;

import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.content.bracer.BracerAction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class CDNetwork {
    private static final String PROTOCOL_VERSION = "14";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncHumidityRoomsPacket.class,
                SyncHumidityRoomsPacket::encode, SyncHumidityRoomsPacket::decode,
                SyncHumidityRoomsPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(
                id++,
                SyncFuelMapsPacket.class,
                SyncFuelMapsPacket::encode,
                SyncFuelMapsPacket::decode,
                SyncFuelMapsPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                id++,
                RequestOrderCandidatesPacket.class,
                RequestOrderCandidatesPacket::encode,
                RequestOrderCandidatesPacket::decode,
                RequestOrderCandidatesPacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                SyncOrderCandidatesPacket.class,
                SyncOrderCandidatesPacket::encode,
                SyncOrderCandidatesPacket::decode,
                SyncOrderCandidatesPacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                SetOrderRequestPacket.class,
                SetOrderRequestPacket::encode,
                SetOrderRequestPacket::decode,
                SetOrderRequestPacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                CycleConfigurationModePacket.class,
                CycleConfigurationModePacket::encode,
                CycleConfigurationModePacket::decode,
                CycleConfigurationModePacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                SelectConfigurationModePacket.class,
                SelectConfigurationModePacket::encode,
                SelectConfigurationModePacket::decode,
                SelectConfigurationModePacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                RequestOrderBoardPacket.class,
                RequestOrderBoardPacket::encode,
                RequestOrderBoardPacket::decode,
                RequestOrderBoardPacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                SyncOrderBoardPacket.class,
                SyncOrderBoardPacket::encode,
                SyncOrderBoardPacket::decode,
                SyncOrderBoardPacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                AcceptOrderBoardCandidatePacket.class,
                AcceptOrderBoardCandidatePacket::encode,
                AcceptOrderBoardCandidatePacket::decode,
                AcceptOrderBoardCandidatePacket::handle
        );
        CHANNEL.registerMessage(
                id++,
                RerollOrderBoardPacket.class,
                RerollOrderBoardPacket::encode,
                RerollOrderBoardPacket::decode,
                RerollOrderBoardPacket::handle
        );
        CHANNEL.registerMessage(id++, BracerAction.class, BracerAction::encode, BracerAction::decode,
                BracerAction::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
        );
    }
}
