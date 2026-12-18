package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.modular.ModularUIContainer;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.misc.ItemTransferList;
import com.lowdragmc.lowdraglib.side.item.ItemTransferHelper;
import com.lowdragmc.lowdraglib.side.item.forge.ItemTransferHelperImpl;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class ItemTransferGameTests {
    private static final BlockPos BARREL = new BlockPos(1, 1, 1);

    private static ItemStack iron(int count) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT, count);
        stack.getOrCreateTag().putBoolean("transfer_marker", true);
        return stack;
    }

    private static ItemStackTransfer limitedStorage() {
        ItemStackTransfer storage = new ItemStackTransfer(2) {
            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? 8 : 12;
            }
        };
        CDItemTransfer.setDistinctItems(storage, true);
        return storage;
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctAutoIOOnlyExtractsCapacity(GameTestHelper helper) {
        helper.setBlock(BARREL, Blocks.FURNACE);
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(BARREL);
        furnace.setItem(2, iron(64)); // Output is extract-only from below, so an overdraw cannot be hidden by refund.
        ItemStackTransfer storage = new ItemStackTransfer(2);
        storage.setStackInSlot(0, iron(58));
        CDItemTransfer.setDistinctItems(storage, true);
        ItemTransferList target = new ItemTransferList(storage);
        helper.assertTrue(ItemStack.matches(ItemTransferHelperImpl.insertItem(target, iron(64), true), iron(58))
                && storage.getStackInSlot(0).getCount() == 58, "Simulation must accept only six and change nothing");
        ItemTransferHelperImpl.importToTarget(target, 64, stack -> true,
                helper.getLevel(), helper.absolutePos(BARREL), Direction.DOWN);
        helper.assertTrue(ItemStack.matches(furnace.getItem(2), iron(58))
                && ItemStack.matches(storage.getStackInSlot(0), iron(64))
                && storage.getStackInSlot(1).isEmpty(), "AutoIO overdrew the furnace or filled a second slot");
        helper.assertTrue(ItemTransferHelperImpl.insertItem(target, iron(64), true).getCount() == 64,
                "Full stack must block further extraction");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctFilterAndInstanceIsolation(GameTestHelper helper) {
        ItemStackTransfer first = new ItemStackTransfer(2);
        ItemStackTransfer second = new ItemStackTransfer(2);
        first.setFilter(stack -> !stack.is(Items.COAL));
        first.setStackInSlot(1, iron(1));
        second.setStackInSlot(1, iron(1));
        helper.assertTrue(!CDItemTransfer.isDistinctItems(first), "Rule should be opt-in");
        CDItemTransfer.setDistinctItems(first, true);
        CDItemTransfer.setDistinctItems(first, true);
        helper.assertTrue(first.isItemValid(0, iron(1)) && first.insertItem(0, iron(1), true).getCount() == 1
                && first.insertItem(0, iron(1), false).getCount() == 1, "Keep static validity separate");
        helper.assertTrue(first.insertItem(0, new ItemStack(Items.COAL), false).getCount() == 1
                && second.insertItem(0, iron(1), false).isEmpty(), "Filter or instance isolation broken");
        helper.assertTrue(first.insertItem(0, new ItemStack(Items.IRON_INGOT), false).isEmpty(),
                "Different tags should be separate");
        first.extractItem(0, 1, false);
        helper.assertTrue(first.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).isEmpty(),
                "A second material must still fit");
        first.extractItem(0, 1, false);
        CDItemTransfer.setDistinctItems(first, false);
        helper.assertTrue(first.insertItem(0, iron(1), false).isEmpty()
                && !first.isItemValid(0, new ItemStack(Items.COAL)), "Disabling must restore normal insertion");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctBatchReservesPerStorage(GameTestHelper helper) {
        ItemStackTransfer first = limitedStorage();
        ItemStackTransfer second = limitedStorage();
        ItemTransferList target = new ItemTransferList(new ItemTransferList(first), second);
        helper.assertTrue(ItemTransferHelperImpl.insertItem(target, iron(64), true).getCount() == 48
                && ItemTransferHelperImpl.insertToEmpty(target, iron(64), true).getCount() == 48
                && ItemTransferHelper.insertItem(target, iron(64), true).getCount() == 48
                && ItemTransferHelper.insertItemStacked(target, iron(64), true).getCount() == 48,
                "Each empty inventory can accept exactly eight, once per simulation");
        helper.assertTrue(first.getStackInSlot(0).isEmpty() && second.getStackInSlot(0).isEmpty(),
                "Simulation wrote to a real slot");
        helper.assertTrue(ItemTransferHelperImpl.insertItem(target, iron(64), false).getCount() == 48
                && first.getStackInSlot(1).isEmpty() && second.getStackInSlot(1).isEmpty(), "Actual batch mismatch");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctCopyAndLimits(GameTestHelper helper) {
        ItemStackTransfer source = limitedStorage();
        source.setFilter(stack -> !stack.is(Items.COAL));
        source.insertItem(1, iron(10), false);
        ItemStackTransfer copy = source.copy();
        helper.assertTrue(CDItemTransfer.isDistinctItems(copy) && copy.getSlotLimit(0) == 8
                && copy.getSlotLimit(1) == 12 && !copy.isItemValid(0, new ItemStack(Items.COAL)),
                "Copy lost rules or slot limits");
        source.extractItem(1, 10, false);
        helper.assertTrue(ItemTransferHelperImpl.insertItem(copy, iron(64), false).getCount() == 62
                && copy.getStackInSlot(0).isEmpty() && source.getStackInSlot(1).isEmpty(),
                "Copy must check its own stacks");
        ItemStackTransfer pearls = new ItemStackTransfer(2);
        CDItemTransfer.setDistinctItems(pearls, true);
        ItemStack stack = new ItemStack(Items.ENDER_PEARL, 32);
        helper.assertTrue(ItemTransferHelperImpl.insertItem(pearls, stack, true).getCount() == 16
                && ItemTransferHelperImpl.insertItem(pearls, stack, false).getCount() == 16, "Item limit ignored");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctLegacyContentsStayExtractable(GameTestHelper helper) {
        ItemStackTransfer old = new ItemStackTransfer(2);
        old.setStackInSlot(0, iron(4));
        old.setStackInSlot(1, iron(8));
        ItemStackTransfer storage = new ItemStackTransfer(2);
        CDItemTransfer.setDistinctItems(storage, true);
        storage.deserializeNBT(old.serializeNBT());
        helper.assertTrue(ItemStack.matches(storage.getStackInSlot(0), iron(4))
                && ItemStack.matches(storage.getStackInSlot(1), iron(8)), "Loading changed legacy stacks");
        helper.assertTrue(ItemStack.matches(storage.extractItem(1, 8, false), iron(8))
                && storage.insertItem(0, iron(60), false).isEmpty(), "Cannot extract and refill legacy inventory");
        helper.succeed();
    }

    private static ModularUIContainer furnaceMenu(Player player, ItemStackTransfer input, ItemStackTransfer other) {
        ModularUI ui = new ModularUI(100, 54, IUIHolder.EMPTY, player);
        other.setStackInSlot(0, new ItemStack(Items.GOLD_INGOT));
        ui.widget(new SlotWidget(other, 0, 0, 18));
        ui.widget(new SlotWidget(input, 0, 0, 0));
        ui.widget(new SlotWidget(input, 1, 18, 0));
        ui.widget(new SlotWidget(new ItemStackTransfer(iron(64)), 0, 0, 36).setLocationInfo(true, false));
        ui.initWidgets();
        return new ModularUIContainer(ui, 1);
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctShiftClickPrediction(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStackTransfer server = new ItemStackTransfer(2);
        ItemStackTransfer client = new ItemStackTransfer(2);
        ItemStackTransfer unrelated = new ItemStackTransfer(2);
        CDItemTransfer.setDistinctItems(server, true);
        server.setStackInSlot(0, iron(58));
        client.setStackInSlot(0, iron(58));
        ModularUIContainer source = furnaceMenu(player, server, new ItemStackTransfer(2));
        ModularUIContainer preview = furnaceMenu(player, client, unrelated);
        helper.assertTrue(preview.getSlot(2).mayPlace(iron(1)), "Unsynced client should reproduce the mismatch");
        source.setSynchronizer(new ContainerSynchronizer() {
            @Override
            public void sendInitialData(AbstractContainerMenu menu, NonNullList<ItemStack> stacks,
                                        ItemStack carried, int[] data) {
                helper.assertTrue(data.length == 2, "Expected one data slot per multi-slot inventory");
                for (int i = 0; i < data.length; i++) preview.setData(i, data[i]);
            }

            @Override
            public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
                preview.setData(id, value);
            }

            // Deliberately withhold authoritative slot corrections to check prediction itself.
            @Override public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {}
            @Override public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {}
        });
        helper.assertTrue(!CDItemTransfer.isDistinctItems(unrelated) && !preview.getSlot(2).mayPlace(iron(1)),
                "Menu open did not apply the rule to the correct inventory");
        preview.quickMoveStack(player, 3);
        helper.assertTrue(ItemStack.matches(client.getStackInSlot(0), iron(64))
                && client.getStackInSlot(1).isEmpty() && ItemStack.matches(preview.getSlot(3).getItem(), iron(58)),
                "Client prediction should move only six before any server correction");
        CDItemTransfer.setDistinctItems(server, false);
        source.broadcastChanges();
        helper.assertTrue(!CDItemTransfer.isDistinctItems(client), "Changed rule was not synchronized");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void distinctGuiAndQuickMove(GameTestHelper helper) {
        ItemStackTransfer storage = limitedStorage();
        var first = new SlotWidget(storage, 0, 0, 0).getHandler();
        var second = new SlotWidget(storage, 1, 18, 0).getHandler();
        helper.assertTrue(second.mayPlace(iron(1)), "Manual placement must allow either empty slot");
        ItemStack incoming = iron(64);
        ModularUIContainer.mergeItemStack(incoming, List.of(first, second), true);
        helper.assertTrue(incoming.getCount() == 56 && !first.hasItem() && !second.hasItem(),
                "Quick move counted two empty slots");
        storage.setStackInSlot(1, iron(10));
        helper.assertTrue(!first.mayPlace(iron(1)) && second.mayPlace(iron(1)), "Wrong GUI placement rules");
        for (boolean simulate : new boolean[]{true, false}) {
            incoming = iron(64);
            ModularUIContainer.mergeItemStack(incoming, List.of(first, second), simulate);
            helper.assertTrue(incoming.getCount() == 62 && !first.hasItem()
                    && second.getItem().getCount() == (simulate ? 10 : 12), "Shift-click must transfer only two");
        }
        storage.setStackInSlot(0, iron(2));
        helper.assertTrue(!first.mayPlace(iron(1)) && !second.mayPlace(iron(1)),
                "Do not merge into legacy duplicates until one is removed");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void importRefundsRemainderAndChargesOnlyAcceptedItems(GameTestHelper helper) {
        helper.setBlock(BARREL, Blocks.BARREL);
        BarrelBlockEntity barrel = (BarrelBlockEntity) helper.getBlockEntity(BARREL);
        barrel.setItem(0, iron(64));
        barrel.setItem(1, new ItemStack(Items.GOLD_INGOT, 64));
        ItemStackTransfer target = new ItemStackTransfer(2);
        target.setStackInSlot(0, iron(58));
        // The empty slot sees 58 during simulation, but sees 64 after the real first insert.
        target.setFilter(stack -> !stack.is(Items.IRON_INGOT) || target.getStackInSlot(0).getCount() < 64);
        helper.assertTrue(ItemTransferHelperImpl.insertItem(target, iron(64), true).isEmpty(),
                "Test setup must overestimate iron capacity");
        ItemTransferHelperImpl.importToTarget(target, 64, stack -> true,
                helper.getLevel(), helper.absolutePos(BARREL), null);
        helper.assertTrue(ItemStack.matches(barrel.getItem(0), iron(58))
                && ItemStack.matches(target.getStackInSlot(0), iron(64)), "Lost iron or NBT on refund");
        helper.assertTrue(ItemStack.matches(target.getStackInSlot(1), new ItemStack(Items.GOLD_INGOT, 58))
                && barrel.getItem(1).getCount() == 6, "Six accepted iron must leave 58 transfer budget");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void exportRefundsToOtherSlot(GameTestHelper helper) {
        checkExport(helper, false);
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void exportDropsRejectedRefundOnMachineSide(GameTestHelper helper) {
        checkExport(helper, true);
    }

    private static void checkExport(GameTestHelper helper, boolean refuseAll) {
        helper.setBlock(BARREL, Blocks.BARREL);
        BarrelBlockEntity barrel = (BarrelBlockEntity) helper.getBlockEntity(BARREL);
        for (int i = 1; i < barrel.getContainerSize(); i++) {
            barrel.setItem(i, new ItemStack(Items.STONE, 64));
        }
        ItemStackTransfer source = new ItemStackTransfer(2) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate, boolean notifyChanges) {
                // Reduce destination capacity between simulation and actual insertion.
                if (!simulate && slot == 0) barrel.setItem(0, iron(58));
                return super.extractItem(slot, amount, simulate, notifyChanges);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate, boolean notifyChanges) {
                if (slot == 0 || refuseAll) return stack;
                return super.insertItem(slot, stack, simulate, notifyChanges);
            }
        };
        source.setStackInSlot(0, iron(64));
        BlockPos destination = helper.absolutePos(BARREL);
        Direction face = Direction.EAST;
        ItemTransferHelperImpl.exportToTarget(source, 64, stack -> true, helper.getLevel(), destination, face);
        helper.assertTrue(source.getStackInSlot(0).isEmpty() && ItemStack.matches(barrel.getItem(0), iron(64)),
                "Expected exactly six iron to reach the barrel");
        int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(destination.relative(face)))
                .stream().map(ItemEntity::getItem).filter(stack -> ItemStack.isSameItemSameTags(stack, iron(1)))
                .mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(refuseAll ? source.getStackInSlot(1).isEmpty() && dropped == 58
                : ItemStack.matches(source.getStackInSlot(1), iron(58)) && dropped == 0,
                "Refund should go to the second slot, or drop on the machine side if rejected");
        helper.succeed();
    }
}
