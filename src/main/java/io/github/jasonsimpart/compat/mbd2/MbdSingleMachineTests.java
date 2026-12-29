package io.github.jasonsimpart.compat.mbd2;

import com.lowdragmc.mbd2.api.blockentity.IMachineBlockEntity;
import com.lowdragmc.mbd2.api.registry.MBDRegistries;
import com.lowdragmc.mbd2.common.machine.MBDMachine;
import com.lowdragmc.mbd2.common.trait.item.ItemSlotCapabilityTrait;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.crafter.ConnectedInputHandler;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@PrefixGameTestTemplate(false)
public final class MbdSingleMachineTests {
    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void greenhouseRetainsRejectedRefunds(GameTestHelper helper) {
        var pos = new BlockPos(4, 2, 4);
        var machine = place(helper, "greenhouse_builder", pos);
        var outputOnly = new net.neoforged.neoforge.items.ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        };
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> reject = event -> {
            if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity) event.setCanceled(true);
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(reject);
        try {
            MbdGreenhouse.refund(machine, outputOnly, 0, new ItemStack(Items.GLASS, 7));
            MbdGreenhouse.flushRefunds(machine);
            helper.assertTrue(helper.getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess()).toString()
                    .contains("createdelightcorePendingRefunds"), "Undeliverable refunds must be included in saved machine data");
        } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(reject); }
        MbdGreenhouse.flushRefunds(machine);
        MbdGreenhouse.flushRefunds(machine);
        int returned = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(1)).stream()
                .filter(entity -> entity.getItem().is(Items.GLASS)).mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertTrue(returned == 7 && !machine.getCustomData().contains("createdelightcorePendingRefunds"),
                "Retained refunds are delivered exactly once when spawning becomes available");
        helper.succeed();
    }
    static MBDMachine place(GameTestHelper helper, String name, BlockPos position) {
        helper.setBlock(position, MBDRegistries.MACHINE_DEFINITIONS.get(MbdCompat.id(name)).block());
        return (MBDMachine) ((IMachineBlockEntity) helper.getBlockEntity(position)).getMetaMachine();
    }

    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void encoderPackagesAndBlockedOutput(GameTestHelper helper) {
        var machine = place(helper, "mechanical_craft_encoder", new BlockPos(4, 2, 4));
        helper.runAfterDelay(2, () -> {
            var input = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_input_slot")).storage;
            var output = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_output_slot")).storage;
            var recipe = new MechanicalCraftingRecipe("", CraftingBookCategory.MISC,
                    ShapedRecipePattern.of(Map.of('A', Ingredient.of(Items.IRON_INGOT)), "AA", " A"), new ItemStack(Items.DIAMOND), false);
            var recipes = List.of(new RecipeHolder<>(MbdCompat.id("test/encoder"), recipe));
            input.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 2));
            helper.assertTrue(!MbdCraftEncoder.encode(machine, recipes), "Incomplete ingredients cannot encode");
            helper.assertTrue(input.getStackInSlot(0).getCount() == 2, "Failed match must preserve all inputs");
            input.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 3));
            for (int slot = 0; slot < output.getSlots(); slot++) output.setStackInSlot(slot, new ItemStack(Items.STONE, 64));
            helper.assertTrue(!MbdCraftEncoder.encode(machine, recipes), "Blocked output cannot encode");
            helper.assertTrue(input.getStackInSlot(0).getCount() == 3, "Blocked output must preserve inputs");
            output.setStackInSlot(0, ItemStack.EMPTY);
            machine.getCustomData().putInt("width", 1);
            helper.assertTrue(!MbdCraftEncoder.encode(machine, recipes), "A recipe wider than the selected crafter grid cannot encode");
            machine.getCustomData().putInt("width", 5);
            helper.assertTrue(MbdCraftEncoder.encode(machine, recipes), "Complete ingredients must produce a parcel");
            helper.assertTrue(input.getStackInSlot(0).isEmpty(), "Consume exactly three ingredients");
            var parcel = output.getStackInSlot(0);
            helper.assertTrue(PackageItem.isPackage(parcel), "Output must be a Create parcel");
            var grid = PackageItem.getOrderContext(parcel).getCraftingInformation();
            helper.assertTrue(grid.size() == 10 && grid.get(0).stack.is(Items.IRON_INGOT)
                    && grid.get(1).stack.is(Items.IRON_INGOT) && grid.get(5).stack.isEmpty()
                    && grid.get(6).stack.is(Items.IRON_INGOT), "Preserve recipe holes and five-wide grid padding");
            var overlap = new MechanicalCraftingRecipe("", CraftingBookCategory.MISC,
                    ShapedRecipePattern.of(Map.of('A', Ingredient.of(Items.OAK_PLANKS, Items.BIRCH_PLANKS),
                            'B', Ingredient.of(Items.OAK_PLANKS)), "AB"), new ItemStack(Items.DIAMOND), false);
            var overlappingRecipes = List.of(new RecipeHolder<>(MbdCompat.id("test/overlap"), overlap));
            for (boolean reverse : new boolean[]{false, true}) {
                output.setStackInSlot(0, ItemStack.EMPTY);
                input.setStackInSlot(0, new ItemStack(reverse ? Items.BIRCH_PLANKS : Items.OAK_PLANKS));
                input.setStackInSlot(1, new ItemStack(reverse ? Items.OAK_PLANKS : Items.BIRCH_PLANKS));
                helper.assertTrue(MbdCraftEncoder.encode(machine, overlappingRecipes), "Overlapping ingredients must match in either slot order");
                var matched = PackageItem.getOrderContext(output.getStackInSlot(0)).getCraftingInformation();
                helper.assertTrue(matched.get(0).stack.is(Items.BIRCH_PLANKS) && matched.get(1).stack.is(Items.OAK_PLANKS),
                        "The broad ingredient must leave oak for the specific ingredient");
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "mbd_single_machines", template = "mbd_hydro_long", templateNamespace = "createdelightcore")
    public static void encoderUnpacksFullGrid(GameTestHelper helper) {
        var machine = place(helper, "mechanical_craft_encoder", new BlockPos(2, 2, 2));
        helper.runAfterDelay(2, () -> {
            var input = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_input_slot")).storage;
            var output = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_output_slot")).storage;
            machine.getCustomData().putInt("width", 9);
            // Unstackable inputs force all 81 storage slots to be used, independently of grid size.
            var ingredients = NonNullList.withSize(81, Ingredient.of(Items.IRON_SWORD));
            ingredients.set(80, Ingredient.of(Items.DIAMOND_SWORD));
            for (int i = 0; i < 81; i++) input.setStackInSlot(i, new ItemStack(i == 80 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
            var recipe = new MechanicalCraftingRecipe("", CraftingBookCategory.MISC,
                    new ShapedRecipePattern(9, 9, ingredients, Optional.empty()), new ItemStack(Items.DIAMOND), false);
            helper.assertTrue(MbdCraftEncoder.encode(machine, List.of(new RecipeHolder<>(MbdCompat.id("test/full_grid"), recipe))),
                    "The encoder must accept a full 9x9 recipe");
            var box = output.getStackInSlot(0);
            var contents = PackageItem.getContents(box);
            helper.assertTrue(contents.getSlots() == 81 && PackageItem.getOrderContext(box).getCraftingInformation().size() == 81,
                    "Both storage and the crafting layout must survive encoding");
            for (int i = 0; i < 81; i++) helper.assertTrue(input.getStackInSlot(i).isEmpty()
                    && contents.getStackInSlot(i).is(i == 80 ? Items.DIAMOND_SWORD : Items.IRON_SWORD), "Missing ingredient at " + i);

            BlockPos origin = new BlockPos(1, 2, 6);
            var others = new ArrayList<BlockPos>();
            for (int i = 0; i < 81; i++) {
                var pos = origin.offset(i % 9, i / 9, 0);
                helper.setBlock(pos, AllBlocks.MECHANICAL_CRAFTER.getDefaultState());
                if (i != 0) others.add(helper.absolutePos(pos));
            }
            MechanicalCrafterBlockEntity controller = helper.getBlockEntity(origin);
            ConnectedInputHandler.initAndAddAll(helper.getLevel(), controller, others);
            var targets = controller.getInput().getInventories(helper.getLevel(), helper.absolutePos(origin));
            helper.assertTrue(targets.size() == 81, "All crafters must be connected");
            helper.setBlock(origin.south(), AllBlocks.PACKAGER.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.SOUTH));
            PackagerBlockEntity packager = helper.getBlockEntity(origin.south());
            var handler = new PackagerItemHandler(packager);
            var snapshot = box.copy();
            helper.assertTrue(handler.insertItem(0, box, true).isEmpty() && ItemStack.matches(snapshot, box)
                    && targets.stream().allMatch(t -> t.getStackInSlot(0).isEmpty()), "Simulation must not move ingredients");
            output.setStackInSlot(0, handler.insertItem(0, box, false));
            helper.assertTrue(output.getStackInSlot(0).isEmpty(), "Consume the package once");
            for (int i = 0; i < 81; i++) {
                var delivered = targets.get(i).getStackInSlot(0);
                helper.assertTrue(delivered.is(i == 80 ? Items.DIAMOND_SWORD : Items.IRON_SWORD)
                        && delivered.getCount() == 1, "Wrong delivery at grid position " + i);
            }
            helper.succeed();
        });
    }

    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void greenhouseConsumesOnlyAdjacentMaterials(GameTestHelper helper) {
        var pos = new BlockPos(5, 2, 5);
        var machine = place(helper, "greenhouse_builder", pos);
        helper.setBlock(pos.east(), Blocks.CHEST);
        helper.runAfterDelay(2, () -> {
            var sample = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot")).storage;
            sample.setStackInSlot(0, new ItemStack(Items.GLASS));
            for (var key : List.of("houseLength", "houseWidth", "houseHeight")) machine.getCustomData().putInt(key, 3);
            var chest = (ChestBlockEntity) helper.getBlockEntity(pos.east());
            chest.setItem(0, new ItemStack(Items.GLASS, 24));
            helper.assertTrue(MbdGreenhouse.build(machine, null) == 0, "Missing material must not partially build");
            helper.assertTrue(chest.getItem(0).getCount() == 24, "Failed build must preserve inventory");
            chest.setItem(0, new ItemStack(Items.GLASS, 30));
            helper.assertTrue(MbdGreenhouse.build(machine, null) == 25, "Build the 26-block shell while preserving its occupied chest position");
            helper.assertTrue(chest.getItem(0).getCount() == 5 && sample.getStackInSlot(0).getCount() == 1,
                    "Consume 25 building materials without consuming the sample");
            helper.assertBlockPresent(Blocks.GLASS, pos.below());
            helper.assertBlockPresent(Blocks.GLASS, pos.above());
            helper.assertBlockPresent(Blocks.CHEST, pos.east());
            helper.assertTrue(MbdGreenhouse.build(machine, null) == 0 && chest.getItem(0).getCount() == 5,
                    "Rebuilding an occupied shell must consume nothing");
            helper.succeed();
        });
    }
    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void greenhouseRejectsUnsafeMaterialsAndProtectedPlacement(GameTestHelper helper) {
        var pos = new BlockPos(5, 2, 5);
        var machine = place(helper, "greenhouse_builder", pos);
        helper.setBlock(pos.east(), Blocks.CHEST);
        helper.runAfterDelay(2, () -> {
            var sample = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot")).storage;
            var chest = (ChestBlockEntity) helper.getBlockEntity(pos.east());
            for (var key : List.of("houseLength", "houseWidth", "houseHeight")) machine.getCustomData().putInt(key, 3);
            for (var item : List.of(Items.SHULKER_BOX, Items.OAK_DOOR, Items.SPONGE, Items.TNT)) {
                sample.setStackInSlot(0, new ItemStack(item));
                for (int slot = 0; slot < chest.getContainerSize(); slot++) chest.setItem(slot, new ItemStack(item));
                helper.assertTrue(MbdGreenhouse.build(machine, null) == 0
                                && java.util.stream.IntStream.range(0, chest.getContainerSize()).map(slot -> chest.getItem(slot).getCount()).sum() == 27,
                        "Unsupported containers and multipart blocks cannot be consumed");
            }
            chest.clearContent();
            sample.setStackInSlot(0, new ItemStack(Items.GLASS));
            chest.setItem(0, new ItemStack(Items.GLASS, 30));
            for (var key : List.of("houseLength", "houseWidth", "houseHeight")) machine.getCustomData().putInt(key, 64);
            helper.assertTrue(MbdGreenhouse.build(machine, null) == 0 && chest.getItem(0).getCount() == 30,
                    "Oversized synchronous builds must be rejected before inspecting or consuming world resources");
            for (var key : List.of("houseLength", "houseWidth", "houseHeight")) machine.getCustomData().putInt(key, 3);
            java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> protection = event -> {
                if (event.getLevel() == helper.getLevel()) event.setCanceled(true);
            };
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(protection);
            var tileDrops = helper.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS);
            boolean previous = tileDrops.get();
            tileDrops.set(false, helper.getLevel().getServer());
            try {
                helper.assertTrue(MbdGreenhouse.build(machine, null) == 0, "Denied placements must all be restored");
                helper.assertBlockPresent(Blocks.AIR, pos.above());
                int refunded = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(1)).stream()
                        .filter(entity -> entity.getItem().is(Items.GLASS)).mapToInt(entity -> entity.getItem().getCount()).sum();
                helper.assertTrue(chest.getItem(0).getCount() + refunded == 30, "Refund all materials denied by protection");
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(protection);
                tileDrops.set(previous, helper.getLevel().getServer());
            }
            helper.succeed();
        });
    }
    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore", timeoutTicks = 100)
    public static void mortarRequiresClicksAndCompletes(GameTestHelper helper) {
        var machine = place(helper, "mortar", new BlockPos(4, 2, 4));
        helper.runAfterDelay(2, () -> {
            var input = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot")).storage;
            var output = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot_0")).storage;
            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            helper.assertTrue(!MbdSmallProcessing.grind(machine, player, net.minecraft.world.InteractionHand.MAIN_HAND),
                    "Idle mortar must leave default item interaction available");
            input.setStackInSlot(0, new ItemStack(Items.WHEAT));
            var recipe = com.lowdragmc.mbd2.api.recipe.MBDRecipeBuilder.of(MbdCompat.id("test/mortar"),
                    MBDRegistries.RECIPE_TYPES.get(MbdCompat.id("mortar"))).inputItems(Items.WHEAT)
                    .outputItems(Items.BREAD).duration(100).buildRawRecipe();
            machine.getRecipeLogic().setupRecipe(recipe);
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(machine.getRecipeLogic().getProgress() == 0 && output.getStackInSlot(0).isEmpty(),
                        "Mortar must not progress without player clicks");
                for (int i = 0; i < 10; i++) MbdSmallProcessing.grind(machine, player, net.minecraft.world.InteractionHand.MAIN_HAND);
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(output.getStackInSlot(0).is(Items.BREAD), "Ten clicks must finish the recipe");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void contractNeedsBurnersAndScalesHeat(GameTestHelper helper) {
        var pos = new BlockPos(4, 2, 4);
        var machine = place(helper, "contract_executor", pos);
        helper.runAfterDelay(2, () -> {
            var recipe = com.lowdragmc.mbd2.api.recipe.MBDRecipeBuilder.of(MbdCompat.id("test/contract"),
                    MBDRegistries.RECIPE_TYPES.get(MbdCompat.id("contract_executor"))).duration(120).buildRawRecipe();
            helper.assertTrue(machine.doModifyRecipe(recipe) == null, "No burner must prevent contract execution");
            var burner = com.simibubi.create.AllBlocks.BLAZE_BURNER.getDefaultState();
            var heat = com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL;
            helper.setBlock(pos.north(), burner.setValue(heat, com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
            helper.assertTrue(machine.doModifyRecipe(recipe).duration == 60, "One kindled burner halves duration");
            helper.setBlock(pos.south(), burner.setValue(heat, com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.SEETHING));
            helper.assertTrue(machine.doModifyRecipe(recipe).duration == 33, "Combined heat scales by heat / sqrt(count)");
            helper.assertTrue(recipe.duration == 120, "Modifiers must not mutate shared recipe data");
            helper.succeed();
        });
    }

    private static final class MillingParams extends com.simibubi.create.content.processing.recipe.ProcessingRecipeParams {
        MillingParams() {
            ingredients.add(Ingredient.of(Items.WHEAT));
            results.add(new com.simibubi.create.content.processing.recipe.ProcessingOutput(new ItemStack(Items.BREAD), 1));
            results.add(new com.simibubi.create.content.processing.recipe.ProcessingOutput(new ItemStack(Items.WHEAT_SEEDS), .25f));
            processingDuration = 40;
        }
    }
    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore", timeoutTicks = 180)
    public static void smallCentrifugePreservesChanceAndTickEnergy(GameTestHelper helper) {
        var machine = place(helper, "small_centrifugation", new BlockPos(4, 2, 4));
        helper.runAfterDelay(2, () -> {
            var type = MBDRegistries.RECIPE_TYPES.get(MbdCompat.id("small_centrifugation"));
            var source = new com.simibubi.create.content.kinetics.millstone.MillingRecipe(new MillingParams());
            var event = new com.lowdragmc.mbd2.api.recipe.event.TransferProxyRecipeEvent(type,
                    net.minecraft.resources.ResourceLocation.parse("vintageimprovements:centrifugation"), source.getType(), MbdCompat.id("test/small"), source, null);
            MbdSmallProcessing.convert(event);
            var recipe = event.mbdRecipe;
            helper.assertTrue(recipe != null && recipe.duration == 100, "Small centrifuge proxy lasts exactly 100 ticks");
            var outputs = recipe.outputs.get(com.lowdragmc.mbd2.common.capability.recipe.ItemRecipeCapability.CAP);
            helper.assertTrue(outputs.size() == 2 && outputs.get(1).chance == .25f, "Proxy must preserve secondary output chance");
            var input = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot_input")).storage;
            var output = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_slot_output")).storage;
            var energy = ((com.lowdragmc.mbd2.common.trait.forgeenergy.ForgeEnergyCapabilityTrait) machine.getTraitByName("forge_energy_storage")).storage;
            input.setStackInSlot(0, new ItemStack(Items.WHEAT));
            energy.receiveEnergy(5000, false);
            energy.receiveEnergy(5000, false);
            machine.getRecipeLogic().setupRecipe(recipe);
            helper.runAfterDelay(115, () -> {
                helper.assertTrue(output.getStackInSlot(0).is(Items.BREAD), "Small centrifuge output=" + output.getStackInSlot(0) + ", status=" + machine.getRecipeLogic().getStatus() + ", progress=" + machine.getRecipeLogic().getProgress() + ", duration=" + machine.getRecipeLogic().getDuration() + ", energy=" + energy.getEnergyStored());
                helper.assertTrue(energy.getEnergyStored() == 0, "Consume 100 FE on each of 100 working ticks");
                helper.succeed();
            });
        });
    }

    @GameTest(batch = "mbd_single_machines", template = "mbd_single", templateNamespace = "createdelightcore")
    public static void grindingWheelPreservesBlockedInput(GameTestHelper helper) {
        var machine = place(helper, "mechanic_grinding_wheel", new BlockPos(4, 2, 4));
        helper.runAfterDelay(2, () -> {
            var input = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_input_slot")).storage;
            var output = ((ItemSlotCapabilityTrait) machine.getTraitByName("item_output_slot")).storage;
            input.setStackInSlot(0, new ItemStack(Items.APPLE, 8));
            for (int slot = 0; slot < output.getSlots(); slot++) output.setStackInSlot(slot, new ItemStack(Items.STONE, 64));
            MbdGrinding.transfer(machine);
            helper.assertTrue(input.getStackInSlot(0).getCount() == 8, "Blocked output must preserve input");
            output.setStackInSlot(0, ItemStack.EMPTY);
            MbdGrinding.transfer(machine);
            helper.assertTrue(input.getStackInSlot(0).isEmpty() && output.getStackInSlot(0).getCount() == 8, "Transfer whole stack once output has room");
            helper.succeed();
        });
    }

}
