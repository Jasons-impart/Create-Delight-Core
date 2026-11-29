package io.github.jasonsimpart.content.configuration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;

public record ConfigurationRequirement(Ingredient ingredient, int count) {
    public static final Codec<ConfigurationRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ConfigurationRequirement::ingredient),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ConfigurationRequirement::count)
    ).apply(instance, ConfigurationRequirement::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigurationRequirement> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ConfigurationRequirement::ingredient,
            ByteBufCodecs.VAR_INT, ConfigurationRequirement::count,
            ConfigurationRequirement::new);

    public ConfigurationRequirement {
        if (count < 1) {
            throw new IllegalArgumentException("Configuration requirement count must be positive");
        }
    }
}
