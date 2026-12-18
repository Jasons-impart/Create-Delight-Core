package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.board.OrderBoardBlockEntity;
import io.github.jasonsimpart.content.order.board.OrderBoardMenu;
import io.github.jasonsimpart.content.order.board.OrderBoardState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AcceptOrderBoardCandidatePacket(BlockPos pos, int index) implements CustomPacketPayload {
    public static final Type<AcceptOrderBoardCandidatePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "accept_order_board_candidate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AcceptOrderBoardCandidatePacket> STREAM_CODEC =
            StreamCodec.ofMember(AcceptOrderBoardCandidatePacket::write, AcceptOrderBoardCandidatePacket::read);

    @Override
    public Type<AcceptOrderBoardCandidatePacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(index);
    }

    private static AcceptOrderBoardCandidatePacket read(RegistryFriendlyByteBuf buffer) {
        return new AcceptOrderBoardCandidatePacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public static void handle(AcceptOrderBoardCandidatePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof OrderBoardMenu menu) || !menu.getPos().equals(payload.pos)) {
                return;
            }
            BlockEntity blockEntity = player.level().getBlockEntity(payload.pos);
            if (!(blockEntity instanceof OrderBoardBlockEntity board)) {
                return;
            }
            OrderBoardState.AcceptResult result = OrderBoardState.accept(player, board, payload.index);
            player.displayClientMessage(Component.translatable(result.messageKey()), true);
            PacketDistributor.sendToPlayer(player, new SyncOrderBoardPacket(payload.pos, result.snapshot()));
        });
    }
}
