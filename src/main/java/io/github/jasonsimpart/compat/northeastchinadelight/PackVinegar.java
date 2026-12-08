package io.github.jasonsimpart.compat.northeastchinadelight;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.core.registries.BuiltInRegistries;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import de.cadentem.quality_food.core.codecs.Quality;

public final class PackVinegar {
    public static final ResourceLocation ITEM = ResourceLocation.fromNamespaceAndPath("northeast_china_delight", "vinegar");
    public static final ResourceLocation FLUID = ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "vinegar");
    public static final ResourceLocation DRY_YEAST = ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "dry_yeast");
    public static final ResourceLocation VAT_RECIPE = ResourceLocation.fromNamespaceAndPath("northeast_china_delight", "vat/vinegar");

    private PackVinegar() {}

    public static boolean isBottle(Item item) {
        return ITEM.equals(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean isBottle(ItemStack stack) {
        return !stack.isEmpty() && isBottle(stack.getItem());
    }

    public static boolean isYeast(ItemStack stack) {
        return !stack.isEmpty() && DRY_YEAST.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static boolean isFluid(Fluid fluid) {
        return FLUID.equals(BuiltInRegistries.FLUID.getKey(fluid));
    }

    public static Quality capInitialQuality(Quality quality) {
        return QualityBridge.ofLevel(Math.min(QualityBridge.ofLevel(2).level(), quality.level()));
    }
}
