package io.github.jasonsimpart.createdelightcore.content.cooler;

import com.google.gson.JsonParser;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.registry.CDArmInteractionPointTypes;
import io.github.jasonsimpart.createdelightcore.registry.CDBlocks;
import io.github.jasonsimpart.createdelightcore.registry.CDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class SnowmanCoolerGameTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    private static FakePlayer player(GameTestHelper helper, GameType mode) {
        // GameTestHelper.makeMockPlayer() hardcodes isCreative() to true.
        var player = new FakePlayer(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "cooler-test"));
        player.setGameMode(mode);
        return player;
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void wrenchPicksUpEmptyAndFilledCoolersExactlyOnce(GameTestHelper helper) {
        var player = player(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        var pos = helper.absolutePos(POS);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        for (var block : new net.minecraft.world.level.block.Block[]{
                CDBlocks.EMPTY_SNOWMAN_COOLER.get(), CDBlocks.SNOWMAN_COOLER.get()}) {
            helper.setBlock(POS, block);
            helper.assertTrue(AllItems.WRENCH.get().useOn(context).consumesAction(), "Wrench handles cooler pickup");
            helper.assertTrue(helper.getLevel().isEmptyBlock(pos), "Wrench removes cooler block");
            helper.assertTrue(player.getInventory().countItem(block.asItem()) == 1, "Return exactly one cooler to inventory");
            AllItems.WRENCH.get().useOn(context);
            helper.assertTrue(player.getInventory().countItem(block.asItem()) == 1, "Repeated use cannot duplicate cooler");
        }
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(),
                "Inventory pickup must not also spawn item drops");
        helper.assertTrue(AllItems.WRENCH.isIn(player.getMainHandItem()), "Wrench is retained");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void survivalCaptureConsumesOneEmptyCooler(GameTestHelper helper) {
        for (int count : new int[]{1, 2}) {
            var player = player(helper, GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, CDBlocks.EMPTY_SNOWMAN_COOLER.asStack(count));
            var golem = helper.spawn(EntityType.SNOW_GOLEM, POS);
            player.interactOn(golem, InteractionHand.MAIN_HAND);
            helper.assertTrue(golem.isRemoved(), "Captured snow golem is removed");
            helper.assertTrue(player.getInventory().countItem(CDBlocks.EMPTY_SNOWMAN_COOLER.asItem()) == count - 1,
                    "Capture consumes exactly one empty cooler");
            helper.assertTrue(player.getInventory().countItem(CDBlocks.SNOWMAN_COOLER.asItem()) == 1,
                    "Capture grants exactly one filled cooler");
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void creativeCaptureKeepsEmptyCoolerAndOtherMobsAreRejected(GameTestHelper helper) {
        var player = player(helper, GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, CDBlocks.EMPTY_SNOWMAN_COOLER.asStack());
        var cow = helper.spawn(EntityType.COW, POS);
        helper.assertTrue(!player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction() && !cow.isRemoved(),
                "Empty cooler does not capture other mobs");
        var golem = helper.spawn(EntityType.SNOW_GOLEM, POS);
        player.interactOn(golem, InteractionHand.MAIN_HAND);
        helper.assertTrue(golem.isRemoved(), "Creative capture removes snow golem");
        helper.assertTrue(player.getInventory().countItem(CDBlocks.EMPTY_SNOWMAN_COOLER.asItem()) == 1
                && player.getInventory().countItem(CDBlocks.SNOWMAN_COOLER.asItem()) == 1,
                "Creative capture retains empty cooler and grants one filled cooler");
        helper.succeed();
    }

    private static SnowmanCoolerBlockEntity cooler(GameTestHelper helper) {
        helper.setBlock(POS, CDBlocks.SNOWMAN_COOLER.get());
        return (SnowmanCoolerBlockEntity) helper.getBlockEntity(POS);
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void liquidBatchesConserveFuelAndPersist(GameTestHelper helper) {
        var be = cooler(helper);
        var tank = be.getFluidTank();
        // Test-only fuel: 7 mB water pays for 20 ticks. Leave an unusable 6 mB remainder.
        helper.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 20), FluidAction.EXECUTE) == 20, "Accept registered fuel");
        be.tick();
        helper.assertTrue(tank.getFluidAmount() == 13 && be.getRemainingBurnTime() == 20, "Charge exactly one batch");
        for (int i = 0; i < 5; i++) be.tick();
        CompoundTag saved = new CompoundTag();
        be.write(saved, false);
        tank.setFluid(FluidStack.EMPTY);
        be.read(saved, false);
        helper.assertTrue(tank.getFluidAmount() == 13 && be.getRemainingBurnTime() == 15, "Persist paid cycle and remaining fluid");
        for (int i = 0; i < 35; i++) be.tick();
        helper.assertTrue(tank.getFluidAmount() == 6 && be.getRemainingBurnTime() == 0
                && be.getHeatLevelFromBlock() == SnowmanCoolerBlock.HeatLevel.IDLE, "Only full batches provide cooling");
        helper.assertTrue(tank.drain(6, FluidAction.EXECUTE).getAmount() == 6, "Unusable residue remains drainable");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void bucketsAndArmSimulationDoNotLoseOrDuplicateItems(GameTestHelper helper) {
        var be = cooler(helper);
        var world = helper.getLevel();
        var pos = helper.absolutePos(POS);
        var state = be.getBlockState();
        var tank = be.getFluidTank();
        helper.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new)
                .getTankCapacity(0) == 1000, "Advertise one bucket of fluid capacity");
        ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
        var simulated = SnowmanCoolerBlock.tryInsert(state, world, pos, bucket.copy(), false, false, true);
        helper.assertTrue(simulated.getObject().is(Items.BUCKET) && tank.isEmpty(), "Simulation predicts empty bucket without filling tank");
        tank.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
        var blocked = SnowmanCoolerBlock.tryInsert(state, world, pos, bucket, false, false, false);
        helper.assertTrue(!blocked.getResult().consumesAction() && bucket.is(Items.WATER_BUCKET)
                && bucket.getCount() == 1 && tank.getFluidAmount() == 500, "Insufficient room must not consume bucket or partially fill");
        tank.drain(500, FluidAction.EXECUTE);
        var accepted = SnowmanCoolerBlock.tryInsert(state, world, pos, bucket, false, false, false);
        helper.assertTrue(accepted.getObject().is(Items.BUCKET) && bucket.isEmpty()
                && tank.getFluidAmount() == 1000, "Successful fill returns one bucket and transfers 1000 mB");
        helper.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 1), FluidAction.EXECUTE) == 0
                && tank.getFluidAmount() == 1000, "A full tank rejects further pipe input");
        var arm = new CDArmInteractionPointTypes.SnowmanCoolerType().createPoint(world, pos, state);
        ItemStack snowballs = new ItemStack(Items.SNOWBALL, 2);
        helper.assertTrue(arm.insert(snowballs, true).getCount() == 1 && snowballs.getCount() == 2
                && be.getRemainingBurnTime() == 0, "Arm simulation leaves caller and cooler unchanged");
        helper.assertTrue(arm.insert(snowballs, false).getCount() == 1 && be.getRemainingBurnTime() == 1600,
                "Arm execution consumes exactly one solid fuel");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void freezingLiquidExpiresWithoutFreeCooling(GameTestHelper helper) {
        var be = cooler(helper);
        // Lava is a test fixture only: 10 mB -> 32 freezing ticks.
        be.getFluidTank().fill(new FluidStack(Fluids.LAVA, 10), FluidAction.EXECUTE);
        be.tick();
        helper.assertTrue(be.getHeatLevelFromBlock() == SnowmanCoolerBlock.HeatLevel.FREEZING, "Special liquid activates freezing");
        for (int i = 0; i < 32; i++) be.tick();
        helper.assertTrue(be.getRemainingBurnTime() == 0 && be.getHeatLevelFromBlock() == SnowmanCoolerBlock.HeatLevel.IDLE,
                "Special liquid cannot grant a free normal-fuel tail");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void basinRequiresCorrectColdGradeAndKeepsHeatRecipes(GameTestHelper helper) {
        var be = cooler(helper);
        helper.setBlock(POS.above(), AllBlocks.BASIN.get());
        BasinBlockEntity basin = (BasinBlockEntity) helper.getBlockEntity(POS.above());
        var items = basin.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
        items.insertItem(0, new ItemStack(Items.ICE, 4), false);
        BasinRecipe cold = recipe("cooled"), frozen = recipe("frozen"), hot = recipe("heated");
        helper.assertTrue(!BasinRecipe.match(basin, cold), "Idle cooler cannot process cooled recipe");
        be.tryUpdateFuel(new ItemStack(Items.SNOWBALL), false, false);
        helper.assertTrue(BasinRecipe.match(basin, cold) && !BasinRecipe.match(basin, frozen)
                && !BasinRecipe.match(basin, hot), "Normal cold satisfies cooled only");
        be.tryUpdateFuel(CDItems.FROZEN_CAKE.asStack(), false, false);
        helper.assertTrue(BasinRecipe.match(basin, cold) && BasinRecipe.match(basin, frozen), "Freezing satisfies both cold grades");
        helper.assertTrue(items.getStackInSlot(0).getCount() == 4, "Recipe matching does not consume inputs");
        helper.setBlock(POS, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
        basin.tick(); // Create caches the heat level within a basin tick.
        helper.assertTrue(BasinRecipe.match(basin, hot) && !BasinRecipe.match(basin, cold)
                && !BasinRecipe.match(basin, frozen), "Burner keeps heating recipes and cannot supply cooling");
        helper.succeed();
    }

    private static BasinRecipe recipe(String heat) {
        return new ProcessingRecipeBuilder<>(BasinRecipe::new, CreateDelightCore.id("test_" + heat))
                .require(Items.ICE).output(Items.BLUE_ICE)
                .requiresHeat(HeatCondition.valueOf(heat.toUpperCase(java.util.Locale.ROOT))).build();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fuelFormatRejectsInvalidBatchSizes(GameTestHelper helper) {
        var special = SnowmanCoolerFuelManager.parseFuel(JsonParser.parseString("{\"superHeat\":true}").getAsJsonObject());
        helper.assertTrue(special.freezing() && special.burnTime() == 32 && special.amountConsumedPerTick() == 10,
                "Liquid Fuel field names and defaults remain compatible");
        for (String json : new String[]{"{\"burnTime\":0}", "{\"amountConsumedPerTick\":0}", "{\"amountConsumedPerTick\":1001}"}) {
            boolean rejected = false;
            try { SnowmanCoolerFuelManager.parseFuel(JsonParser.parseString(json).getAsJsonObject()); }
            catch (com.google.gson.JsonParseException expected) { rejected = true; }
            helper.assertTrue(rejected, "Reject invalid fuel: " + json);
        }
        helper.succeed();
    }

    private static java.util.Map<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement> defaultTestFuels() {
        return java.util.Map.of(
                CreateDelightCore.id("test_water"),
                JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":20,\"superHeat\":false,\"amountConsumedPerTick\":7}"),
                CreateDelightCore.id("test_lava"),
                JsonParser.parseString("{\"fluid\":\"minecraft:lava\",\"burnTime\":32,\"superHeat\":true,\"amountConsumedPerTick\":10}")
        );
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fuelReloadHandlesCompatFieldsConflictsAndInvalidEntries(GameTestHelper helper) {
        java.util.Map<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement> entries = new java.util.LinkedHashMap<>();
        // Compatibility and precedence (using synthetic test keys).
        entries.put(net.minecraft.resources.ResourceLocation.parse("zzz:alpha"),
                JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":1,\"superHeat\":true,\"amountConsumedPerTick\":1}"));
        entries.put(net.minecraft.resources.ResourceLocation.parse("aaa:zeta"),
                JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":30,\"freezing\":false,\"superHeat\":true,\"amountConsumedPerTick\":1}"));
        entries.put(net.minecraft.resources.ResourceLocation.parse("aaa:same"),
                JsonParser.parseString("{\"fluid\":\"minecraft:lava\",\"burnTime\":5,\"superHeat\":false,\"amountConsumedPerTick\":2}"));
        entries.put(net.minecraft.resources.ResourceLocation.parse("zzz:same"),
                JsonParser.parseString("{\"fluid\":\"minecraft:lava\",\"freezing\":true,\"superHeat\":false}"));
        // Unknown fluid and invalid entries.
        entries.put(CreateDelightCore.id("unknown_fluid"),
                JsonParser.parseString("{\"fluid\":\"createdelight:nonexistent_fluid\",\"burnTime\":10,\"amountConsumedPerTick\":1}"));
        entries.put(CreateDelightCore.id("missing_fluid"), JsonParser.parseString("{\"burnTime\":10}"));
        entries.put(CreateDelightCore.id("zero_burn"),
                JsonParser.parseString("{\"fluid\":\"minecraft:milk\",\"burnTime\":0,\"amountConsumedPerTick\":1}"));
        entries.put(CreateDelightCore.id("zero_consume"),
                JsonParser.parseString("{\"fluid\":\"minecraft:milk\",\"burnTime\":10,\"amountConsumedPerTick\":0}"));
        entries.put(CreateDelightCore.id("over_consume"),
                JsonParser.parseString("{\"fluid\":\"minecraft:milk\",\"burnTime\":10,\"amountConsumedPerTick\":1001}"));
        entries.put(CreateDelightCore.id("not_object"), JsonParser.parseString("[]"));

        java.util.List<String> unknowns = new java.util.ArrayList<>();
        java.util.List<String> invalids = new java.util.ArrayList<>();
        java.util.List<String> duplicates = new java.util.ArrayList<>();
        var loaded = SnowmanCoolerFuelManager.loadFuels(
                entries,
                net.minecraftforge.registries.ForgeRegistries.FLUIDS::getValue,
                Fluids.EMPTY,
                (key, fluidId) -> unknowns.add(key + "->" + fluidId),
                (key, ex) -> invalids.add(key.toString()),
                (key, fluidId) -> duplicates.add(key + "->" + fluidId)
        );

        helper.assertTrue(loaded.size() == 2, "Only valid resolved fluids survive");
        var water = loaded.get(Fluids.WATER);
        helper.assertTrue(water != null && water.burnTime() == 30 && !water.freezing() && water.amountConsumedPerTick() == 1,
                "aaa:zeta overrides zzz:alpha for water and explicit freezing=false overrides superHeat=true");
        var lava = loaded.get(Fluids.LAVA);
        helper.assertTrue(lava != null && lava.burnTime() == 32 && lava.freezing() && lava.amountConsumedPerTick() == 10,
                "zzz:same overrides aaa:same for lava and explicit freezing=true overrides superHeat=false");
        helper.assertTrue(duplicates.equals(java.util.List.of("zzz:same->minecraft:lava", "aaa:zeta->minecraft:water")),
                "Duplicate callback reports winning keys in path-then-namespace order: " + duplicates);
        helper.assertTrue(unknowns.equals(java.util.List.of("createdelightcore:unknown_fluid->createdelight:nonexistent_fluid")),
                "Unknown fluid reported separately: " + unknowns);
        java.util.Set<String> expectedInvalid = java.util.Set.of(
                "createdelightcore:missing_fluid",
                "createdelightcore:zero_burn",
                "createdelightcore:zero_consume",
                "createdelightcore:over_consume",
                "createdelightcore:not_object");
        helper.assertTrue(java.util.Set.copyOf(invalids).equals(expectedInvalid),
                "All invalid entries skipped without aborting valid ones: " + invalids);
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fuelConsecutiveReloadsReplaceAtomicallyWithoutStaleKeysOrContainerReregister(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getResourceManager();
        var profiler = net.minecraft.util.profiling.InactiveProfiler.INSTANCE;
        try {
            // Reload 1: update water and remove lava.
            SnowmanCoolerFuelManager.INSTANCE.apply(java.util.Map.of(
                    CreateDelightCore.id("test_water"),
                    JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":25,\"freezing\":false,\"amountConsumedPerTick\":5}")
            ), manager, profiler);
            var afterFirst = SnowmanCoolerFuelManager.find(new FluidStack(Fluids.WATER, 100));
            helper.assertTrue(afterFirst != null && afterFirst.burnTime() == 25 && afterFirst.amountConsumedPerTick() == 5,
                    "Updated water fuel takes effect after first reload");
            helper.assertTrue(SnowmanCoolerFuelManager.find(new FluidStack(Fluids.LAVA, 100)) == null
                    && SnowmanCoolerFuelManager.snapshot().size() == 1,
                    "Removed lava key leaves no residue after first reload");
            var be = cooler(helper);
            helper.assertTrue(!be.getFluidTank().isFluidValid(new FluidStack(Fluids.LAVA, 100)),
                    "Cooler tank rejects removed lava fuel");
            helper.assertTrue(be.getFluidTank().fill(new FluidStack(Fluids.WATER, 10), FluidAction.EXECUTE) == 10,
                    "Cooler tank accepts updated water fuel");
            be.tick();
            helper.assertTrue(be.getFluidTank().getFluidAmount() == 5 && be.getRemainingBurnTime() == 25,
                    "Cooler consumes updated batch size and burn time");

            // All-invalid reload publishes an empty table (per-entry skip semantics).
            SnowmanCoolerFuelManager.INSTANCE.apply(java.util.Map.of(
                    CreateDelightCore.id("only_bad"),
                    JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":0,\"amountConsumedPerTick\":1}")
            ), manager, profiler);
            helper.assertTrue(SnowmanCoolerFuelManager.find(new FluidStack(Fluids.WATER, 100)) == null
                    && SnowmanCoolerFuelManager.snapshot().isEmpty(),
                    "All-invalid reload publishes empty map under per-entry skip policy");

            // Reload 2: restore defaults and verify ItemFluidContainers stays frozen without error.
            SnowmanCoolerFuelManager.INSTANCE.apply(defaultTestFuels(), manager, profiler);
            var restoredWater = SnowmanCoolerFuelManager.find(new FluidStack(Fluids.WATER, 100));
            var restoredLava = SnowmanCoolerFuelManager.find(new FluidStack(Fluids.LAVA, 100));
            helper.assertTrue(restoredWater != null && restoredWater.burnTime() == 20 && restoredWater.amountConsumedPerTick() == 7
                    && restoredLava != null && restoredLava.burnTime() == 32 && restoredLava.freezing() && restoredLava.amountConsumedPerTick() == 10
                    && SnowmanCoolerFuelManager.snapshot().size() == 2,
                    "Second reload restores default test fuels cleanly");
            io.github.jasonsimpart.createdelightcore.compat.alcohol.ItemFluidContainers.registerIfPresent(
                    "minecraft:beetroot", "createdelight:test_missing_fluid", 250, "minecraft:glass_bottle");
            helper.succeed();
        } finally {
            SnowmanCoolerFuelManager.INSTANCE.apply(defaultTestFuels(), manager, profiler);
        }
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fuelSyncPacketRoundTripReflectsReloadDeletions(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getResourceManager();
        var profiler = net.minecraft.util.profiling.InactiveProfiler.INSTANCE;
        try {
            var expectedFull = SnowmanCoolerFuelManager.snapshot();
            var fullBuf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            new io.github.jasonsimpart.createdelightcore.network.SyncFuelMapsPacket().encode(fullBuf);
            var decodedFull = io.github.jasonsimpart.createdelightcore.network.SyncFuelMapsPacket.decode(fullBuf);
            helper.assertTrue(fullBuf.readableBytes() == 0, "Packet decode consumes full buffer");
            var reencodedFull = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            decodedFull.encode(reencodedFull);
            var readFull = reencodedFull.readMap(
                    net.minecraft.network.FriendlyByteBuf::readResourceLocation,
                    b -> io.github.jasonsimpart.createdelightcore.util.Triplet.of(b.readInt(), b.readBoolean(), b.readInt()));
            helper.assertTrue(readFull.equals(expectedFull), "Round-trip packet preserves exact cooler fuel snapshot");

            SnowmanCoolerFuelManager.INSTANCE.apply(java.util.Map.of(
                    CreateDelightCore.id("test_water"),
                    JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"burnTime\":20,\"superHeat\":false,\"amountConsumedPerTick\":7}")
            ), manager, profiler);
            var afterDeleteBuf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            new io.github.jasonsimpart.createdelightcore.network.SyncFuelMapsPacket().encode(afterDeleteBuf);
            var readAfterDelete = afterDeleteBuf.readMap(
                    net.minecraft.network.FriendlyByteBuf::readResourceLocation,
                    b -> io.github.jasonsimpart.createdelightcore.util.Triplet.of(b.readInt(), b.readBoolean(), b.readInt()));
            helper.assertTrue(readAfterDelete.size() == 1
                    && readAfterDelete.containsKey(net.minecraft.resources.ResourceLocation.parse("minecraft:water"))
                    && !readAfterDelete.containsKey(net.minecraft.resources.ResourceLocation.parse("minecraft:lava")),
                    "Packet after deletion omits removed lava fuel");
            helper.succeed();
        } finally {
            SnowmanCoolerFuelManager.INSTANCE.apply(defaultTestFuels(), manager, profiler);
        }
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fuelSyncIgnoresUnknownAndEmptyFluidsOnClient(GameTestHelper helper) {
        var oldCooler = new java.util.HashMap<>(io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP);
        var oldBurner = new java.util.HashMap<>(io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP);
        var oldOnUpdate = io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.onUpdate;
        var updateCalls = new java.util.concurrent.atomic.AtomicInteger();
        try {
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.onUpdate = updateCalls::incrementAndGet;
            var payload = java.util.Map.of(
                    net.minecraft.resources.ResourceLocation.parse("minecraft:water"),
                    io.github.jasonsimpart.createdelightcore.util.Triplet.of(20, false, 7),
                    net.minecraft.resources.ResourceLocation.parse("minecraft:empty"),
                    io.github.jasonsimpart.createdelightcore.util.Triplet.of(10, false, 1),
                    net.minecraft.resources.ResourceLocation.parse("createdelight:nonexistent_sync_fluid"),
                    io.github.jasonsimpart.createdelightcore.util.Triplet.of(32, true, 10)
            );
            io.github.jasonsimpart.createdelightcore.network.SyncFuelMapsPacket.applyToClientCache(
                    payload, payload, net.minecraftforge.registries.ForgeRegistries.FLUIDS::getValue, Fluids.EMPTY);

            helper.assertTrue(updateCalls.get() == 1, "onUpdate callback runs exactly once");
            helper.assertTrue(io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP.size() == 1
                    && io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP.containsKey(Fluids.WATER)
                    && !io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP.containsKey(Fluids.EMPTY),
                    "COOLER_MAP keeps only valid non-empty fluids");
            helper.assertTrue(io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP.size() == 1
                    && io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP.containsKey(Fluids.WATER)
                    && !io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP.containsKey(Fluids.EMPTY),
                    "BURNER_MAP keeps only valid non-empty fluids");
            helper.succeed();
        } finally {
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP.clear();
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.COOLER_MAP.putAll(oldCooler);
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP.clear();
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.BURNER_MAP.putAll(oldBurner);
            io.github.jasonsimpart.createdelightcore.network.ClientFuelCache.onUpdate = oldOnUpdate;
        }
    }
}
