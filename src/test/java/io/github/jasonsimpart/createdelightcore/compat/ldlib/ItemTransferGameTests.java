package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.modular.ModularUIContainer;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.misc.ItemTransferList;
import com.lowdragmc.lowdraglib.side.item.ItemTransferHelper;
import com.lowdragmc.lowdraglib.side.item.forge.ItemTransferHelperImpl;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.content.util.QualityFoodUtil;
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

    private static ItemStack goldApple(int count) {
        ItemStack stack = new ItemStack(Items.APPLE, count);
        QualityUtils.applyQuality(stack, Quality.GOLD);
        return stack;
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void nonDistinctCopyPreservesCustomSlotLimitsAndFilter(GameTestHelper helper) {
        ItemStackTransfer source = new ItemStackTransfer(2) {
            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? 1 : 12;
            }
        };
        source.setFilter(stack -> !stack.is(Items.COAL));
        helper.assertTrue(!CDItemTransfer.isDistinctItems(source), "Source must remain non-distinct");
        ItemStackTransfer snap = CDItemTransfer.snapshot(source);
        ItemStackTransfer snap2 = snap.copy();
        helper.assertTrue(!CDItemTransfer.isDistinctItems(snap) && snap.getSlotLimit(0) == 1 && snap.getSlotLimit(1) == 12,
                "Snapshot lost non-distinct custom slot limits");
        helper.assertTrue(!CDItemTransfer.isDistinctItems(snap2) && snap2.getSlotLimit(0) == 1 && snap2.getSlotLimit(1) == 12,
                "Second copy lost non-distinct custom slot limits");
        helper.assertTrue(!snap.isItemValid(0, new ItemStack(Items.COAL)), "Snapshot lost filter");
        helper.assertTrue(!CDItemTransfer.canInsertAll(source, List.of(new ItemStack(Items.COAL))),
                "Filtered item must be rejected");
        helper.assertTrue(!CDItemTransfer.canInsertAll(source, List.of(iron(14))),
                "Amount exceeding combined custom limits (1 + 12 = 13) must be rejected");
        helper.assertTrue(CDItemTransfer.canInsertAll(source, List.of(iron(1), iron(12))),
                "Exact fit across custom limits must succeed");
        helper.assertTrue(source.getStackInSlot(0).isEmpty() && source.getStackInSlot(1).isEmpty(),
                "canInsertAll must not mutate source storage");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void moveSlotCoversEmptyFullPartialAndNoSideEffectOnReject(GameTestHelper helper) {
        ItemStackTransfer source = new ItemStackTransfer(1);
        ItemStackTransfer target = new ItemStackTransfer(1);
        source.setStackInSlot(0, iron(20));

        // 空仓全量搬运
        CDItemTransfer.SlotMoveResult emptyMove = CDItemTransfer.moveSlot(source, 0, 20, target, false);
        helper.assertTrue(emptyMove.extracted() == 20 && emptyMove.accepted() == 20
                && emptyMove.refunded() == 0 && !emptyMove.hasUnreturnedRemainder()
                && source.getStackInSlot(0).isEmpty() && ItemStack.matches(target.getStackInSlot(0), iron(20)),
                "Empty target move mismatch");

        // 满仓 0 搬运且无副作用
        target.setStackInSlot(0, iron(64));
        source.setStackInSlot(0, iron(10));
        CDItemTransfer.SlotMoveResult fullMove = CDItemTransfer.moveSlot(source, 0, 10, target, true);
        helper.assertTrue(fullMove.extracted() == 0 && fullMove.accepted() == 0 && !fullMove.hasUnreturnedRemainder()
                && ItemStack.matches(source.getStackInSlot(0), iron(10))
                && ItemStack.matches(target.getStackInSlot(0), iron(64)),
                "Full target must reject with zero side effects");

        // 部分容量：allowPartial=false 拒绝且源/目标不变
        target.setStackInSlot(0, iron(58));
        CDItemTransfer.SlotMoveResult rejectPartial = CDItemTransfer.moveSlot(source, 0, 10, target, false);
        helper.assertTrue(rejectPartial.extracted() == 0 && rejectPartial.accepted() == 0
                && ItemStack.matches(source.getStackInSlot(0), iron(10))
                && ItemStack.matches(target.getStackInSlot(0), iron(58)),
                "Non-partial move must reject partial capacity");

        // 部分容量：allowPartial=true 精确搬运 6 个并守恒
        CDItemTransfer.SlotMoveResult partialMove = CDItemTransfer.moveSlot(source, 0, 10, target, true);
        helper.assertTrue(partialMove.extracted() == 6 && partialMove.accepted() == 6
                && partialMove.refunded() == 0 && !partialMove.hasUnreturnedRemainder()
                && ItemStack.matches(source.getStackInSlot(0), iron(4))
                && ItemStack.matches(target.getStackInSlot(0), iron(64)),
                "Partial move must conserve total items (4 + 64 = 68)");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void moveSlotWithTransformMatchesSimulatedNbt(GameTestHelper helper) {
        // 场景 A：输出 9 槽满且含 54 个无星苹果，模拟使用去星副本应匹配并精确磨出 10 个
        ItemStackTransfer source = new ItemStackTransfer(1);
        ItemStackTransfer outputPlain = new ItemStackTransfer(9);
        source.setStackInSlot(0, goldApple(64));
        for (int i = 0; i < 8; i++) outputPlain.setStackInSlot(i, new ItemStack(Items.COBBLESTONE, 64));
        outputPlain.setStackInSlot(8, new ItemStack(Items.APPLE, 54));

        CDItemTransfer.SlotMoveResult movedPlain = CDItemTransfer.moveSlot(
                source, 0, 64, outputPlain, QualityFoodUtil::stripQualityCopy, true);
        helper.assertTrue(movedPlain.extracted() == 10 && movedPlain.accepted() == 10
                && !movedPlain.hasUnreturnedRemainder()
                && ItemStack.matches(outputPlain.getStackInSlot(8), new ItemStack(Items.APPLE, 64))
                && QualityUtils.getQuality(outputPlain.getStackInSlot(8)) == Quality.NONE
                && source.getStackInSlot(0).getCount() == 54
                && QualityUtils.getQuality(source.getStackInSlot(0)) == Quality.GOLD,
                "Plain output must accept exactly 10 stripped apples while preserving 54 gold apples in source");

        // 场景 B：输出 9 槽满且含 54 个金星苹果，模拟使用去星副本必须判定不可堆叠且源槽金星完好
        ItemStackTransfer sourceB = new ItemStackTransfer(1);
        ItemStackTransfer outputGold = new ItemStackTransfer(9);
        sourceB.setStackInSlot(0, goldApple(64));
        for (int i = 0; i < 8; i++) outputGold.setStackInSlot(i, new ItemStack(Items.COBBLESTONE, 64));
        outputGold.setStackInSlot(8, goldApple(54));

        CDItemTransfer.SlotMoveResult movedGold = CDItemTransfer.moveSlot(
                sourceB, 0, 64, outputGold, QualityFoodUtil::stripQualityCopy, true);
        helper.assertTrue(movedGold.extracted() == 0 && movedGold.accepted() == 0
                && !movedGold.hasUnreturnedRemainder()
                && sourceB.getStackInSlot(0).getCount() == 64
                && QualityUtils.getQuality(sourceB.getStackInSlot(0)) == Quality.GOLD
                && outputGold.getStackInSlot(8).getCount() == 54
                && QualityUtils.getQuality(outputGold.getStackInSlot(8)) == Quality.GOLD,
                "Gold output must reject stripped apples with zero side effects");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void moveSlotRefundsOrReturnsRemainderOnMidExecutionCapacityDrop(GameTestHelper helper) {
        // 情况 1：余量可退回源容器（且保持金星 NBT）
        ItemStackTransfer target1 = new ItemStackTransfer(1);
        ItemStackTransfer source1 = new ItemStackTransfer(2) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate, boolean notifyChanges) {
                if (!simulate && slot == 0) target1.setStackInSlot(0, new ItemStack(Items.APPLE, 58));
                return super.extractItem(slot, amount, simulate, notifyChanges);
            }
        };
        source1.setStackInSlot(0, goldApple(64));
        CDItemTransfer.SlotMoveResult res1 = CDItemTransfer.moveSlot(
                source1, 0, 64, target1, QualityFoodUtil::stripQualityCopy, true);
        helper.assertTrue(res1.extracted() == 64 && res1.accepted() == 6 && res1.refunded() == 58
                && !res1.hasUnreturnedRemainder()
                && ItemStack.matches(target1.getStackInSlot(0), new ItemStack(Items.APPLE, 64))
                && source1.getStackInSlot(0).getCount() == 58
                && QualityUtils.getQuality(source1.getStackInSlot(0)) == Quality.GOLD,
                "Refunded remainder must restore original gold apples to source slot");

        // 情况 2：源容器拒收退回，余量通过 unreturnedRemainder 返回并安全掉落
        ItemStackTransfer target2 = new ItemStackTransfer(1);
        ItemStackTransfer source2 = new ItemStackTransfer(1) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate, boolean notifyChanges) {
                if (!simulate && slot == 0) target2.setStackInSlot(0, new ItemStack(Items.APPLE, 58));
                return super.extractItem(slot, amount, simulate, notifyChanges);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate, boolean notifyChanges) {
                return stack;
            }
        };
        source2.setStackInSlot(0, goldApple(64));
        CDItemTransfer.SlotMoveResult res2 = CDItemTransfer.moveSlot(
                source2, 0, 64, target2, QualityFoodUtil::stripQualityCopy, true);
        helper.assertTrue(res2.extracted() == 64 && res2.accepted() == 6 && res2.refunded() == 0
                && res2.unreturnedRemainder().getCount() == 58
                && QualityUtils.getQuality(res2.unreturnedRemainder()) == Quality.GOLD
                && source2.getStackInSlot(0).isEmpty()
                && ItemStack.matches(target2.getStackInSlot(0), new ItemStack(Items.APPLE, 64)),
                "Rejected refund must be returned as original gold apples in unreturnedRemainder");

        BlockPos dropPos = helper.absolutePos(BARREL);
        CDItemTransfer.dropRemainder(helper.getLevel(), dropPos, res2.unreturnedRemainder());
        int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(dropPos))
                .stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(Items.APPLE) && QualityUtils.getQuality(stack) == Quality.GOLD)
                .mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(dropped == 58, "Dropped gold apples must equal unreturnedRemainder (58)");
        helper.succeed();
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
