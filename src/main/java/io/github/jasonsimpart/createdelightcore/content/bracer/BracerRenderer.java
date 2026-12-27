package io.github.jasonsimpart.createdelightcore.content.bracer;

import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class BracerRenderer implements ICurioRenderer {
    private static final ResourceLocation TEXTURE = CreateDelightCore.id("textures/entity/tool_ability_charm.png");
    private final ModelPart cuff;

    public BracerRenderer() {
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, 3, -2.5F, 5, 6, 5)
                .texOffs(0, 12).addBox(-3.5F, 3, -2.5F, 5, 1, 5, new CubeDeformation(.2F,.05F,.2F))
                .texOffs(0, 12).addBox(-3.5F, 8, -2.5F, 5, 1, 5, new CubeDeformation(.2F,.05F,.2F))
                .texOffs(0, 19).addBox(-4, 4, -2, 1, 4, 4)
                .texOffs(12, 19).addBox(-4.4F, 5, -1, 1, 2, 2), PartPose.ZERO);
        cuff = LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T,M> parent,
            MultiBufferSource buffers, int light, float swing, float amount, float partial,
            float age, float yaw, float pitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> humanoid) || !slot.visible()
                || !slot.identifier().equals(Bracer.SLOT) || slot.entity().isInvisible()) return;
        pose.pushPose();
        humanoid.rightArm.translateAndRotate(pose);
        if (slot.entity() instanceof net.minecraft.client.player.AbstractClientPlayer player
                && "slim".equals(player.getModelName())) pose.scale(.82F, 1, 1);
        pose.translate(0, 6F / 16, 0);
        pose.scale(1.09F, 1.20F, 1.09F);
        pose.translate(0, -6F / 16, 0);
        cuff.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
