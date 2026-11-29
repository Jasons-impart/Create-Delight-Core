package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.board.OrderBoardCandidate;
import io.github.jasonsimpart.content.order.board.OrderBoardClientHandler;
import io.github.jasonsimpart.content.order.board.OrderBoardState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncOrderBoardPacket(BlockPos pos, List<OrderBoardCandidate> candidates, boolean accepted,
                            int ticksUntilRefresh, int rerollCost) implements CustomPacketPayload {
    public static final Type<SyncOrderBoardPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "sync_order_board"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncOrderBoardPacket> STREAM_CODEC =
            StreamCodec.ofMember(SyncOrderBoardPacket::write, SyncOrderBoardPacket::read);

    public SyncOrderBoardPacket(BlockPos pos, OrderBoardState.Snapshot snapshot) {
        this(pos, snapshot.candidates(), snapshot.accepted(), snapshot.ticksUntilRefresh(), snapshot.rerollCost());
    }

    public SyncOrderBoardPacket {
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
        ticksUntilRefresh = Math.max(0, ticksUntilRefresh);
        rerollCost = Math.max(0, rerollCost);
    }

    @Override
    public Type<SyncOrderBoardPacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(candidates.size());
        candidates.forEach(candidate -> candidate.send(buffer));
        buffer.writeBoolean(accepted);
        buffer.writeVarInt(ticksUntilRefresh);
        buffer.writeVarInt(rerollCost);
    }

    private static SyncOrderBoardPacket read(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int size = Math.max(0, buffer.readVarInt());
        List<OrderBoardCandidate> candidates = new ArrayList<>(Math.min(3, size));
        for (int i = 0; i < size; i++) {
            OrderBoardCandidate candidate = OrderBoardCandidate.receive(buffer);
            if (i < 3) {
                candidates.add(candidate);
            }
        }
        return new SyncOrderBoardPacket(pos, candidates, buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(SyncOrderBoardPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> OrderBoardClientHandler.handleSync(payload));
    }
}
