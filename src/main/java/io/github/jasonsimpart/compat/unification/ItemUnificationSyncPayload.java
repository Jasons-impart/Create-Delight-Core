package io.github.jasonsimpart.compat.unification;

import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Set;

public record ItemUnificationSyncPayload(Set<ResourceLocation> removedItems) implements CustomPacketPayload {
    public static final Type<ItemUnificationSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "item_unification_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemUnificationSyncPayload> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list(65536))
                    .map(list -> new ItemUnificationSyncPayload(Set.copyOf(list)),
                            payload -> List.copyOf(payload.removedItems))
                    .cast();

    public ItemUnificationSyncPayload {
        removedItems = Set.copyOf(removedItems);
    }

    @Override
    public Type<ItemUnificationSyncPayload> type() {
        return TYPE;
    }

    public static void handle(ItemUnificationSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientItemUnificationCache.replace(payload.removedItems));
    }
}
