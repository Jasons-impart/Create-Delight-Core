package io.github.jasonsimpart.content.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 1.21.1 的物品自定义 NBT 入口。
 * <p>
 * 1.20.1 的 {@code ItemStack#getTag/setTag/getOrCreateTag} 在 1.21.1 已移除，
 * 自定义数据统一走 {@link DataComponents#CUSTOM_DATA}。这里保留同样的读写语义，
 * 让移植代码不必到处写 {@code CustomData} 的样板。
 */
public final class ItemNbt {
    private ItemNbt() {
    }

    /** 取副本；没有自定义数据时返回空 tag。 */
    public static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    /** 取副本；没有自定义数据时返回 {@code null}。 */
    public static @Nullable CompoundTag getOrNull(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    public static boolean hasData(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_DATA);
    }

    public static void set(ItemStack stack, @Nullable CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** 就地修改自定义数据；没有时新建。 */
    public static void update(ItemStack stack, Consumer<CompoundTag> action) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, action);
    }

    public static boolean contains(ItemStack stack, String key) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(key);
    }

    public static void remove(ItemStack stack, String key) {
        if (!hasData(stack)) {
            return;
        }
        update(stack, tag -> tag.remove(key));
        CompoundTag remaining = getOrNull(stack);
        if (remaining == null || remaining.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        }
    }

    public static CompoundTag getOrCreate(ItemStack stack) {
        CompoundTag tag = get(stack);
        set(stack, tag);
        return tag;
    }
}
