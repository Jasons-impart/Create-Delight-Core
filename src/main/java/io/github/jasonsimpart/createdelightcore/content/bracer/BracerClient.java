package io.github.jasonsimpart.createdelightcore.content.bracer;

import io.github.jasonsimpart.createdelightcore.network.CDNetwork;
import io.github.jasonsimpart.createdelightcore.registry.CDItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.*;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import java.util.UUID;
import static io.github.jasonsimpart.createdelightcore.content.bracer.BracerAction.Type.*;

public final class BracerClient {
    private static final KeyMapping MENU = key("bracer", GLFW.GLFW_KEY_RIGHT_BRACKET);
    private static final KeyMapping DISABLE = key("bracer_off", GLFW.GLFW_KEY_LEFT_BRACKET);
    private static final KeyMapping SUSPEND = key("suspend", GLFW.GLFW_KEY_LEFT_CONTROL);
    static ForgeConfigSpec.BooleanValue hud;
    private static ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> hidden;

    static boolean visible(String id) { return !hidden.get().contains(id); }

    static void toggle(String id) {
        if (id == null) {
            hud.set(!hud.get());
            hud.save();
        } else {
            var ids = new java.util.ArrayList<String>(hidden.get());
            if (!ids.remove(id)) ids.add(id);
            hidden.set(ids);
            hidden.save();
        }
    }
    private static boolean paused;
    private static net.minecraft.client.player.LocalPlayer lastPlayer;
    private static UUID active;
    private static final String LANG = "createdelightcore.bracer.";

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.createdelightcore." + name, InputConstants.Type.KEYSYM,
                code, "key.categories.createdelightcore");
    }

    public static void register(IEventBus bus) {
        var config = new ForgeConfigSpec.Builder();
        hud = config.comment("Show installed compasses / 显示护臂指南针").define("showCompassHud", true);
        hidden = config.defineListAllowEmpty("hiddenHudTools", java.util.List.<String>of(), value -> value instanceof String);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, config.build(), "createdelightcore-bracer-client.toml");
        bus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(MENU);
            event.register(DISABLE);
            event.register(SUSPEND);
        });
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                CuriosRendererRegistry.register(CDItems.TOOL_ABILITY_CHARM.get(), BracerRenderer::new)));
        MinecraftForge.EVENT_BUS.register(BracerClient.class);
        MinecraftForge.EVENT_BUS.register(BracerProjection.class);
    }

    static void send(BracerAction.Type type, UUID identity, String id) {
        CDNetwork.CHANNEL.sendToServer(new BracerAction(type, identity, id));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.player != lastPlayer) {
            lastPlayer = mc.player;
            paused = false;
            active = null;
        }
        if (mc.player == null) return;
        var stack = BracerEvents.equipped(mc.player);
        var data = Bracer.data(stack);
        UUID identity = data.hasUUID("Identity") ? data.getUUID("Identity") : null;
        updatePause(mc, identity);
        while (DISABLE.consumeClick()) {
            if (identity != null && mc.screen == null) {
                send(OFF, identity, "");
                mc.player.displayClientMessage(Component.translatable(LANG + "off"), true);
            }
        }
        while (MENU.consumeClick()) {
            if (identity != null && !paused && mc.screen == null && !Bracer.available(mc.level, stack).isEmpty())
                mc.setScreen(new BracerWheel(identity));
        }
    }

    private static void updatePause(Minecraft mc, UUID identity) {
        if (mc.player == null) return;
        boolean held = identity != null && mc.isWindowActive() && SUSPEND.isDown();
        if (paused && (!held || !active.equals(identity))) send(RESUME, active, "");
        if (held && (!paused || !identity.equals(active))) send(PAUSE, identity, "");
        BracerEvents.pause(mc.player, held);
        paused = held;
        active = identity;
    }

    @SubscribeEvent
    public static void useTool(InputEvent.InteractionKeyMappingTriggered event) {
        var mc = Minecraft.getInstance();
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || mc.player == null
                || paused || active == null || mc.hitResult == null) return;
        var stack = BracerEvents.equipped(mc.player);
        if (SearchCompass.use(mc.player, stack)) {
            event.setCanceled(true);
            event.setSwingHand(true);
            send(USE_COMPASS, active, Bracer.selected(stack));
            return;
        }
        if (mc.hitResult.getType() != HitResult.Type.MISS) return;
        if (!BracerWrenches.node(mc.player, stack).consumesAction()
                && !(HoneyBinding.inRealm(mc.level) && HoneyBinding.active(mc.player, stack))
                && !(Bracer.vanillaActive(mc.player, stack) && CompassItem.isLodestoneCompass(Bracer.tool(stack, Bracer.selected(stack))))) return;
        event.setCanceled(true);
        event.setSwingHand(true);
        send(USE_AIR, active, "");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void syncCtrl(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() || (event.getHand() == InteractionHand.MAIN_HAND && event.isUseItem()))
            updatePause(Minecraft.getInstance(), active);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(CDItems.TOOL_ABILITY_CHARM.get()))
            BracerTooltip.append(event.getItemStack(), event.getToolTip());
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !hud.get() || active == null) return;
        var stack = BracerEvents.equipped(mc.player);
        CompassHud.draw(event.getGuiGraphics(), mc, stack);
    }

    static ItemStack projectedTool() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || active == null || paused || SUSPEND.isDown())
            return ItemStack.EMPTY;
        var stack = BracerEvents.equipped(mc.player);
        if (mc.screen instanceof BracerWheel wheel && wheel.preview != null) return wheel.preview;
        String selected = Bracer.selected(stack);
        if (selected.isEmpty()) return ItemStack.EMPTY;
        if (selected.equals(Bracer.WRENCH)) return BracerWrenches.preview(mc.player, stack, mc.hitResult);
        return Bracer.available(mc.level, stack).stream()
                .filter(r -> r.selectable() && r.projection() && selected.equals(r.ability()))
                .findFirst().map(r -> Bracer.tool(stack, r.ability())).orElse(ItemStack.EMPTY);
    }

}
