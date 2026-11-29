package io.github.jasonsimpart.content.fluid;

import com.google.gson.JsonParseException;
import com.simibubi.create.AllFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * A virtual fluid type whose visual identity is carried by each FluidStack.
 *
 * <p>Supported NBT keys:</p>
 * <ul>
 *     <li>{@code Color}: RGB/ARGB integer or hexadecimal string.</li>
 *     <li>{@code Name}: translation key used as the display name.</li>
 *     <li>{@code CustomName}: literal text or a serialized JSON component.</li>
 *     <li>{@code Variant}: stable subtype identifier for recipe and JEI use.</li>
 * </ul>
 */
public class GeneticCultureFluidType extends AllFluids.TintedFluidType {
    public static final String COLOR_KEY = "Color";
    public static final String NAME_KEY = "Name";
    public static final String CUSTOM_NAME_KEY = "CustomName";
    public static final String VARIANT_KEY = "Variant";
    public static final int DEFAULT_COLOR = 0xFF7D8C6C;

    public GeneticCultureFluidType(Properties properties, ResourceLocation stillTexture, ResourceLocation flowingTexture) {
        super(properties, stillTexture, flowingTexture);
    }

    @Override
    public int getTintColor(FluidStack stack) {
        CompoundTag tag = customDataOf(stack);
        if (tag == null) {
            return DEFAULT_COLOR;
        }

        if (tag.contains(COLOR_KEY, Tag.TAG_ANY_NUMERIC)) {
            return withDefaultAlpha(tag.getInt(COLOR_KEY));
        }

        if (tag.contains(COLOR_KEY, Tag.TAG_STRING)) {
            return parseHexColor(tag.getString(COLOR_KEY));
        }

        return DEFAULT_COLOR;
    }

    /** 1.21.1 起 NBT 并入 CUSTOM_DATA 组件，原来直接拿 FluidStack#getTag 的地方统一走这里。 */
    @Nullable
    private static CompoundTag customDataOf(FluidStack stack) {
        net.minecraft.world.item.component.CustomData data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    private static int parseHexColor(String value) {
        String normalized = value.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        } else if (normalized.startsWith("0x") || normalized.startsWith("0X")) {
            normalized = normalized.substring(2);
        }

        try {
            return withDefaultAlpha((int) Long.parseUnsignedLong(normalized, 16));
        } catch (NumberFormatException ignored) {
            return DEFAULT_COLOR;
        }
    }

    private static int withDefaultAlpha(int color) {
        return (color & 0xFF000000) == 0 ? color | 0xFF000000 : color;
    }

    @Override
    public Component getDescription(FluidStack stack) {
        CompoundTag tag = customDataOf(stack);
        if (tag == null) {
            return super.getDescription(stack);
        }

        if (tag.contains(CUSTOM_NAME_KEY, Tag.TAG_STRING)) {
            Component customName = parseCustomName(tag.getString(CUSTOM_NAME_KEY));
            if (customName != null) {
                return customName;
            }
        }

        if (tag.contains(NAME_KEY, Tag.TAG_STRING)) {
            String translationKey = tag.getString(NAME_KEY);
            if (!translationKey.isBlank()) {
                return Component.translatable(translationKey);
            }
        }

        return super.getDescription(stack);
    }

    @Nullable
    private static Component parseCustomName(String customName) {
        if (customName.isBlank()) {
            return null;
        }

        if (customName.startsWith("{") || customName.startsWith("[")) {
            try {
                // 1.21.1 的 Component.Serializer.fromJson 需要 HolderLookup.Provider，这里没有注册表上下文，
                // 改用无上下文的 ComponentSerialization.CODEC 走 JsonOps 解析。
                Component parsed = net.minecraft.network.chat.ComponentSerialization.CODEC
                        .parse(com.mojang.serialization.JsonOps.INSTANCE,
                                com.google.gson.JsonParser.parseString(customName))
                        .result()
                        .orElse(null);
                if (parsed != null) {
                    return parsed;
                }
            } catch (RuntimeException ignored) {
                // Fall through to literal text so malformed data remains readable.
            }
        }

        return Component.literal(customName);
    }

    @Override
    protected int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return NO_TINT;
    }
}
