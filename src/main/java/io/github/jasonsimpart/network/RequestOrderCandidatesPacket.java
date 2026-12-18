package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.OrderEntryCandidates;
import io.github.jasonsimpart.content.order.machine.OrderMachineMenu;
import io.github.jasonsimpart.content.order.machine.OrderRequesterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record RequestOrderCandidatesPacket(BlockPos pos) implements CustomPacketPayload {
    public static final Type<RequestOrderCandidatesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "request_order_candidates"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestOrderCandidatesPacket> STREAM_CODEC =
            StreamCodec.ofMember(RequestOrderCandidatesPacket::write, RequestOrderCandidatesPacket::read);

    @Override
    public Type<RequestOrderCandidatesPacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
    }

    private static RequestOrderCandidatesPacket read(RegistryFriendlyByteBuf buffer) {
        return new RequestOrderCandidatesPacket(buffer.readBlockPos());
    }

    public static void handle(RequestOrderCandidatesPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof OrderMachineMenu menu) || !menu.getPos().equals(payload.pos)) {
                return;
            }
            BlockEntity blockEntity = player.level().getBlockEntity(payload.pos);
            if (!(blockEntity instanceof OrderRequesterBlockEntity requester)) {
                return;
            }
            List<OrderEntryCandidates> groups = requester.getAccurateCandidateGroups();
            PacketDistributor.sendToPlayer(player, new SyncOrderCandidatesPacket(
                    payload.pos,
                    groups,
                    requester.getRequestStrategy(),
                    requester.getTargetAddress(),
                    requester.isAllowPartialRequests()
            ));
        });
    }
}
