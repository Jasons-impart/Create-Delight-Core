package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import static io.github.jasonsimpart.createdelightcore.content.bracer.BracerRecipe.*;

final class BracerWheel extends Screen {
    private static final double PI = Math.PI, HUD = PI / 2, HALF = PI / 5;
    private static final int OFF = -1, SETTINGS = -2, GAP = -3;
    private final UUID identity;
    private List<Tool> tools;
    private List<Group> groups;
    private List<Tool> outer = List.of();
    private int page = GAP;
    private float scale;
    ItemStack preview;

    BracerWheel(UUID identity) {
        super(text("title"));
        this.identity = identity;
    }

    private static Component text(String key) {
        return Component.translatable("createdelightcore.bracer." + key);
    }

    @Override protected void init() {
        scale = Math.min(width, height) / 280f;
        tools = Bracer.available(minecraft.level, BracerEvents.equipped(minecraft.player));
        groups = tools.stream().map(Tool::group).distinct().toList();
        page = GAP;
        outer = List.of();
        preview = null;
        var window = minecraft.getWindow();
        GLFW.glfwSetCursorPos(window.getWindow(), window.getScreenWidth()/2d, window.getScreenHeight()/2d);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        var stack = BracerEvents.equipped(minecraft.player);
        var data = Bracer.data(stack);
        if (!data.hasUUID("Identity") || !identity.equals(data.getUUID("Identity"))
                || !tools.equals(Bracer.available(minecraft.level, stack))) onClose();
    }

    private int count() { return outer.size() + (page == SETTINGS ? 1 : 0); }

    private static double wrap(double a) {
        return (a % (2*PI) + 2*PI) % (2*PI);
    }

    private int hit(double mx, double my) {
        double x = (mx-width/2d)/scale, y = (my-height/2d)/scale;
        double r = Math.hypot(x,y), a = Math.atan2(y,x);
        if (r <= 21) return OFF;
        if (r >= 23 && r <= 72) {
            double d = wrap(a-HUD-HALF);
            if (d >= 2*(PI-HALF)) return SETTINGS;
            if (!groups.isEmpty()) return (int)(d * groups.size() / (2*(PI-HALF)));
        }
        int n = count();
        if (r >= 80 && r <= 119 && n > 0)
            return groups.size() + (int)(wrap(a+HUD+PI/n)*n/(2*PI));
        return GAP;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int index = hit(mx,my);
        if (index == GAP) return true;
        if (index == OFF) {
            BracerClient.send(BracerAction.Type.OFF,identity,"");
            onClose();
        } else if (index == SETTINGS) {
            page = SETTINGS;
            outer = tools.stream().filter(t -> t.hud()!=null)
                    .sorted(Comparator.comparingInt(t -> t.hud().order())).toList();
        } else if (index < groups.size()) {
            page = index;
            var group = groups.get(index);
            outer = tools.stream().filter(t -> t.group().equals(group) && t.mode()).toList();
            if (outer.isEmpty()) onClose();
            else if (group.auto()) choose(outer.get(0));
        } else {
            int slot = index - groups.size();
            if (page == SETTINGS) BracerClient.toggle(slot == 0 ? null : outer.get(slot-1).ability());
            else choose(outer.get(slot));
        }
        return true;
    }

    private void choose(Tool t) {
        BracerClient.send(BracerAction.Type.SELECT, identity, t.ability());
        onClose();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        int hover = hit(mx,my);
        var stack = BracerEvents.equipped(minecraft.player);
        preview = hover == OFF ? ItemStack.EMPTY : null;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(width/2d,height/2d,0);
        pose.scale(scale,scale,1);
        sector(g,0,21,0,2*PI,hover==OFF,false);
        label(g,text("disable"),0,0,0xFFA38A,32);
        sector(g,23,72,HUD,2*HALF,hover==SETTINGS,page==SETTINGS);
        label(g,text("settings"),0,48,0xFFFFFF,44);
        for (int i=0;i<groups.size();i++) {
            var group=groups.get(i);
            double span=2*(PI-HALF)/groups.size(), angle=HUD+HALF+(i+.5)*span;
            sector(g,23,72,angle,span,hover==i,page==i);
            var t=tools.stream().filter(v -> v.group().equals(group)).findFirst().orElseThrow();
            if (hover==i && group.auto()) preview=BracerWrenches.preview(minecraft.player,stack,minecraft.hitResult);
            int x=(int)Math.round(47*Math.cos(angle)), y=(int)Math.round(47*Math.sin(angle));
            g.renderItem(new ItemStack(t.icon()),x-8,y-13);
            label(g,Component.translatable(group.heading()),x,y+10,0xFFFFFF,40);
        }
        int n=count();
        for (int i=0;i<n;i++) {
            double span=2*PI/n, angle=-HUD+i*span;
            boolean over=hover==groups.size()+i;
            int x=(int)Math.round(99*Math.cos(angle)), y=(int)Math.round(99*Math.sin(angle));
            if (page==SETTINGS) {
                Tool t=i==0 ? null : outer.get(i-1);
                boolean enabled=t==null ? BracerClient.hud.get() : BracerClient.visible(t.ability());
                sector(g,80,119,angle,span,over,false);
                label(g,t==null ? text("master") : t.label(),x,y,enabled ? 0x80FF95 : 0xAAAAAA,35);
            } else {
                Tool t=outer.get(i);
                sector(g,80,119,angle,span,over,t.ability().equals(Bracer.selected(stack)));
                var item=Bracer.tool(stack,t.ability());
                if (over) preview=t.projection() ? item : ItemStack.EMPTY;
                g.renderItem(item,x-8,y-13);
                label(g,t.label(),x,y+9,0xFFFFFF,34);
            }
        }
        pose.popPose();
    }

    private void label(GuiGraphics g, Component text, int x, int y, int color, int max) {
        float size=Math.min(.92f,(float)max/Math.max(1,font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(size,size,1);
        g.drawCenteredString(font,text,0,-4,color);
        g.pose().popPose();
    }

    private static void sector(GuiGraphics g,int inner,int outer,double angle,double span,boolean hover,boolean active) {
        g.flush();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        double gap=span>=2*PI ? 0 : .01;
        strip(g,inner,outer,angle,span-2*gap,hover ? 0xFFE59A : 0xAD8857);
        strip(g,inner==0 ? 0 : inner+1,outer-1,angle,span-4*gap,
                hover ? 0x355263 : active ? 0x146961 : 0x22272D);
    }

    private static void strip(GuiGraphics g,int inner,int outer,double mid,double span,int rgb) {
        var tess=Tesselator.getInstance();
        var buffer=tess.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP,DefaultVertexFormat.POSITION_COLOR);
        int steps=Math.max(4,(int)Math.ceil(span*26));
        var matrix=g.pose().last().pose();
        for (int i=0;i<=steps;i++) {
            double angle=mid+span*(.5-i/(double)steps);
            float x=(float)Math.cos(angle),y=(float)Math.sin(angle);
            buffer.vertex(matrix,x*inner,y*inner,0).color(0xff000000|rgb).endVertex();
            buffer.vertex(matrix,x*outer,y*outer,0).color(0xff000000|rgb).endVertex();
        }
        tess.end();
    }
}
