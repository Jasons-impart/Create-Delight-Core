package io.github.jasonsimpart.registry;

import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/**
 * 自定义伤害类型。数据本体由 {@code data/createdelightcore/damage_type/*.json} 提供，
 * 这里只保留键与取用入口，避免依赖 datagen。
 */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> MOLTEN_METAL = key("molten_metal");
    public static final ResourceKey<DamageType> ICE_CREAM = key("ice_cream");
    public static final ResourceKey<DamageType> RADIATION = key("radiation");

    private ModDamageTypes() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE,
                ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, name));
    }

    private static DamageSource source(ResourceKey<DamageType> key, LevelReader level) {
        Registry<DamageType> registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(registry.getHolderOrThrow(key));
    }

    public static DamageSource moltenMetal(LevelReader level) {
        return source(MOLTEN_METAL, level);
    }

    public static DamageSource iceCream(LevelReader level) {
        return source(ICE_CREAM, level);
    }

    public static DamageSource radiation(LevelReader level) {
        return source(RADIATION, level);
    }
}
