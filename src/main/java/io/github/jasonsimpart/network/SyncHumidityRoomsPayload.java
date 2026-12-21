package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;

/** 固定湿度房间的中心与目标值同步（1.20.1 SyncHumidityRoomsPacket 的 NeoForge 版）。 */
public record SyncHumidityRoomsPayload(ResourceLocation dimension, Map<Long, Float> values) implements CustomPacketPayload {
    public static final Type<SyncHumidityRoomsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "sync_humidity_rooms"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncHumidityRoomsPayload> STREAM_CODEC =
            StreamCodec.ofMember(SyncHumidityRoomsPayload::write, SyncHumidityRoomsPayload::read);

    @Override
    public Type<SyncHumidityRoomsPayload> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeMap(values, FriendlyByteBuf::writeLong, FriendlyByteBuf::writeFloat);
    }

    private static SyncHumidityRoomsPayload read(RegistryFriendlyByteBuf buffer) {
        return new SyncHumidityRoomsPayload(buffer.readResourceLocation(),
                buffer.readMap(FriendlyByteBuf::readLong, FriendlyByteBuf::readFloat));
    }

    public static void handle(SyncHumidityRoomsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHumidityRoomCache.accept(payload.dimension, payload.values));
    }
}
