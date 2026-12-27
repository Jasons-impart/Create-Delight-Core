package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Local overlay only. Never replace a hand stack or cancel vanilla rendering. */
public final class BracerProjection {
    private BracerProjection() {}

    @SubscribeEvent
    public static void firstPerson(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getHand() != InteractionHand.MAIN_HAND || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
        var tool = BracerClient.projectedTool();
        if (tool.isEmpty()) return;
        var pose = event.getPoseStack();
        pose.pushPose();
        float swing = (float)Math.sin(Math.sqrt(event.getSwingProgress()) * Math.PI);
        pose.translate(.34 - .12 * swing, -.22 + .04 * swing, -.62);
        pose.mulPose(Axis.YP.rotationDegrees(-15));
        pose.scale(.24F, .24F, .24F);
        draw(tool, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    private static void draw(ItemStack tool, PoseStack pose, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        // Glint and base vertices must not be interleaved in the same buffer.
        MultiBufferSource ghost = layer -> {
            if (layer == RenderType.glintDirect() || layer == RenderType.glint()
                    || layer == RenderType.glintTranslucent() || layer == RenderType.entityGlint()
                    || layer == RenderType.entityGlintDirect()) return buffers.getBuffer(layer);
            return new VertexConsumerWrapper(buffers.getBuffer(Sheets.translucentItemSheet())) {
                @Override public VertexConsumer color(int red, int green, int blue, int alpha) {
                    super.color(red * 3 / 4, green, blue, alpha * 3 / 5);
                    return this;
                }
            };
        };
        mc.getItemRenderer().renderStatic(mc.player, tool, ItemDisplayContext.GUI, false, pose, ghost,
                mc.level, light, OverlayTexture.NO_OVERLAY, 0);
    }
}
