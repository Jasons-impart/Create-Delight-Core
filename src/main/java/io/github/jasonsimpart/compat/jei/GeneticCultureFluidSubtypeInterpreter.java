package io.github.jasonsimpart.compat.jei;

import io.github.jasonsimpart.content.fluid.GeneticCultureFluidType;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;

public class GeneticCultureFluidSubtypeInterpreter implements IIngredientSubtypeInterpreter<FluidStack> {
    @Override
    public String apply(FluidStack ingredient, UidContext context) {
        net.minecraft.world.item.component.CustomData data =
                ingredient.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) {
            return NONE;
        }
        CompoundTag tag = data.copyTag();

        Tag colorTag = tag.get(GeneticCultureFluidType.COLOR_KEY);
        String color = colorTag == null ? "" : colorTag.getAsString();
        return tag.getString(GeneticCultureFluidType.VARIANT_KEY)
                + ";" + color
                + ";" + tag.getString(GeneticCultureFluidType.NAME_KEY)
                + ";" + tag.getString(GeneticCultureFluidType.CUSTOM_NAME_KEY);
    }
}
