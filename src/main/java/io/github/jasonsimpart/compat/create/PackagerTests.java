package io.github.jasonsimpart.compat.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@PrefixGameTestTemplate(false)
public final class PackagerTests {
    private PackagerTests() {
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void rejectOverflowWithoutConsumingPackage(GameTestHelper helper) {
        BlockPos pos = placePackager(helper);
        ChestBlockEntity chest = helper.getBlockEntity(pos.below());
        PackagerBlockEntity packager = helper.getBlockEntity(pos);
        PackagerItemHandler handler = new PackagerItemHandler(packager);

        ItemStack overflow = packageAt(81);
        ItemStack snapshot = overflow.copy();
        for (boolean simulate : new boolean[]{true, false}) {
            ItemStack remainder = handler.insertItem(0, overflow, simulate);
            helper.assertTrue(ItemStack.matches(snapshot, remainder) && ItemStack.matches(snapshot, overflow),
                    "The whole oversized package must stay with the sender");
            helper.assertTrue(chest.isEmpty(), "Overflow must not partially unpack");
        }

        ItemStack sparse = packageAt(PackageItem.SLOTS);
        var decoded = PackageItem.getContents(sparse);
        helper.assertTrue(decoded.getSlots() == 10 && decoded.getStackInSlot(0).isEmpty()
                && decoded.getStackInSlot(9).getCount() == 7, "Preserve the tenth slot without compacting gaps");
        chest.setItem(0, new ItemStack(Items.DIAMOND, 58));
        for (int i = 1; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        ItemStack before = sparse.copy();
        for (boolean simulate : new boolean[]{true, false}) {
            helper.assertTrue(ItemStack.matches(before, handler.insertItem(0, sparse, simulate))
                    && ItemStack.matches(before, sparse) && chest.countItem(Items.DIAMOND) == 58,
                    "Six free spaces cannot accept seven diamonds");
        }
        chest.clearContent();
        helper.assertTrue(handler.insertItem(0, sparse, true).isEmpty() && chest.isEmpty()
                && ItemStack.matches(before, sparse), "Simulation must not change the package or chest");
        helper.assertTrue(handler.insertItem(0, sparse, false).isEmpty() && chest.countItem(Items.DIAMOND) == 7,
                "The tenth slot must unpack exactly once");
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void standardPackageKeepsNineSlots(GameTestHelper helper) {
        BlockPos pos = placePackager(helper);
        ChestBlockEntity chest = helper.getBlockEntity(pos.below());
        PackagerBlockEntity packager = helper.getBlockEntity(pos);
        PackagerItemHandler handler = new PackagerItemHandler(packager);
        helper.assertTrue(PackageItem.getContents(packageAt(0)).getSlots() == PackageItem.SLOTS,
                "Small packages retain the standard capacity");
        ItemStack valid = packageAt(PackageItem.SLOTS - 1);
        helper.assertTrue(handler.insertItem(0, valid, true).isEmpty() && chest.isEmpty(),
                "Simulating the last valid slot must succeed without moving items");
        helper.assertTrue(handler.insertItem(0, valid, false).isEmpty() && chest.countItem(Items.DIAMOND) == 7,
                "The last valid slot must unpack exactly once");
        helper.succeed();
    }

    private static BlockPos placePackager(GameTestHelper helper) {
        BlockPos pos = new BlockPos(5, 3, 5);
        helper.setBlock(pos.below(), Blocks.CHEST);
        helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:packager"))
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        return pos;
    }

    private static ItemStack packageAt(int slot) {
        List<ItemStack> slots = new ArrayList<>(Collections.nCopies(slot, ItemStack.EMPTY));
        slots.add(new ItemStack(Items.DIAMOND, 7));
        ItemStack box = PackageItem.containing(List.of());
        box.set(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.fromItems(slots));
        return box;
    }
}
