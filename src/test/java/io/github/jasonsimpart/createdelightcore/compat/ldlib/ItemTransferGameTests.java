package io.github.jasonsimpart.createdelightcore.compat.ldlib;

import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.item.forge.ItemTransferHelperImpl;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class ItemTransferGameTests {
    private static final BlockPos BARREL = new BlockPos(1, 1, 1);

    private static ItemStack iron(int count) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT, count);
        stack.getOrCreateTag().putBoolean("transfer_marker", true);
        return stack;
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
