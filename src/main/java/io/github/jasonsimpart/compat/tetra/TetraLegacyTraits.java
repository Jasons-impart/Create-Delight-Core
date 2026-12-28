package io.github.jasonsimpart.compat.tetra;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.entity.PhantomArrowEntity;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.ModularItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Port of the 20 legacy vvaddon Tetra traits under the createdelightcore namespace. */
public final class TetraLegacyTraits {
    private static final ItemEffect NIGHT_VISION_EFFECT = effect("nightvisioneffect");
    private static final ItemEffect HASTE_EFFECT = effect("hasteeffect");
    private static final ItemEffect SPEED_EFFECT = effect("speedeffect");
    private static final ItemEffect STRENGTH_EFFECT = effect("strengtheffect");
    private static final ItemEffect HOMOLOGY = effect("homology");
    private static final ItemEffect BLOODLOW = effect("bloodlow");
    private static final ItemEffect BLOODFULL = effect("bloodfull");
    private static final ItemEffect CERTUS_CHARGE = effect("certus_charge");
    private static final ItemEffect HEIGHT = effect("height");
    private static final ItemEffect SNIPER = effect("sniper");
    private static final ItemEffect COMBO = effect("combo");
    private static final ItemEffect HONOR = effect("honor");
    private static final ItemEffect EVIL = effect("evil");
    private static final ItemEffect HITAWAY = effect("hitaway");
    private static final ItemEffect EXP_I = effect("exp_i");
    private static final ItemEffect EXP_II = effect("exp_ii");
    private static final ItemEffect EXP_III = effect("exp_iii");
    private static final ItemEffect RUSH = effect("rush");
    private static final ItemEffect PHANTOM_RAIN = effect("phantom_rain");
    private static final ItemEffect PHANTOM_PURSUIT = effect("phantom_persuit");

    private static final ResourceLocation CHARGED_CERTUS_QUARTZ = ResourceLocation.fromNamespaceAndPath("ae2", "charged_certus_quartz_crystal");
    private static final ResourceLocation SHADOW_SILK = ResourceLocation.fromNamespaceAndPath("alexscavesup", "shadow_silk");
    private static final int HONOR_DURATION = 36000;
    private static final int EVIL_DURATION = 6000;
    private static final int MAX_AMPLIFIER = 4;
    private static final int HONOR_EVIL_DAMAGE = 100;

    private static final Map<UUID, Integer> COMBO_COUNTS = new HashMap<>();
    private static final Map<UUID, List<Pursuit>> PURSUITS = new HashMap<>();

    private TetraLegacyTraits() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, TetraLegacyTraits::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(TetraLegacyTraits::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(TetraLegacyTraits::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(TetraLegacyTraits::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TetraLegacyTraits::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(TetraLegacyTraits::onServerStopped);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity target = event.getEntity();
        if (!(event.getSource().getEntity() instanceof Player player)) {
            resetComboIfTracked(target);
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }
        DamageSource damageSource = event.getSource();
        float finalDamage = event.getAmount();
        boolean phantomTriggerBlocked = false;
        // Phantom arrow handling runs before the held-item check so an in-flight arrow keeps
        // its legacy damage/invulnerability behavior even if the shooter switches slots.
        if (damageSource.getDirectEntity() instanceof PhantomArrowEntity phantomArrow) {
            if (phantomArrow.getPhantomArrowImmu()) {
                target.invulnerableTime = 0;
            }
            finalDamage = phantomArrow.getPhantomArrowDamage();
            phantomTriggerBlocked = !phantomArrow.getPhantomArrowTrigger();
            event.setAmount(finalDamage);
        }
        ItemStack heldStack = player.getMainHandItem();
        if (heldStack.getItem() instanceof IModularItem item) {
            int hitawayLevel = item.getEffectLevel(heldStack, HITAWAY);
            if (hitawayLevel > 0) {
                applyHitAway(player, target);
            }

            if (!phantomTriggerBlocked && player.level() instanceof ServerLevel serverLevel) {
                int rainLevel = item.getEffectLevel(heldStack, PHANTOM_RAIN);
                int pursuitLevel = item.getEffectLevel(heldStack, PHANTOM_PURSUIT);
                if (rainLevel > 0 && pursuitLevel == 0) {
                    TetraPhantomArrows.spawnRain(serverLevel, player, target, 5.0F, 12);
                } else if (rainLevel == 0 && pursuitLevel > 0) {
                    addPursuit(player, target, 5, 1);
                } else if (rainLevel > 0 && pursuitLevel > 0) {
                    addPursuit(player, target, 3, 2);
                }
            }

            float bonus = computeDamageBonus(player, target, item, heldStack);
            finalDamage *= TetraTraitMath.finalDamageMultiplier(bonus);
            event.setAmount(finalDamage);
        }
        resetComboIfTracked(target);
    }

    private static float computeDamageBonus(Player player, Entity target, IModularItem item, ItemStack stack) {
        float bonus = 0.0F;
        // Legacy last-active-wins order: bloodlow, bloodfull, certus_charge, height, sniper, combo.
        if (item.getEffectLevel(stack, BLOODLOW) > 0) {
            bonus = TetraTraitMath.bloodLowBonus(player.getHealth(), player.getMaxHealth());
        }
        if (item.getEffectLevel(stack, BLOODFULL) > 0) {
            bonus = TetraTraitMath.bloodFullBonus(player.getHealth(), player.getMaxHealth());
        }
        if (item.getEffectLevel(stack, CERTUS_CHARGE) > 0) {
            bonus = consumeCertusCharge(player) ? TetraTraitMath.CERTUS_CHARGE_BONUS : 0.0F;
        }
        if (item.getEffectLevel(stack, HEIGHT) > 0) {
            bonus = TetraTraitMath.heightBonus(player.getY(), target.getY());
        }
        if (item.getEffectLevel(stack, SNIPER) > 0) {
            bonus = TetraTraitMath.sniperBonus(player.getPosition(1.0F).distanceTo(target.getPosition(1.0F)));
        }
        if (item.getEffectLevel(stack, COMBO) > 0) {
            bonus = nextComboBonus(player);
        }
        return bonus;
    }

    private static boolean consumeCertusCharge(Player player) {
        var charged = BuiltInRegistries.ITEM.getOptional(CHARGED_CERTUS_QUARTZ);
        if (charged.isEmpty()) {
            return false;
        }
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(charged.get())) {
                stack.shrink(1);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    private static float nextComboBonus(Player player) {
        UUID id = player.getUUID();
        int count = COMBO_COUNTS.getOrDefault(id, 0);
        float bonus = TetraTraitMath.comboBonus(count);
        COMBO_COUNTS.put(id, TetraTraitMath.nextComboCount(count));
        return bonus;
    }

    private static void resetComboIfTracked(Entity entity) {
        if (entity instanceof Player player && COMBO_COUNTS.containsKey(player.getUUID())) {
            COMBO_COUNTS.put(player.getUUID(), 0);
        }
    }

    private static void applyHitAway(Player player, Entity target) {
        Level level = target.level();
        var targeting = TargetingConditions.forCombat().ignoreLineOfSight().selector(entity -> true);
        List<Mob> nearby = level.getNearbyEntities(Mob.class, targeting, player, target.getBoundingBox().inflate(5.0));
        for (Mob mob : nearby) {
            double[] velocity = TetraTraitMath.hitawayVelocity(target.getX(), target.getZ(), mob.getX(), mob.getZ());
            mob.setDeltaMovement(velocity[0], velocity[1], velocity[2]);
        }
    }

    private static void addPursuit(Player player, Entity target, int rounds, int type) {
        List<Pursuit> list = PURSUITS.computeIfAbsent(player.getUUID(), ignored -> new ArrayList<>());
        for (Pursuit pursuit : list) {
            if (pursuit.target == target) {
                pursuit.rounds = rounds;
                pursuit.type = type;
                return;
            }
        }
        list.add(new Pursuit(target, rounds, type));
    }

    private static void dropTargetFromPursuits(Entity target) {
        if (PURSUITS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, List<Pursuit>>> iterator = PURSUITS.entrySet().iterator();
        while (iterator.hasNext()) {
            List<Pursuit> list = iterator.next().getValue();
            list.removeIf(pursuit -> pursuit.target == target);
            if (list.isEmpty()) {
                iterator.remove();
            }
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        Entity dead = event.getEntity();
        dropTargetFromPursuits(dead);
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack heldStack = player.getMainHandItem();
        if (!(heldStack.getItem() instanceof IModularItem item) || !(dead instanceof Mob mob)) {
            return;
        }
        int tier = 0;
        if (item.getEffectLevel(heldStack, EXP_I) > 0) {
            tier = 1;
        }
        if (item.getEffectLevel(heldStack, EXP_II) > 0) {
            tier = 2;
        }
        if (item.getEffectLevel(heldStack, EXP_III) > 0) {
            tier = 3;
        }
        if (tier == 0 || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int reward = mob.getExperienceReward(serverLevel, player);
        int bonus = TetraTraitMath.expBonus(reward, TetraTraitMath.expMultiplier(tier));
        if (bonus > 0) {
            player.giveExperiencePoints(bonus);
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack heldStack = player.getMainHandItem();
        if (!(heldStack.getItem() instanceof IModularItem item)) {
            return;
        }
        if (item.getEffectLevel(heldStack, RUSH) > 0 && player.level() instanceof ServerLevel serverLevel) {
            TetraRushTrait.execute(serverLevel, player, heldStack);
        }
        if (item.getEffectLevel(heldStack, HONOR) > 0) {
            applyHonorOrEvil(player, heldStack, MobEffects.HERO_OF_THE_VILLAGE, HONOR_DURATION);
        }
        if (item.getEffectLevel(heldStack, EVIL) > 0) {
            applyHonorOrEvil(player, heldStack, MobEffects.BAD_OMEN, EVIL_DURATION);
        }
    }

    private static void applyHonorOrEvil(Player player, ItemStack stack, Holder<MobEffect> effect, int durationTicks) {
        if (!(stack.getItem() instanceof ModularItem modular)) {
            return;
        }
        int damageLeft = modular.getMaxDamage(stack) - stack.getDamageValue();
        if (damageLeft < HONOR_EVIL_DAMAGE) {
            return;
        }
        MobEffectInstance existing = player.getEffect(effect);
        if (existing == null) {
            player.addEffect(new MobEffectInstance(effect, durationTicks, 0));
        } else {
            int nextAmplifier = TetraTraitMath.steppedEffectAmplifier(existing.getAmplifier(), MAX_AMPLIFIER);
            if (nextAmplifier < 0) {
                return;
            }
            player.addEffect(new MobEffectInstance(effect, existing.getDuration(), nextAmplifier));
        }
        modular.setDamage(stack, stack.getDamageValue() + HONOR_EVIL_DAMAGE);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            tickPursuits(serverLevel, player);
        }
        ItemStack heldStack = player.getMainHandItem();
        if (!(heldStack.getItem() instanceof IModularItem item)) {
            return;
        }
        if (item.getEffectLevel(heldStack, NIGHT_VISION_EFFECT) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0));
        }
        if (item.getEffectLevel(heldStack, HASTE_EFFECT) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 400, 0));
        }
        if (item.getEffectLevel(heldStack, SPEED_EFFECT) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
        }
        if (item.getEffectLevel(heldStack, STRENGTH_EFFECT) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
        }
        if (item.getEffectLevel(heldStack, HOMOLOGY) > 0) {
            applyHomology(player, heldStack);
        }
    }

    private static void tickPursuits(ServerLevel serverLevel, Player player) {
        UUID id = player.getUUID();
        List<Pursuit> list = PURSUITS.get(id);
        if (list == null || list.isEmpty()) {
            return;
        }
        Iterator<Pursuit> iterator = list.iterator();
        while (iterator.hasNext()) {
            Pursuit pursuit = iterator.next();
            if (pursuit.target == null || pursuit.target.isRemoved() || !pursuit.target.isAlive()) {
                iterator.remove();
                continue;
            }
            if (pursuit.type == 1) {
                TetraPhantomArrows.spawnPursuitRound(serverLevel, player, pursuit.target, 8.0F, 1);
            } else {
                TetraPhantomArrows.spawnCombined(serverLevel, player, pursuit.target, 4.0F, 8);
            }
            pursuit.rounds--;
            if (pursuit.rounds <= 0) {
                iterator.remove();
            }
        }
        if (list.isEmpty()) {
            PURSUITS.remove(id);
        }
    }

    private static void applyHomology(Player player, ItemStack heldStack) {
        if (!(heldStack.getItem() instanceof ModularItem modular)) {
            return;
        }
        var silk = BuiltInRegistries.ITEM.getOptional(SHADOW_SILK);
        if (silk.isEmpty()) {
            return;
        }
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(silk.get())) {
                int repair = TetraTraitMath.homologyRepair(stack.getCount());
                int damage = heldStack.getDamageValue();
                if (repair > 0 && damage > 0) {
                    modular.setDamage(heldStack, Math.max(0, damage - repair));
                }
                return;
            }
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        COMBO_COUNTS.remove(id);
        PURSUITS.remove(id);
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        COMBO_COUNTS.clear();
        PURSUITS.clear();
    }

    private static ItemEffect effect(String name) {
        return ItemEffect.get(CreateDelightCore.MODID + ":" + name);
    }

    private static final class Pursuit {
        private final Entity target;
        private int rounds;
        private int type;

        private Pursuit(Entity target, int rounds, int type) {
            this.target = target;
            this.rounds = rounds;
            this.type = type;
        }
    }
}
