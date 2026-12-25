package io.github.jasonsimpart.compat.mbd2;

import com.lowdragmc.mbd2.common.machine.MBDMachine;
import com.lowdragmc.mbd2.common.machine.definition.config.event.MachinePlacedEvent;
import com.lowdragmc.mbd2.common.machine.definition.config.event.MachineTickEvent;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import io.github.jasonsimpart.util.ModIds;

final class MbdSellBin {
    private static final SettlementAggregator<Component> PENDING = new SettlementAggregator<>();
    private MbdSellBin() {}
    static void register() {
        NeoForge.EVENT_BUS.addListener(MbdSellBin::placed);
        NeoForge.EVENT_BUS.addListener(MbdSellBin::tick);
        NeoForge.EVENT_BUS.addListener(MbdSellBin::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(MbdSellBin::onServerStopped);
    }
    private static void placed(MachinePlacedEvent event) {
        if (MbdSmallProcessing.is(event.machine, "sell_bin") && event.player instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            event.machine.getCustomData().putUUID("owner", player.getUUID());
            event.machine.getHolder().setChanged();
        }
    }
    private static void tick(MachineTickEvent event) {
        var machine = event.machine;
        if (!MbdSmallProcessing.is(machine, "sell_bin") || machine.getLevel().isClientSide
                || machine.getLevel().getDayTime() % 24000 < 20 || machine.getLevel().getGameTime() % 20 != 0
                || !machine.getCustomData().hasUUID("owner")) return;
        long day = machine.getLevel().getDayTime() / 24000;
        if (machine.getCustomData().contains("soldDay") && machine.getCustomData().getLong("soldDay") == day) return;
        var player = machine.getLevel().getServer().getPlayerList().getPlayer(machine.getCustomData().getUUID("owner"));
        if (player != null) {
            if (sell(machine, player)) {
                machine.getCustomData().putLong("soldDay", day);
                machine.getHolder().setChanged();
            }
        }
    }
    static boolean sell(MBDMachine machine, ServerPlayer player) {
        var handler = MoneyAPI.getApi().GetPlayersMoneyHandler(player);
        return sell(machine, player, handler::insertMoney);
    }
    static boolean sell(MBDMachine machine, ServerPlayer player,
            java.util.function.BiFunction<io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue, Boolean,
                    io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue> deposit) {
        if (!(machine.getTraitByName("item_slot") instanceof com.lowdragmc.mbd2.common.trait.item.ItemSlotCapabilityTrait trait)) return false;
        // External access is deliberately input-only; settlement owns the internal storage.
        var inventory = trait.storage;
        var slots = new ArrayList<Integer>();
        var receipt = new ArrayList<Component>();
        double amount = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            var stack = inventory.getStackInSlot(slot);
            double price = MbdFoodEconomy.price(stack) * stack.getCount();
            // The old script paid <=1-value stacks without consuming them. Keep those unsold.
            if (!Double.isFinite(price) || price <= 1) continue;
            if (inventory.extractItem(slot, stack.getCount(), true).getCount() != stack.getCount()) continue;
            slots.add(slot);
            amount += price;
            String stars = "";
            if (net.neoforged.fml.ModList.get().isLoaded(ModIds.QUALITY_FOOD)) {
                var quality = io.github.jasonsimpart.compat.qualityfood.QualityFoodCompat.getQualityData(stack);
                if (quality != null && quality.level() > 0) stars = " " + "★".repeat(Math.min(quality.level(), 3));
            }
            receipt.add(stack.getHoverName().copy().append(stars).append(" ×" + stack.getCount() + " ").append(MbdFoodEconomy.text(MbdFoodEconomy.money(price))));
        }
        long paidValue = (long) Math.max(0, amount);
        var money = MbdFoodEconomy.money(paidValue);
        if (slots.isEmpty()) return true;
        if (paidValue <= 0 || money.isEmpty() || MbdFoodEconomy.coins(money).isEmpty()) return false;
        if (!deposit.apply(money, true).isEmpty()) return false;
        // This inventory belongs to the machine; no asynchronous inventory mutation occurs in a server tick.
        for (int slot : slots) inventory.extractItem(slot, inventory.getStackInSlot(slot).getCount(), false);
        var remainder = deposit.apply(money, false);
        for (var coin : MbdFoodEconomy.coins(remainder)) if (!player.getInventory().add(coin)) player.drop(coin, false);
        machine.getHolder().setChanged();
        PENDING.record(player.getUUID(), paidValue, receipt);
        return true;
    }
    private static void onServerTickPost(ServerTickEvent.Post event) { flush(event.getServer()); }
    private static void onServerStopped(ServerStoppedEvent event) { clearPending(); }
    static void clearPending() { PENDING.clear(); }
    static void flush(MinecraftServer server) {
        var batch = PENDING.drain();
        if (batch.isEmpty()) return;
        for (var entry : batch.entrySet()) {
            var player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.connection == null) continue;
            sendSummary(player, entry.getValue());
        }
    }
    private static void sendSummary(ServerPlayer player, SettlementEntry<Component> summary) {
        if (summary.totalValue() <= 0) return;
        var totalMoney = MbdFoodEconomy.money(summary.totalValue());
        if (totalMoney.isEmpty()) return;
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.createdelight.sell_bin_hint").withStyle(ChatFormatting.GOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(MbdFoodEconomy.text(totalMoney)));
        player.sendSystemMessage(Component.translatable("message.createdelightcore.sell_bin_receipt").withStyle(ChatFormatting.GOLD));
        summary.lines().forEach(player::sendSystemMessage);
        player.sendSystemMessage(Component.translatable("message.createdelight.sell_bin_total", MbdFoodEconomy.text(totalMoney)));
        BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.parse("iceandfire:gold_pile_step")).ifPresent(value -> player.playNotifySound(value, SoundSource.BLOCKS, 1, 1));
    }
    record SettlementEntry<T>(long totalValue, List<T> lines) {}
    private static final class MutableSummary<T> {
        long totalValue;
        final List<T> lines = new ArrayList<>();
    }
    static final class SettlementAggregator<T> {
        private final Map<UUID, MutableSummary<T>> pending = new LinkedHashMap<>();
        void record(UUID playerId, long value, List<T> lines) {
            if (playerId == null || value <= 0) return;
            var acc = pending.computeIfAbsent(playerId, ignored -> new MutableSummary<>());
            acc.totalValue = Long.MAX_VALUE - acc.totalValue < value ? Long.MAX_VALUE : acc.totalValue + value;
            if (lines != null && !lines.isEmpty()) acc.lines.addAll(lines);
        }
        Map<UUID, SettlementEntry<T>> drain() {
            if (pending.isEmpty()) return Map.of();
            var snapshot = new LinkedHashMap<UUID, SettlementEntry<T>>();
            for (var entry : pending.entrySet()) {
                var acc = entry.getValue();
                snapshot.put(entry.getKey(), new SettlementEntry<>(acc.totalValue, List.copyOf(acc.lines)));
            }
            pending.clear();
            return snapshot;
        }
        void clear() { pending.clear(); }
        boolean isEmpty() { return pending.isEmpty(); }
    }
}
