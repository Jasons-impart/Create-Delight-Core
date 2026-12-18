package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.OrderRequestMode;
import io.github.jasonsimpart.content.order.OrderRequestStrategy;
import io.github.jasonsimpart.content.order.machine.OrderMachineMenu;
import io.github.jasonsimpart.content.order.machine.OrderRequesterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetOrderRequestPacket(BlockPos pos, OrderRequestStrategy strategy, String targetAddress,
                            boolean allowPartial, boolean trigger) implements CustomPacketPayload {
    public static final Type<SetOrderRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "set_order_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SetOrderRequestPacket> STREAM_CODEC =
            StreamCodec.ofMember(SetOrderRequestPacket::write, SetOrderRequestPacket::read);

    public SetOrderRequestPacket {
        strategy = strategy == null ? OrderRequestStrategy.empty() : strategy;
        targetAddress = targetAddress == null ? "" : targetAddress;
    }

    @Override
    public Type<SetOrderRequestPacket> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        strategy.send(buffer);
        buffer.writeUtf(targetAddress, 128);
        buffer.writeBoolean(allowPartial);
        buffer.writeBoolean(trigger);
    }

    private static SetOrderRequestPacket read(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        OrderRequestStrategy strategy = OrderRequestStrategy.receive(buffer);
        return new SetOrderRequestPacket(pos, strategy, buffer.readUtf(128), buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(SetOrderRequestPacket payload, IPayloadContext context) {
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
            if (payload.strategy.isEmpty()) {
                player.displayClientMessage(Component.translatable("createdelightcore.order_request.no_selection"), true);
                return;
            }
            requester.setRequestStrategy(payload.strategy, payload.targetAddress, payload.allowPartial);
            if (payload.trigger) {
                boolean enoughItems = payload.strategy.mode() == OrderRequestMode.RATIO
                        ? requester.hasEnoughSelectedStacks()
                        : payload.allowPartial || requester.hasEnoughSelectedStacks();
                boolean success = requester.triggerSelectedRequest();
                if (success) {
                    player.displayClientMessage(Component.translatable("createdelightcore.order_request.sent"), true);
                } else if (!enoughItems) {
                    player.displayClientMessage(Component.translatable("createdelightcore.order_request.not_enough_items"), true);
                } else {
                    player.displayClientMessage(Component.translatable("createdelightcore.order_request.failed"), true);
                }
            } else {
                player.displayClientMessage(Component.translatable("createdelightcore.order_request.saved"), true);
            }
        });
    }
}
