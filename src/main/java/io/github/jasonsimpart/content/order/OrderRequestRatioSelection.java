package io.github.jasonsimpart.content.order;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import de.cadentem.quality_food.core.codecs.Quality;

public record OrderRequestRatioSelection(String entryId, ItemStack stack, int weight, int quality) {
    public OrderRequestRatioSelection {
        entryId = entryId == null ? "" : entryId;
        stack = stack == null ? ItemStack.EMPTY : stack.copyWithCount(1);
        weight = Math.max(0, weight);
        quality = Math.max(0, quality);
    }

    public boolean isValid() {
        return !entryId.isBlank() && !stack.isEmpty() && weight > 0;
    }

    public CompoundTag write(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("EntryId", entryId);
        tag.put("Stack", stack.save(registries, new CompoundTag()));
        tag.putInt("Weight", weight);
        tag.putInt("Quality", quality);
        return tag;
    }

    public static OrderRequestRatioSelection read(net.minecraft.core.HolderLookup.Provider registries, CompoundTag tag) {
        return new OrderRequestRatioSelection(
                tag.getString("EntryId"),
                ItemStack.parseOptional(registries, tag.getCompound("Stack")),
                tag.getInt("Weight"),
                tag.getInt("Quality")
        );
    }

    public void send(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeUtf(entryId, 128);
        ItemStack.STREAM_CODEC.encode(buf, stack);
        buf.writeVarInt(weight);
        buf.writeVarInt(quality);
    }

    public static OrderRequestRatioSelection receive(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        return new OrderRequestRatioSelection(buf.readUtf(128), ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt());
    }
}
