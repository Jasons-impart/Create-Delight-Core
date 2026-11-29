package io.github.jasonsimpart.network;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.configuration.ConfigurationMode;
import io.github.jasonsimpart.content.configuration.ConfigurationModuleItem;
import io.github.jasonsimpart.content.configuration.ConfigurationModuleManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/** 客户端选定配置模块模式后回传服务端（1.20.1 SelectConfigurationModePacket 的 NeoForge 版）。 */
public record SelectConfigurationModePayload(InteractionHand hand, ResourceLocation modeId) implements CustomPacketPayload {
    public static final Type<SelectConfigurationModePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "select_configuration_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectConfigurationModePayload> STREAM_CODEC =
            StreamCodec.ofMember(SelectConfigurationModePayload::write, SelectConfigurationModePayload::read);

    @Override
    public Type<SelectConfigurationModePayload> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeEnum(hand);
        buffer.writeResourceLocation(modeId);
    }

    private static SelectConfigurationModePayload read(RegistryFriendlyByteBuf buffer) {
        return new SelectConfigurationModePayload(buffer.readEnum(InteractionHand.class), buffer.readResourceLocation());
    }

    public static void handle(SelectConfigurationModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ItemStack stack = player.getItemInHand(payload.hand);
            if (!(stack.getItem() instanceof ConfigurationModuleItem)) {
                return;
            }
            Optional<ConfigurationMode> selected = ConfigurationModuleManager.select(stack, payload.modeId);
            if (selected.isEmpty()) {
                player.displayClientMessage(Component.translatable(
                        "item.createdelightcore.configuration_module.error.invalid_mode"), true);
                return;
            }
            Item target = BuiltInRegistries.ITEM.get(selected.get().target());
            player.displayClientMessage(Component.translatable(
                    "item.createdelightcore.configuration_module.message.mode",
                    target == null ? selected.get().target().toString() : target.getDescription()), true);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        });
    }
}
