package io.github.jasonsimpart.mixin.farmersrespite;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Farmer's Respite 3.0.1: harvesting tea leaves still yields the processed FR
 * leaves. CDPR keeps Youkai's raw {@code tea_leaves} as the harvest input for
 * the Youkai/FR processing recipes, so replace only the three FR leaf stacks.
 */
@Pseudo
@Mixin(targets = "com.farmersrespite.common.block.TeaBushBlock", remap = false)
public abstract class TeaBushBlockMixin {
    @Unique
    private static final ResourceLocation createdelightcore$rawTea =
            ResourceLocation.fromNamespaceAndPath("youkaishomecoming", "tea_leaves");

    // FR 3.0.1 useItemOn has five leaf-stack sites and one stick-stack site.
    @ModifyArg(
            method = "useItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;<init>(Lnet/minecraft/world/level/ItemLike;I)V"
            ),
            index = 0,
            remap = false,
            require = 6,
            allow = 6
    )
    private ItemLike createdelightcore$harvestRawTea(ItemLike original) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(original.asItem());
        if (id != null && "farmersrespite".equals(id.getNamespace())
                && ("green_tea_leaves".equals(id.getPath())
                || "yellow_tea_leaves".equals(id.getPath())
                || "black_tea_leaves".equals(id.getPath()))
                && BuiltInRegistries.ITEM.containsKey(createdelightcore$rawTea)) {
            return BuiltInRegistries.ITEM.get(createdelightcore$rawTea);
        }
        return original;
    }
}
