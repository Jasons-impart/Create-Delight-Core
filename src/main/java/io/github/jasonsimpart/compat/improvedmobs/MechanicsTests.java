package io.github.jasonsimpart.compat.improvedmobs;

import com.mojang.authlib.GameProfile;
import io.github.flemmli97.improvedmobs.neoforge.AttachmentsRegister;
import io.github.flemmli97.improvedmobs.common.registry.ImprovedMobsAttachments;
import io.github.jasonsimpart.compat.lightmanscurrency.MobCurrencyDrops;
import io.github.jasonsimpart.compat.lightmanscurrency.TraderWhitelist;
import io.github.jasonsimpart.compat.tetra.TetraExtraDropsCompat;
import io.github.lightman314.lightmanscurrency.common.data.types.TraderDataCache;
import io.github.lightman314.lightmanscurrency.common.traders.item.ItemTraderData;
import io.github.lightman314.lightmanscurrency.common.traders.rules.types.PlayerListing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@PrefixGameTestTemplate(false)
public final class MechanicsTests {
    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void deathAndRespawn(GameTestHelper helper) {
        double[] input = {0, 10, 50, 100, 150, 200, 250, 500};
        int[] loss = {0, 0, 15, 25, 30, 30, 25, 50};
        for (int i = 0; i < input.length; i++) helper.assertTrue(DifficultyRules.deathPenalty(input[i]) == loss[i], "0488 death curve at " + input[i]);
        var player = player(helper);
        try {
            ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setDifficultyLevel(150);
            var canceled = new LivingDeathEvent(player, player.damageSources().generic());
            canceled.setCanceled(true);
            NeoForge.EVENT_BUS.post(canceled);
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 150, "Canceled deaths keep difficulty");
            player.getPersistentData().putBoolean("disableRankChange", true);
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(player, player.damageSources().generic()));
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 150, "Opt-out survives death handler");
            player.getPersistentData().putBoolean("disableRankChange", false);
            ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setPaused(true);
            player.die(player.damageSources().generic());
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 120, "Actual death deducts exactly 30");
            player = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 120, "Difficulty survives actual respawn");
            helper.assertTrue(ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).paused(), "Respawn preserves difficulty pause state");
            ImprovedMobsCompat.changeDifficulty(player, -1000);
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 0, "Difficulty clamps to zero");
            ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setDifficultyLevel(250);
            player.getPersistentData().putBoolean("disableRankChange", true);
            player.die(player.damageSources().generic());
            player = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 250
                    && player.getPersistentData().getBoolean("disableRankChange"), "Opt-out survives actual death and respawn");
        } finally { player.server.getPlayerList().remove(player); }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void nativeCommandKillAndLegacyMigration(GameTestHelper helper) throws Exception {
        var player = player(helper);
        var previousType = io.github.flemmli97.improvedmobs.common.config.Config.CommonConfig.difficultyType;
        try {
            io.github.flemmli97.improvedmobs.common.config.Config.CommonConfig.difficultyType =
                    io.github.flemmli97.improvedmobs.common.config.Config.DifficultyType.PLAYERMEAN;
            player = player.server.getPlayerList().respawn(player, true, Entity.RemovalReason.DISCARDED);
            var commands = player.server.getCommands().getDispatcher();
            commands.execute("improvedmobs difficulty player @a[name=mechanics-test,limit=1] set 114514", player.createCommandSourceStack().withPermission(2));
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 114514, "Core reads the native command's attachment");
            // Reproduce old Core's stale zero alongside the native command's current value.
            player.getData(AttachmentsRegister.PLAYER_DIFFICULTY).setDifficultyLevel(0);
            commands.execute("kill @s", player.createCommandSourceStack().withPermission(2));
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 103064, "Native kill deducts 11450");
            player = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 103064, "Native command value survives real respawn");
            // A reconnect/dimension join must not re-import an old shadow value either.
            player.getData(AttachmentsRegister.PLAYER_DIFFICULTY).setDifficultyLevel(0);
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(player, helper.getLevel()));
            helper.assertTrue(ImprovedMobsCompat.difficulty(player) == 103064
                    && !player.hasData(AttachmentsRegister.PLAYER_DIFFICULTY), "Active value wins over legacy on join");
            var packet = io.github.flemmli97.improvedmobs.common.network.PacketHandler.createDifficultyPacket(
                    io.github.flemmli97.improvedmobs.common.difficulty.DifficultyData.get(player.server), player);
            helper.assertTrue(packet.difficulty() == 103064, "Native HUD packet agrees with server storage");
            var saved = player.saveWithoutId(new CompoundTag());
            var restored = player(helper);
            restored.load(saved);
            helper.assertTrue(ImprovedMobsCompat.difficulty(restored) == 103064, "Current difficulty survives NBT save/load");
            // Preserve valid old-version saves which have only the legacy attachment.
            var legacyOnly = player(helper);
            legacyOnly.getData(AttachmentsRegister.PLAYER_DIFFICULTY).setDifficultyLevel(75);
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.EntityJoinLevelEvent(legacyOnly, helper.getLevel()));
            helper.assertTrue(ImprovedMobsCompat.difficulty(legacyOnly) == 75
                    && !legacyOnly.hasData(AttachmentsRegister.PLAYER_DIFFICULTY), "Legacy-only saves migrate once");
        } finally {
            io.github.flemmli97.improvedmobs.common.config.Config.CommonConfig.difficultyType = previousType;
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void currencyEligibility(GameTestHelper helper) {
        helper.assertTrue(MobCurrencyDrops.value(20, 4.5, 0, 0, 0) == 0, "Fractional copper truncates");
        helper.assertTrue(MobCurrencyDrops.value(80, 9, 6, 1, 0) == 4, "Attributes determine payout");
        helper.assertTrue(MobCurrencyDrops.value(80, 9, 6, 1, 100) == 8, "Greed applies before truncation");
        var player = player(helper);
        try {
            var zombie = new Zombie(helper.getLevel());
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
            zombie.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(9);
            zombie.getAttribute(Attributes.ARMOR).setBaseValue(6);
            zombie.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(1);
            var drops = drops(zombie, player);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 4
                    && BuiltInRegistries.ITEM.getKey(drops.getFirst().getItem().getItem()).toString().equals("lightmanscurrency:coin_copper"), "Real player receives four copper");
            helper.assertTrue(drops(zombie, FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-fake"))).isEmpty(), "Fake players earn no coins");
            helper.assertTrue(drops(new Cow(net.minecraft.world.entity.EntityType.COW, helper.getLevel()), player).isEmpty(), "Passive mobs earn no coins");
            zombie.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(BlockPos.ZERO), MobSpawnType.SPAWNER, null);
            helper.assertTrue(drops(zombie, player).isEmpty(), "Spawner mobs earn no coins");
        } finally { player.server.getPlayerList().remove(player); }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void disabledMobLootPreventsCoinsOnDeath(GameTestHelper helper) {
        var player = player(helper);
        var rule = helper.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT);
        boolean previous = rule.get();
        try {
            rule.set(false, helper.getLevel().getServer());
            var zombie = helper.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4, 2, 4));
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
            zombie.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(9);
            zombie.getAttribute(Attributes.ARMOR).setBaseValue(6);
            zombie.hurt(player.damageSources().playerAttack(player), 1000);
            helper.assertTrue(zombie.isDeadOrDying(), "Exercise a real eligible mob death");
            var loot = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(4, 2, 4))).inflate(2));
            helper.assertTrue(loot.isEmpty(), "Disabled mob loot must produce neither vanilla drops nor currency");
            ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setDifficultyLevel(200);
            var cockatrice = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("iceandfire:cockatrice")).create(helper.getLevel());
            for (int attempt = 0; attempt < 100; attempt++)
                helper.assertTrue(drops(cockatrice, player).isEmpty(), "Difficulty-gated bonus loot must also honor doMobLoot");
        } finally {
            rule.set(previous, helper.getLevel().getServer());
            player.server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void difficultyLootThresholds(GameTestHelper helper) {
        var player = player(helper);
        try {
            helper.assertTrue(DifficultyLootRules.RULES.size() == 7, "All Ice and Fire and Art of Forging rules are present");
            for (var rule : DifficultyLootRules.RULES) {
                var entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(rule.entity());
                helper.assertTrue(entityType.isPresent(), "Source entity exists: " + rule.entity());
                if (entityType.isEmpty()) continue;
                var mob = (LivingEntity) entityType.get().create(helper.getLevel());
                helper.assertTrue(mob != null, "Source entity can be created: " + rule.entity());
                if (mob == null) continue;
                if (BuiltInRegistries.ITEM.getOptional(rule.item()).isEmpty()) {
                    helper.assertTrue(rule.item().getNamespace().equals("art_of_forging"),
                            "Missing test item is an optional AoF drop: " + rule.item());
                    continue;
                }
                String item = rule.item().toString();
                ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setDifficultyLevel(rule.difficulty() - 1);
                for (int i = 0; i < 100; i++) helper.assertTrue(drops(mob, player).stream().noneMatch(d -> BuiltInRegistries.ITEM.getKey(d.getItem().getItem()).toString().equals(item)), "No difficulty loot below threshold");
                ImprovedMobsAttachments.PLAYER_DIFFICULTY.get().get(player).setDifficultyLevel(rule.difficulty());
                mob.getRandom().setSeed(12345);
                int count = 0;
                for (int i = 0; i < 1000; i++) count += (int) drops(mob, player).stream().filter(d -> BuiltInRegistries.ITEM.getKey(d.getItem().getItem()).toString().equals(item)).count();
                helper.assertTrue(Math.abs(count - 1000 * rule.chance()) < 50, "Seeded drop chance for " + rule.entity() + ": " + count);
            }
            // Every matching full-ID rule is evaluated; never stop at findFirst and never match by path only.
            var cow = new Cow(net.minecraft.world.entity.EntityType.COW, helper.getLevel());
            var customRules = List.of(
                    new DifficultyLootRules.Rule(ResourceLocation.parse("minecraft:cow"), ResourceLocation.parse("minecraft:iron_ingot"), 100, 1.0),
                    new DifficultyLootRules.Rule(ResourceLocation.parse("minecraft:cow"), ResourceLocation.parse("minecraft:gold_ingot"), 100, 1.0),
                    new DifficultyLootRules.Rule(ResourceLocation.parse("iceandfire:cow"), ResourceLocation.parse("minecraft:diamond"), 0, 1.0));
            var customDrops = new ArrayList<ItemEntity>();
            ImprovedMobsCompat.applyRules(new LivingDropsEvent(cow, player.damageSources().playerAttack(player), customDrops, true), 100, customRules);
            var droppedIds = customDrops.stream().map(d -> BuiltInRegistries.ITEM.getKey(d.getItem().getItem()).toString()).toList();
            helper.assertTrue(droppedIds.size() == 2 && droppedIds.contains("minecraft:iron_ingot")
                    && droppedIds.contains("minecraft:gold_ingot"), "All matching full-ID rules drop; findFirst is not used");
            helper.assertTrue(!droppedIds.contains("minecraft:diamond"), "Entity matching uses the full ResourceLocation, not just the path");
        } finally { player.server.getPlayerList().remove(player); }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void whitelistIsolation(GameTestHelper helper) {
        var player = player(helper);
        try {
            var trader = new ItemTraderData(3, helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
            for (int i = 0; i < 3; i++) {
                trader.getTrade(i).setItem(new ItemStack(i == 1 ? Items.GOLD_INGOT : Items.IRON_INGOT), 0);
                trader.getTrade(i).setRules(List.of(PlayerListing.TYPE.createNew()));
            }
            var blacklist = (PlayerListing) trader.getTrade(2).getRules().getFirst();
            var tag = new CompoundTag(); tag.putBoolean("WhitelistMode", false);
            blacklist.loadPersistentData(tag, helper.getLevel().registryAccess());
            helper.assertTrue(TraderWhitelist.unlock(player, trader, Items.IRON_INGOT) == 1, "Only matching whitelist changes");
            helper.assertTrue(TraderWhitelist.unlock(player, trader, Items.IRON_INGOT) == 0, "Repeated unlock is idempotent");
            helper.assertTrue(((PlayerListing) trader.getTrade(1).getRules().getFirst()).getPlayerList().isEmpty(), "Other products stay locked");
            var whitelist = (PlayerListing) trader.getTrade(0).getRules().getFirst();
            helper.assertTrue(whitelist.isWhitelistMode() && whitelist.getPlayerList().size() == 1
                            && whitelist.getPlayerList().getFirst().is(player),
                    "Matching whitelist rule unlocks the player reference");
            helper.assertTrue(blacklist.isBlacklistMode() && blacklist.getPlayerList().isEmpty(), "Blacklist remains unchanged");
            helper.assertTrue(TraderWhitelist.unlock(player, null, Items.IRON_INGOT) == 0, "Missing trader is harmless");
            helper.assertTrue(TraderDataCache.TYPE.get(false).getTrader("mechanics_missing_trader") == null, "Unknown persistent trader ID resolves to null");
            helper.assertTrue(TraderWhitelist.unlockById(player, "mechanics_missing_trader", Items.IRON_INGOT) == -1, "Unknown persistent trader ID reports missing");
            var knownTraders = Map.of("mechanics_known_trader", trader);
            int[] reloads = {0};
            Runnable reload = () -> reloads[0]++;
            helper.assertTrue(TraderWhitelist.unlockById(player, "mechanics_known_trader", Items.GOLD_INGOT,
                    knownTraders::get, reload) == 1, "Known persistent trader ID unlocks its matching item");
            var goldWhitelist = (PlayerListing) trader.getTrade(1).getRules().getFirst();
            helper.assertTrue(goldWhitelist.isWhitelistMode() && goldWhitelist.getPlayerList().size() == 1
                            && goldWhitelist.getPlayerList().getFirst().is(player),
                    "Persistent ID unlock adds the player to the target item whitelist rule");
            helper.assertTrue(reloads[0] == 1, "Successful persistent ID unlock reloads persistent traders once");
            helper.assertTrue(whitelist.getPlayerList().size() == 1, "Persistent ID unlock leaves other item rules untouched");
            helper.assertTrue(TraderWhitelist.unlockById(player, "mechanics_known_trader", Items.GOLD_INGOT,
                    knownTraders::get, reload) == 0, "Repeated persistent ID unlock is idempotent");
            helper.assertTrue(reloads[0] == 1, "Idempotent persistent ID unlock does not reload persistent traders");
            helper.assertTrue(TraderWhitelist.unlockById(player, "mechanics_other_trader", Items.GOLD_INGOT,
                    knownTraders::get, reload) == -1, "Injected lookup returns missing for unknown persistent trader ID");
            helper.assertTrue(reloads[0] == 1, "Missing persistent trader ID does not reload persistent traders");
            var traderCommand = player.server.getCommands().getDispatcher().getRoot().getChild("createdelightcore").getChild("trader");
            var unlockId = traderCommand == null ? null : traderCommand.getChild("unlock-id");
            helper.assertTrue(unlockId != null && unlockId.getChild("player") != null
                            && unlockId.getChild("player").getChild("persistentId") != null
                            && unlockId.getChild("player").getChild("persistentId").getChild("item") != null,
                    "Persistent string-ID unlock subcommand is registered with player, ID, and item arguments");
        } finally { player.server.getPlayerList().remove(player); }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void tetraExtraDropTables(GameTestHelper helper) {
        var expectedBeheading = Map.ofEntries(
                Map.entry("iceandfire:hippogryph", "iceandfire:hippogryph_skull"),
                Map.entry("iceandfire:cockatrice", "iceandfire:cockatrice_skull"),
                Map.entry("iceandfire:cyclops", "iceandfire:cyclops_skull"),
                Map.entry("iceandfire:stymphalian_bird", "iceandfire:stymphalian_skull"),
                Map.entry("iceandfire:troll", "iceandfire:troll_skull"),
                Map.entry("iceandfire:amphithere", "iceandfire:amphithere_skull"),
                Map.entry("iceandfire:sea_serpent", "iceandfire:seaserpent_skull"),
                Map.entry("iceandfire:hydra", "iceandfire:hydra_skull"),
                Map.entry("minecraft:enderman", "supplementaries:enderman_head"),
                Map.entry("neapolitan:chimpanzee", "neapolitan:chimpanzee_head"));
        var expectedNanoFused = Map.ofEntries(
                Map.entry("alexscavesup:teletor", "art_of_forging:nano_insectoid"),
                Map.entry("alexscavesup:magnetron", "art_of_forging:nano_insectoid"),
                Map.entry("alexscavesup:boundroid", "art_of_forging:nano_insectoid"),
                Map.entry("alexscavesup:ferrouslime", "art_of_forging:nano_insectoid"),
                Map.entry("alexscavesup:notor", "art_of_forging:nano_insectoid"),
                Map.entry("minecraft:wither_skeleton", "art_of_forging:shards_of_malice"),
                Map.entry("iceandfire:dread_beast", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_ghoul", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_horse", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_knight", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_lich", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_lich_skull", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_scuttler", "createdelightcore:dread_heart"),
                Map.entry("iceandfire:dread_thrall", "createdelightcore:dread_heart"));

        helper.assertTrue(TetraExtraDropsCompat.BEHEADING_DROPS.size() == 10, "Exactly 10 extra beheading drops");
        var beheading = new java.util.LinkedHashMap<String, String>();
        for (var rule : TetraExtraDropsCompat.BEHEADING_DROPS) {
            helper.assertTrue(beheading.put(rule.entity().toString(), rule.item().toString()) == null,
                    "Unique beheading entity: " + rule.entity());
        }
        helper.assertTrue(beheading.equals(expectedBeheading), "Beheading extras match the legacy mapping");

        helper.assertTrue(TetraExtraDropsCompat.NANO_FUSED_DROPS.size() == 14, "Exactly 14 extra nano_fused drops");
        var nanoFused = new java.util.LinkedHashMap<String, String>();
        for (var rule : TetraExtraDropsCompat.NANO_FUSED_DROPS) {
            helper.assertTrue(nanoFused.put(rule.entity().toString(), rule.item().toString()) == null,
                    "Unique nano_fused entity: " + rule.entity());
        }
        helper.assertTrue(nanoFused.equals(expectedNanoFused), "Nano_fused extras match the legacy mapping");

        var nativeBeheading = Set.of("minecraft:zombie", "minecraft:creeper", "minecraft:skeleton",
                "minecraft:wither_skeleton", "minecraft:wither", "minecraft:ender_dragon", "minecraft:player");
        helper.assertTrue(TetraExtraDropsCompat.BEHEADING_DROPS.stream()
                .noneMatch(rule -> nativeBeheading.contains(rule.entity().toString())),
                "Extra beheading drops do not overlap AoF native drop keys");
        var nativeNanoFused = Set.of("minecraft:creeper", "minecraft:enderman", "minecraft:warden", "minecraft:wither");
        helper.assertTrue(TetraExtraDropsCompat.NANO_FUSED_DROPS.stream()
                .noneMatch(rule -> nativeNanoFused.contains(rule.entity().toString())),
                "Extra nano_fused drops do not overlap AoF native drop keys");
        helper.assertTrue(TetraExtraDropsCompat.BEHEADING_DROPS.stream()
                .noneMatch(rule -> expectedNanoFused.containsKey(rule.entity().toString())),
                "Beheading and nano_fused extra entity tables stay disjoint");

        var hydraLookup = TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.BEHEADING_DROPS, ResourceLocation.parse("iceandfire:hydra"));
        helper.assertTrue(hydraLookup.size() == 1 && hydraLookup.getFirst().item().toString().equals("iceandfire:hydra_skull"),
                "Beheading lookup resolves hydra to its skull");
        var endermanLookup = TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.BEHEADING_DROPS, ResourceLocation.parse("minecraft:enderman"));
        helper.assertTrue(endermanLookup.size() == 1 && endermanLookup.getFirst().item().toString().equals("supplementaries:enderman_head"),
                "Beheading lookup resolves enderman to its head");
        var dreadLookup = TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.NANO_FUSED_DROPS, ResourceLocation.parse("iceandfire:dread_lich"));
        helper.assertTrue(dreadLookup.size() == 1 && dreadLookup.getFirst().item().toString().equals("createdelightcore:dread_heart"),
                "Nano_fused lookup resolves dread lich to its heart");
        var witherLookup = TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.NANO_FUSED_DROPS, ResourceLocation.parse("minecraft:wither_skeleton"));
        helper.assertTrue(witherLookup.size() == 1 && witherLookup.getFirst().item().toString().equals("art_of_forging:shards_of_malice"),
                "Nano_fused lookup resolves wither skeleton to shards of malice");
        helper.assertTrue(TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.BEHEADING_DROPS, ResourceLocation.parse("minecraft:zombie")).isEmpty()
                        && TetraExtraDropsCompat.lookup(TetraExtraDropsCompat.NANO_FUSED_DROPS, ResourceLocation.parse("minecraft:zombie")).isEmpty(),
                "Unmapped entity ID resolves to no extra drop rules");
        helper.assertTrue(TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.BEHEADING_DROPS,
                ResourceLocation.parse("iceandfire:hydra"), 0, () -> 0.0).isEmpty(),
                "Level 0 adds no extra drop");
        var hydraDrop = TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.BEHEADING_DROPS,
                ResourceLocation.parse("iceandfire:hydra"), 100, () -> 0.0);
        helper.assertTrue(hydraDrop.size() == 1 && hydraDrop.getFirst().item().toString().equals("iceandfire:hydra_skull"),
                "Passing beheading roll selects the exact expected item");
        var dreadDrop = TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.NANO_FUSED_DROPS,
                ResourceLocation.parse("iceandfire:dread_lich"), 50, () -> 0.49);
        helper.assertTrue(dreadDrop.size() == 1 && dreadDrop.getFirst().item().toString().equals("createdelightcore:dread_heart"),
                "Passing nano_fused roll selects the exact expected item");
        helper.assertTrue(TetraExtraDropsCompat.selectDrops(TetraExtraDropsCompat.NANO_FUSED_DROPS,
                ResourceLocation.parse("iceandfire:dread_lich"), 50, () -> 0.50).isEmpty(),
                "Roll equal to the level chance does not drop");
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void nativeCoinLootReplaced(GameTestHelper helper) {
        var mob = new Zombie(helper.getLevel());
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, mob.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, mob)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, mob.damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        for (var kind : List.of("entity", "boss")) for (int tier = 1; tier <= 6; tier++) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    ResourceLocation.parse("lightmanscurrency:loot_addons/" + kind + "/tier" + tier));
            var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
            var stacks = new ArrayList<ItemStack>();
            for (int roll = 0; roll < 50; roll++) table.getRandomItemsRaw(params, stacks::add);
            helper.assertTrue(stacks.isEmpty(), "LC native coin addon is empty: " + key.location());
        }
        var vanilla = helper.getLevel().getServer().reloadableRegistries().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
        var stacks = new ArrayList<ItemStack>();
        vanilla.getRandomItemsRaw(params, stacks::add);
        helper.assertTrue(!stacks.isEmpty(), "Unrelated loot tables remain intact");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "mechanics-test"), false);
        var player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        // GameTest's built-in mock logs in as vanilla and rejects every mod payload.
        // This server fixture retains the real player/respawn path, with an inert transport.
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(player.server, connection, player, cookie) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {}
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet, net.minecraft.network.PacketSendListener listener) {}
        };
        return player;
    }

    private static List<ItemEntity> drops(LivingEntity mob, ServerPlayer player) {
        var drops = new ArrayList<ItemEntity>();
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(mob, player.damageSources().playerAttack(player), drops, true));
        return drops;
    }
}
