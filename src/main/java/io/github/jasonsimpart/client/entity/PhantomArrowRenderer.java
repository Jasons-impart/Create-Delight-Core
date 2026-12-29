package io.github.jasonsimpart.client.entity;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.entity.PhantomArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class PhantomArrowRenderer extends ArrowRenderer<PhantomArrowEntity> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "textures/entity/phantom_arrow.png");

    public PhantomArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(PhantomArrowEntity entity) {
        return TEXTURE;
    }
}
