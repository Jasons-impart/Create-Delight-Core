package io.github.jasonsimpart.compat.tetra;

import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

/** Core Tetra effects: charge, forstall, life_drain and fiber_proliferation. */
public final class TetraCoreEffects {
    public static final String FORSTALL_COUNTDOWN_KEY = "tetra_effect_forstall_countdown";
    public static final ResourceLocation LIFE_FIBER = ResourceLocation.fromNamespaceAndPath("art_of_forging", "life_fiber");
    private static final ItemEffect CHARGE = TetraChargeCapability.CHARGE;
    private static final ItemEffect FORSTALL = effect("forstall");
    private static final ItemEffect LIFE_DRAIN = effect("life_drain");
    private static final ItemEffect FIBER_PROLIFERATION = effect("fiber_proliferation");

    private TetraCoreEffects() {
    }

    public static void register() {
        // Legacy forge_event.js order: forstall before overwhelm/frozen/dragon restraint; life_drain before charge.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, TetraCoreEffects::onForstallDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, TetraCoreEffects::onLifeDrainAndChargeDamage);
        NeoForge.EVENT_BUS.addListener(TetraCoreEffects::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TetraCoreEffects::onLivingDrops);
    }

    private static void onForstallDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IModularItem item)) {
            return;
        }

        int forstallLevel = item.getEffectLevel(stack, FORSTALL);
        if (forstallLevel > 0) {
            CompoundTag persistent = player.getPersistentData();
            int countdown = persistent.getInt(FORSTALL_COUNTDOWN_KEY);
            event.setAmount(event.getAmount() * TetraCoreEffectMath.forstallMultiplier(forstallLevel, countdown));
            persistent.putInt(FORSTALL_COUNTDOWN_KEY, TetraCoreEffectMath.forstallResetTicks(item.getEffectEfficiency(stack, FORSTALL)));
        }
    }

    private static void onLifeDrainAndChargeDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IModularItem item)) {
            return;
        }
        int drainLevel = item.getEffectLevel(stack, LIFE_DRAIN);
        if (drainLevel > 0) {
            float heal = TetraCoreEffectMath.lifeDrainHeal(drainLevel, event.getAmount());
            if (heal > 0.0F) {
                player.heal(heal);
            }
        }
        int chargeLevel = item.getEffectLevel(stack, CHARGE);
        if (chargeLevel > 0) {
            float efficiency = item.getEffectEfficiency(stack, CHARGE);
            int energy = readEnergy(stack);
            int bonus = TetraCoreEffectMath.chargeFlatDamage(energy, efficiency, chargeLevel);
            if (bonus > 0) {
                setEnergy(stack, TetraCoreEffectMath.chargeEnergyAfter(energy, efficiency));
                event.setAmount(event.getAmount() + bonus);
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IModularItem item) || item.getEffectLevel(stack, FORSTALL) <= 0) {
            return;
        }
        CompoundTag persistent = player.getPersistentData();
        int countdown = persistent.getInt(FORSTALL_COUNTDOWN_KEY);
        if (countdown <= 0) {
            return;
        }
        persistent.putInt(FORSTALL_COUNTDOWN_KEY, TetraCoreEffectMath.forstallNextCountdown(countdown));
        if (TetraCoreEffectMath.forstallPlaysSound(countdown)) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Villager)) {
            return;
        }
        if (!event.getEntity().level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IModularItem item)) {
            return;
        }
        int level = item.getEffectLevel(stack, FIBER_PROLIFERATION);
        if (level <= 0) {
            return;
        }
        float efficiency = item.getEffectEfficiency(stack, FIBER_PROLIFERATION);
        int count = TetraCoreEffectMath.fiberProliferationCount(level, efficiency, player.getRandom().nextDouble());
        if (count <= 0) {
            return;
        }
        BuiltInRegistries.ITEM.getOptional(LIFE_FIBER).ifPresent(drop -> {
            var entity = event.getEntity();
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), new ItemStack(drop, count)));
        });
    }

    private static int readEnergy(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : TetraChargeMath.getEnergy(data.getUnsafe());
    }

    private static void setEnergy(ItemStack stack, int energy) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TetraChargeMath.ENERGY_KEY, energy));
    }

    private static ItemEffect effect(String name) {
        return ItemEffect.get(CreateDelightCore.MODID + ":" + name);
    }
}
