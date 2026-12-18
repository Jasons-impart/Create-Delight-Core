package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.OrderCandidate;
import io.github.jasonsimpart.content.order.OrderEntry;
import io.github.jasonsimpart.content.order.OrderEntryCandidates;
import io.github.jasonsimpart.content.order.OrderRequestStrategy;
import io.github.jasonsimpart.content.order.machine.OrderMachineClientHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncOrderCandidatesPacket(BlockPos pos, List<OrderEntryCandidates> groups, OrderRequestStrategy strategy,
                                 String targetAddress, boolean allowPartial) implements CustomPacketPayload {
    public static final Type<SyncOrderCandidatesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "sync_order_candidates"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncOrderCandidatesPacket> STREAM_CODEC =
            StreamCodec.ofMember(SyncOrderCandidatesPacket::write, SyncOrderCandidatesPacket::read);

    public SyncOrderCandidatesPacket(BlockPos pos, List<OrderEntryCandidates> groups) {
        this(pos, groups, OrderRequestStrategy.empty(), "", false);
    }

    public SyncOrderCandidatesPacket {
        groups = List.copyOf(groups);
        strategy = strategy == null ? OrderRequestStrategy.empty() : strategy;
        targetAddress = targetAddress == null ? "" : targetAddress;
    }

    @Override
    public Type<SyncOrderCandidatesPacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(groups.size());
        for (OrderEntryCandidates group : groups) {
            buffer.writeNbt(group.entry().write());
            buffer.writeVarInt(group.candidates().size());
            for (OrderCandidate candidate : group.candidates()) {
                ItemStack.STREAM_CODEC.encode(buffer, candidate.stack());
                buffer.writeVarInt(candidate.count());
                buffer.writeVarInt(candidate.quality());
            }
        }
        strategy.send(buffer);
        buffer.writeUtf(targetAddress, 128);
        buffer.writeBoolean(allowPartial);
    }

    private static SyncOrderCandidatesPacket read(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int groupCount = buffer.readVarInt();
        List<OrderEntryCandidates> groups = new ArrayList<>();
        for (int groupIndex = 0; groupIndex < groupCount; groupIndex++) {
            CompoundTag entryTag = buffer.readNbt();
            OrderEntry entry = OrderEntry.read(entryTag == null ? new CompoundTag() : entryTag);
            int candidateCount = buffer.readVarInt();
            List<OrderCandidate> candidates = new ArrayList<>();
            for (int candidateIndex = 0; candidateIndex < candidateCount; candidateIndex++) {
                candidates.add(new OrderCandidate(ItemStack.STREAM_CODEC.decode(buffer),
                        buffer.readVarInt(), buffer.readVarInt()));
            }
            groups.add(new OrderEntryCandidates(entry, candidates));
        }
        OrderRequestStrategy strategy = OrderRequestStrategy.receive(buffer);
        return new SyncOrderCandidatesPacket(pos, groups, strategy, buffer.readUtf(128), buffer.readBoolean());
    }

    public static void handle(SyncOrderCandidatesPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> OrderMachineClientHandler.handleCandidateSync(payload));
    }
}
