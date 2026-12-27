package io.github.jasonsimpart.createdelightcore.content.bracer;

import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.registry.CDItems;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.nbt.NbtOps;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import top.theillusivec4.curios.api.*;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import java.util.*;

public final class BracerEvents {
    private static final Set<Player> paused = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public static void register(IEventBus bus) {
        bus.addListener(BracerEvents::setup);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(BracerEvents.class);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> BracerClient.register(bus));
    }

    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosApi.registerCurioPredicate(CreateDelightCore.id("bracer"),
                    result -> result.stack().is(CDItems.TOOL_ABILITY_CHARM.get()));
            CuriosApi.registerCurio(CDItems.TOOL_ABILITY_CHARM.get(), new ICurioItem() {
                @Override public boolean canEquip(SlotContext slot, ItemStack stack) {
                    return Bracer.SLOT.equals(slot.identifier()) && slot.index() == 0 && !slot.cosmetic();
                }

                @Override public void curioTick(SlotContext slot, ItemStack stack) {
                    if (!(slot.entity() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                            || !canEquip(slot, stack)) return;
                    var definition = Bracer.definitions(player.level()).stream()
                            .filter(t -> t.adapter().equals("vanilla")).findFirst().orElse(null);
                    if (definition == null) return;
                    ItemStack tool = Bracer.tool(stack, definition.ability());
                    if (!tool.is(Items.COMPASS) || !CompassItem.isLodestoneCompass(tool)) return;
                    ItemStack before = tool.copy();
                    tool.inventoryTick(player.level(), player, -1, false);
                    if (!ItemStack.matches(before, tool)) Bracer.install(stack, definition.ability(), tool);
                }
            });
        });
    }

    public static ItemStack equipped(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inv -> inv.findCurio(Bracer.SLOT, 0)).map(SlotResult::stack)
                .filter(s -> s.is(CDItems.TOOL_ABILITY_CHARM.get())).orElse(ItemStack.EMPTY);
    }

    static boolean isPaused(Player player) {
        return paused.contains(player);
    }

    public static void pause(Player player, boolean value) {
        if (value) paused.add(player);
        else paused.remove(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void wrench(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (event.getHand() != InteractionHand.MAIN_HAND
                || paused.contains(player) || event.getUseItem() == Event.Result.DENY
                || event.getUseBlock() == Event.Result.DENY
                || !level.mayInteract(player, event.getPos())) return;
        ItemStack stack = equipped(player);
        if (Bracer.WRENCH.equals(Bracer.selected(stack))) {
            InteractionResult result = BracerWrenches.block(event, stack);
            if (result != InteractionResult.PASS) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void bind(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (event.getHand() != InteractionHand.MAIN_HAND
                || paused.contains(player) || event.getUseItem() == Event.Result.DENY
                || event.getUseBlock() == Event.Result.DENY
                || !level.mayInteract(player, event.getPos())) return;
        ItemStack stack = equipped(player);
        if (HoneyBinding.active(player, stack)) {
            if (HoneyBinding.use(player, stack, event.getPos())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            }
            return;
        }
        if (!Bracer.vanillaActive(player, stack)) return;
        ItemStack tool = Bracer.tool(stack, Bracer.selected(stack));
        if (!tool.is(Items.COMPASS)) return;
        if (!level.getBlockState(event.getPos()).is(Blocks.LODESTONE)) {
            if (!CompassItem.isLodestoneCompass(tool)) return;
            if (!level.isClientSide) unbind(stack, tool);
        } else if (!level.isClientSide) {
            var tag = tool.getOrCreateTag();
            tag.put("LodestonePos", NbtUtils.writeBlockPos(event.getPos()));
            tag.put("LodestoneDimension", Level.RESOURCE_KEY_CODEC.encodeStart(NbtOps.INSTANCE, level.dimension()).result().orElseThrow());
            tag.putBoolean("LodestoneTracked", true);
            Bracer.install(stack, Bracer.selected(stack), tool);
            level.playSound(null, event.getPos(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1, 1);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    public static void useAir(ServerPlayer player, ItemStack stack) {
        if (paused.contains(player)
                || player.pick(player.getBlockReach(), 1, false).getType() != HitResult.Type.MISS) return;
        if (Bracer.WRENCH.equals(Bracer.selected(stack))) {
            BracerWrenches.node(player, stack);
            return;
        }
        if (HoneyBinding.active(player, stack)) {
            HoneyBinding.use(player, stack, null);
            return;
        }
        if (!Bracer.vanillaActive(player, stack)) return;
        ItemStack tool = Bracer.tool(stack, Bracer.selected(stack));
        if (!tool.is(Items.COMPASS) || !CompassItem.isLodestoneCompass(tool)) return;
        unbind(stack, tool);
    }

    private static void unbind(ItemStack stack, ItemStack tool) {
        tool.removeTagKey("LodestonePos");
        tool.removeTagKey("LodestoneDimension");
        tool.removeTagKey("LodestoneTracked");
        Bracer.install(stack, Bracer.selected(stack), tool);
    }
}
