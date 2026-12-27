package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;

final class CompassHud {
    static void draw(GuiGraphics gui, Minecraft mc, ItemStack charm) {
        var tools = Bracer.available(mc.level, charm).stream()
                .filter(t -> t.hud() != null && BracerClient.visible(t.ability()) && (!t.hud().activeOnly() ||
                        (t.group().auto() ? BracerWrenches.preview(mc.player, charm, mc.hitResult).is(t.icon())
                                && Bracer.WRENCH.equals(Bracer.selected(charm)) : t.ability().equals(Bracer.selected(charm)))))
                .sorted(Comparator.comparingInt(t -> t.hud().order())).toList();
        int start = (gui.guiWidth() - tools.size() * 20) / 2;
        int x = start, leftY = 5, rightY = 5;
        for (var tool : tools) {
            ItemStack item = Bracer.tool(charm, tool.ability());
            var hud = tool.hud();
            if (hud.renderer().equals("meteorite")) meteor(gui, mc, item, x + 10);
            else gui.renderItem(mc.player, item, x + 2, 8, 0);
            x += 20;
            var panel = hud.panel();
            if (panel == null) continue;
            int width = Math.min(panel.width(), start - 9);
            if (width <= 0) continue;
            boolean left = panel.side().equals("left");
            int y = left ? leftY : rightY;
            int px = left ? start - width - 4 : start + tools.size() * 20 + 4;
            var fields = new java.util.HashMap<String,String>();
            fields.put("name", item.getHoverName().getString());
            fields.put("durability", Integer.toString(item.getMaxDamage() - item.getDamageValue()));
            fields.put("max_damage", Integer.toString(item.getMaxDamage()));
            int state = panel.source().equals("item") ? 2 : search(mc,item,panel.source().equals("structure"),fields);
            if (state == 0) continue;
            for (var pair : state == 2 ? panel.rows() : panel.pending()) {
                String a = field(fields, pair.get(0)), b = field(fields, pair.get(1));
                if (a.isEmpty() && b.isEmpty()) continue;
                int color = state == 2 ? 0x9BEBA5 : state == 1 ? 0xFFE19A : 0xFFAB99;
                row(gui, mc.font, px, y, width, a, b, pair.get(0).equals("status") ? color : 0xDDDDDD, panel.scale());
                y += Math.max(11, (int)Math.ceil(10 * panel.scale()));
            }
            if (left) leftY = y; else rightY = y;
        }
    }

    private static String field(java.util.Map<String,String> fields, String key) {
        return key.startsWith("text:") ? I18n.get(key.substring(5)) : fields.getOrDefault(key, "");
    }

    private static int search(Minecraft mc, ItemStack item, boolean structure, java.util.Map<String,String> fields) {
        var tag = item.getTag();
        if (tag == null) return 0;
        int state = tag.getInt("State");
        String status = switch (state) {
            case 1 -> "searching";
            case 2 -> "found";
            case 3 -> "notFound";
            default -> null;
        };
        if (status == null) return 0;
        var key = ResourceLocation.tryParse(tag.getString(structure ? "StructureKey" : "BiomeKey"));
        if (key == null) return 0;
        String prefix = structure ? "string.explorerscompass." : "string.naturescompass.";
        String label = I18n.get(prefix + status);
        String name = targetName(key, structure);
        String coords = "", distance = "";
        if (state != 2) {
            coords = I18n.get(prefix + "radius");
            distance = Integer.toString(tag.getInt("SearchRadius"));
        } else if ((!tag.contains("DisplayCoordinates") || tag.getBoolean("DisplayCoordinates"))
                && tag.contains("FoundX") && tag.contains("FoundZ")) {
            int tx = tag.getInt("FoundX"), tz = tag.getInt("FoundZ");
            coords = tx + ", " + tz;
            var pos = mc.player.blockPosition();
            distance = (int) Math.hypot((double) tx - pos.getX(), (double) tz - pos.getZ()) + " m";
        }
        fields.put("status", label);
        fields.put("target", name);
        if (state == 2) {
            fields.put("coordinates",coords);
            fields.put("distance",distance);
        } else {
            fields.put("radius_label",coords);
            fields.put("radius",distance);
        }
        return state;
    }

    private static String targetName(ResourceLocation id, boolean structure) {
        if (structure && StructureNames.pretty != null) {
            try {
                return (String) StructureNames.pretty.invoke(null, id);
            } catch (ReflectiveOperationException ignored) {
                // Fall through to the registry translation for incompatible versions.
            }
        }
        String key = Util.makeDescriptionId(structure ? "structure" : "biome", id);
        return I18n.exists(key) ? I18n.get(key) : id.getPath().replace('_', ' ');
    }

    private static final class StructureNames {
        static final java.lang.reflect.Method pretty = find();
        private static java.lang.reflect.Method find() {
            try {
                return Class.forName("com.chaosthedude.explorerscompass.util.StructureUtils")
                        .getMethod("getPrettyStructureName", ResourceLocation.class);
            } catch (ReflectiveOperationException ignored) {
                return null;
            }
        }
    }

    private static void row(GuiGraphics gui, Font font, int x, int y, int width, String left, String right, int color, float maxScale) {
        int l = font.width(left), r = font.width(right);
        float scale = Math.min(maxScale, (float) width / (l + r + 8));
        if (scale < .62f && maxScale >= .62f && width > (l + 24) * .62f) {
            right = font.plainSubstrByWidth(right, (int) (width / .62f) - l - 8 - font.width("…")) + "…";
            r = font.width(right);
            scale = Math.min(maxScale, (float) width / (l + r + 8));
        }
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        gui.drawString(font, left, 0, 0, color, true);
        gui.drawString(font, right, Math.round(width / scale) - r, 0, 0xFFFFFF, true);
        pose.popPose();
    }

    private static void meteor(GuiGraphics gui, Minecraft mc, ItemStack item, int center) {
        // AE2 rotates its GUI model by 225 degrees around Y. Resolve the dynamic
        // model with the local player and tilt only around X for a readable dial.
        var pose = gui.pose();
        gui.flush();
        pose.pushPose();
        try {
            pose.translate(center, 16, 150);
            pose.scale(37, -37, 37);
            pose.mulPose(Axis.XP.rotationDegrees(82));
            pose.translate(0, .43, 0);
            mc.getItemRenderer().renderStatic(mc.player, item, ItemDisplayContext.NONE, false, pose,
                    gui.bufferSource(), mc.level, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            gui.flush();
        } finally {
            pose.popPose();
        }
        highlightPointer(gui, mc, item, center);
    }

    // Use AE2's already rotated pointer quad, never a second bearing calculation.
    // In AE2 15.4 the pointer alone has a horizontal face at 1.5 model pixels.
    private static void highlightPointer(GuiGraphics gui, Minecraft mc, ItemStack item, int center) {
        var model = mc.getItemRenderer().getModel(item, mc.level, mc.player, 0);
        for (var quad : model.getQuads(null, null, net.minecraft.util.RandomSource.create(42),
                net.minecraftforge.client.model.data.ModelData.EMPTY, null)) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            // The pointer mesh is slightly off-centre. Measure tip minus tail.
            float dx = 0, dz = 0;
            boolean top = true;
            for (int i = 0; i < 4; i++) {
                int base = i * stride;
                if (Math.abs(Float.intBitsToFloat(vertices[base + 1]) - 1.5f / 16) > .001f) {
                    top = false;
                    break;
                }
                float x = Float.intBitsToFloat(vertices[base]) - .5f;
                float z = Float.intBitsToFloat(vertices[base + 2]) - .5f;
                int sign = x*x + z*z > .004f ? 1 : -1;
                dx += sign * x;
                dz += sign * z;
            }
            if (!top || Math.hypot(dx, dz) < .1) continue;
            var pose = gui.pose();
            pose.pushPose();
            pose.translate(center, 15.5, 160);
            pose.mulPose(Axis.ZP.rotation((float) Math.atan2(dz, dx)));
            gui.fill(0, -1, 6, 1, 0xFF23E7FF);
            gui.fill(4, -1, 6, 1, 0xFFFFFFFF);
            gui.fill(-1, -1, 1, 1, 0xFFB3C5D2);
            pose.popPose();
            break;
        }
    }
}
