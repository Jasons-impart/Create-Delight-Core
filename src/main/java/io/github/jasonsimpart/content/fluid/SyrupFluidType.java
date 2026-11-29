package io.github.jasonsimpart.content.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Consumer;

public class SyrupFluidType extends FluidType {
    private final ResourceLocation texture;

    public SyrupFluidType(Properties properties, ResourceLocation stillTexture, ResourceLocation flowingTexture) {
        super(properties);
        this.texture = stillTexture;
    }

    @Override
    public String getDescriptionId() {
        ResourceLocation key = NeoForgeRegistries.FLUID_TYPES.getKey(this);
        return key == null ? super.getDescriptionId() : fluidDescriptionId(key);
    }

    @Override
    public String getDescriptionId(FluidStack stack) {
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return key == null ? super.getDescriptionId(stack) : fluidDescriptionId(key);
    }

    @Override
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return texture;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return texture;
            }
        });
    }

    private static String fluidDescriptionId(ResourceLocation key) {
        String path = key.getPath();
        if (path.startsWith("flowing_"))
            path = path.substring("flowing_".length());
        return "fluid." + key.getNamespace() + "." + path;
    }
}
