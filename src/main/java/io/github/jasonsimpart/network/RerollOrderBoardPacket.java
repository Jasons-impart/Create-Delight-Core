package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.board.OrderBoardBlockEntity;
import io.github.jasonsimpart.content.order.board.OrderBoardMenu;
import io.github.jasonsimpart.content.order.board.OrderBoardState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RerollOrderBoardPacket(BlockPos pos) implements CustomPacketPayload {
    public static final Type<RerollOrderBoardPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "reroll_order_board"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RerollOrderBoardPacket> STREAM_CODEC =
            StreamCodec.ofMember(RerollOrderBoardPacket::write, RerollOrderBoardPacket::read);

    @Override
    public Type<RerollOrderBoardPacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
    }

    private static RerollOrderBoardPacket read(RegistryFriendlyByteBuf buffer) {
        return new RerollOrderBoardPacket(buffer.readBlockPos());
    }

    public static void handle(RerollOrderBoardPacket payload, IPayloadContext context) {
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
            OrderBoardState.RerollResult result = OrderBoardState.reroll(player, board);
            player.displayClientMessage(result.message(), true);
            PacketDistributor.sendToPlayer(player, new SyncOrderBoardPacket(payload.pos, result.snapshot()));
        });
    }
}
