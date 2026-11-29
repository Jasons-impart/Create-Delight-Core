package io.github.jasonsimpart.content.order;

import com.simibubi.create.content.logistics.BigItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import de.cadentem.quality_food.core.codecs.Quality;

public record OrderRequestSelection(String entryId, ItemStack stack, int count, int quality) {
    public OrderRequestSelection {
        entryId = entryId == null ? "" : entryId;
        stack = stack == null ? ItemStack.EMPTY : stack.copyWithCount(1);
        count = Math.max(0, count);
        quality = Math.max(0, quality);
    }

    public boolean isValid() {
        return !entryId.isBlank() && !stack.isEmpty() && count > 0 && quality > 0;
    }

    public BigItemStack asBigItemStack() {
        return new BigItemStack(stack.copy(), count);
    }

    public CompoundTag write(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("EntryId", entryId);
        tag.put("Stack", stack.save(registries, new CompoundTag()));
        tag.putInt("Count", count);
        tag.putInt("Quality", quality);
        return tag;
    }

    public static OrderRequestSelection read(net.minecraft.core.HolderLookup.Provider registries, CompoundTag tag) {
        return new OrderRequestSelection(
                tag.getString("EntryId"),
                ItemStack.parseOptional(registries, tag.getCompound("Stack")),
                tag.getInt("Count"),
                tag.getInt("Quality")
        );
    }

    public void send(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeUtf(entryId, 128);
        ItemStack.STREAM_CODEC.encode(buf, stack);
        buf.writeVarInt(count);
        buf.writeVarInt(quality);
    }

    public static OrderRequestSelection receive(net.minecraft.network.RegistryFriendlyByteBuf buf) {
        return new OrderRequestSelection(buf.readUtf(128), ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt());
    }
}
