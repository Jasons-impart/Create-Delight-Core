package io.github.jasonsimpart.compat.create;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerItemHandler;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@PrefixGameTestTemplate(false)
public final class PackagerTests {
    private static final BlockPos SAW_POS = new BlockPos(5, 3, 5);
    private static final Item[] DISTINCT_ITEMS = {
            Items.DIAMOND, Items.IRON_INGOT, Items.GOLD_INGOT, Items.EMERALD,
            Items.LAPIS_LAZULI, Items.REDSTONE, Items.COAL, Items.COPPER_INGOT,
            Items.NETHERITE_INGOT, Items.QUARTZ, Items.AMETHYST_SHARD, Items.IRON_NUGGET,
            Items.GOLD_NUGGET, Items.FLINT, Items.BRICK, Items.CLAY_BALL,
            Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS, Items.GLOWSTONE_DUST, Items.BLAZE_POWDER,
            Items.GUNPOWDER, Items.SUGAR, Items.PAPER, Items.BOOK,
            Items.STICK, Items.STRING, Items.FEATHER, Items.LEATHER,
            Items.BONE, Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.SLIME_BALL,
            Items.EGG, Items.WHEAT, Items.CARROT, Items.POTATO,
            Items.BEETROOT, Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES
    };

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
        for (boolean simulate : new boolean[]{true, false}) {
            helper.assertTrue(!packager.unwrapBox(overflow, simulate),
                    "Direct useItemOn unpacking must reject an oversized package, simulate=" + simulate);
            helper.assertTrue(ItemStack.matches(snapshot, overflow) && chest.isEmpty(),
                    "A rejected direct unpack must leave the package and target inventory untouched");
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

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void sawRefusesOversizedPackageAndEjectsIt(GameTestHelper helper) throws Exception {
        SawBlockEntity saw = placeSaw(helper);
        List<ItemStack> contents = new ArrayList<>();
        for (int i = 0; i < 32; i++) contents.add(new ItemStack(DISTINCT_ITEMS[i]));
        ItemStack box = packageOf(contents);
        ItemStack snapshot = box.copy();
        saw.inventory.setStackInSlot(0, box);
        saw.inventory.appliedRecipe = false;
        saw.inventory.remainingTime = 4f;
        saw.tick();
        helper.assertTrue(ItemStack.matches(snapshot, saw.inventory.getStackInSlot(0)),
                "An oversized package must stay intact in slot 0");
        for (int slot = 1; slot < saw.inventory.getSlots(); slot++) {
            helper.assertTrue(saw.inventory.getStackInSlot(slot).isEmpty(),
                    "A refused package must not partially unpack into slot " + slot);
        }
        helper.assertTrue(saw.inventory.appliedRecipe && saw.inventory.remainingTime > 0f,
                "tick must advance the recipe state instead of re-invoking applyRecipe every tick");
        saw.inventory.remainingTime = 0f;
        saw.tick();
        helper.assertTrue(saw.inventory.isEmpty(), "The saw must eject the refused package, not destroy it");
        // NeoForge replaces dropped package ItemEntities with Create's PackageEntity
        // on the next tick (EntityJoinLevelEvent + deferred TickTask).
        helper.runAfterDelay(2, () -> {
            AABB area = new AABB(helper.absolutePos(SAW_POS)).inflate(4.0);
            boolean ejected = !helper.getLevel().getEntitiesOfClass(PackageEntity.class, area,
                    entity -> ItemStack.matches(entity.getBox(), snapshot)).isEmpty();
            helper.assertTrue(ejected, "The intact package must be ejected as a PackageEntity unchanged");
            helper.succeed();
        });
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void sawUnpacksRawSlotsThatMergeIntoCapacity(GameTestHelper helper) throws Exception {
        SawBlockEntity saw = placeSaw(helper);
        List<ItemStack> contents = new ArrayList<>();
        for (int i = 0; i < 40; i++) contents.add(new ItemStack(Items.DIAMOND));
        saw.inventory.setStackInSlot(0, packageOf(contents));
        saw.inventory.appliedRecipe = false;
        saw.inventory.remainingTime = 4f;
        saw.tick();
        helper.assertTrue(saw.inventory.getStackInSlot(0).isEmpty()
                        && saw.inventory.getStackInSlot(1).is(Items.DIAMOND)
                        && saw.inventory.getStackInSlot(1).getCount() == 40,
                "Forty raw slots merging into one stack must still unpack");
        for (int slot = 2; slot < saw.inventory.getSlots(); slot++) {
            helper.assertTrue(saw.inventory.getStackInSlot(slot).isEmpty(),
                    "Unexpected leftover in saw slot " + slot);
        }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void sawUnpacksExactlyThirtyOneEntries(GameTestHelper helper) throws Exception {
        SawBlockEntity saw = placeSaw(helper);
        List<ItemStack> contents = new ArrayList<>();
        for (int i = 0; i < 31; i++) contents.add(new ItemStack(DISTINCT_ITEMS[i]));
        saw.inventory.setStackInSlot(0, packageOf(contents));
        saw.inventory.appliedRecipe = false;
        saw.inventory.remainingTime = 4f;
        saw.tick();
        helper.assertTrue(saw.inventory.getStackInSlot(0).isEmpty(), "The package must be unpacked");
        for (int i = 0; i < 31; i++) {
            ItemStack unpacked = saw.inventory.getStackInSlot(i + 1);
            helper.assertTrue(unpacked.is(DISTINCT_ITEMS[i]) && unpacked.getCount() == 1,
                    "Missing unpacked package entry " + i);
        }
        helper.succeed();
    }

    @GameTest(template = "mbd_single", templateNamespace = "createdelightcore")
    public static void repackagerKeepsRecipePatternsBeyondNineSlots(GameTestHelper helper) {
        for (int size : new int[]{9, 16, 25}) {
            List<BigItemStack> pattern = new ArrayList<>();
            InventorySummary summary = new InventorySummary();
            for (int i = 0; i < size; i++) {
                ItemStack stack = new ItemStack(DISTINCT_ITEMS[i]);
                pattern.add(new BigItemStack(stack.copy(), 1));
                summary.add(stack.copy(), 1);
            }
            List<BigItemStack> packages = runRepackBasedOnRecipes(summary,
                    PackageOrderWithCrafts.singleRecipe(pattern), "test", RandomSource.create(1L));
            helper.assertTrue(packages.size() == 1, "One recipe package expected for pattern size " + size);
            ItemStack box = packages.getFirst().stack;
            var decoded = PackageItem.getContents(box);
            int expectedSlots = Math.max(9, size);
            helper.assertTrue(decoded.getSlots() == expectedSlots,
                    "Pattern size " + size + " must allocate " + expectedSlots + " slots, got " + decoded.getSlots());
            for (int i = 0; i < size; i++) {
                helper.assertTrue(ItemStack.isSameItemSameComponents(decoded.getStackInSlot(i), pattern.get(i).stack),
                        "Recipe stack " + i + " missing for pattern size " + size);
            }
            var context = PackageItem.getOrderContext(box);
            helper.assertTrue(context != null && context.orderedCrafts().size() == 1
                            && context.orderedCrafts().getFirst().pattern().stacks().size() == size,
                    "Recipe order context must keep all " + size + " entries");
        }
        List<BigItemStack> largePattern = new ArrayList<>();
        for (int i = 0; i < 100; i++) largePattern.add(new BigItemStack(new ItemStack(Items.DIAMOND), 1));
        InventorySummary largeSummary = new InventorySummary();
        largeSummary.add(new ItemStack(Items.DIAMOND), 100);
        PackageOrderWithCrafts largeOrder = PackageOrderWithCrafts.singleRecipe(largePattern);
        List<BigItemStack> largePackages = runRepackBasedOnRecipes(largeSummary,
                largeOrder, "test", RandomSource.create(2L));
        helper.assertTrue(largePackages.isEmpty(),
                "A 100-entry recipe pattern must fail closed instead of packing a truncated 81-slot package");
        helper.assertTrue(largeSummary.getTotalCount() == 100
                        && largeSummary.getCountOf(new ItemStack(Items.DIAMOND)) == 100,
                "A rejected recipe pattern must return before debiting the summary");

        // repack(int, RandomSource) has no summary parameter: it rebuilds the summary from
        // collected package fragments and only reads the order context when its ordered
        // stacks are non-empty. Feed it the same 100 diamonds plus the oversized recipe.
        List<ItemStack> fragmentContents = new ArrayList<>();
        List<BigItemStack> orderedStacks = new ArrayList<>();
        for (BigItemStack summaryStack : largeSummary.getStacks()) {
            orderedStacks.add(new BigItemStack(summaryStack.stack.copy(), summaryStack.count));
            int remaining = summaryStack.count;
            while (remaining > 0) {
                int count = Math.min(summaryStack.stack.getMaxStackSize(), remaining);
                fragmentContents.add(summaryStack.stack.copyWithCount(count));
                remaining -= count;
            }
        }
        PackageOrderWithCrafts fallbackOrder = new PackageOrderWithCrafts(
                new PackageOrder(orderedStacks), largeOrder.orderedCrafts());
        ItemStack fragment = packageOf(fragmentContents);
        PackageItem.setOrder(fragment, 1, 0, true, 0, true, fallbackOrder);
        TestRepackager repackager = new TestRepackager();
        helper.assertTrue(repackager.addPackageFragment(fragment) == 1,
                "The order fragment must complete its order");
        List<BigItemStack> repacked = repackager.repack(1, RandomSource.create(3L));
        helper.assertTrue(!repacked.isEmpty(), "Fallback chunking must still produce packages");
        int packedDiamonds = 0;
        for (BigItemStack packed : repacked) {
            var contents = PackageItem.getContents(packed.stack);
            helper.assertTrue(contents.getSlots() <= PackageItem.SLOTS,
                    "Fallback packages must stay within the standard 9-slot capacity");
            for (int slot = 0; slot < contents.getSlots(); slot++) {
                ItemStack content = contents.getStackInSlot(slot);
                if (!content.isEmpty()) {
                    helper.assertTrue(content.is(Items.DIAMOND), "Only diamonds should be packed");
                    packedDiamonds += content.getCount();
                }
            }
        }
        helper.assertTrue(packedDiamonds == 100,
                "Fallback packing must preserve all 100 diamonds, got " + packedDiamonds);
        helper.succeed();
    }

    private static SawBlockEntity placeSaw(GameTestHelper helper) throws Exception {
        helper.setBlock(SAW_POS, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_saw"))
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        SawBlockEntity saw = helper.getBlockEntity(SAW_POS);
        saw.setSpeed(64f);
        KineticBlockEntity.class.getField("updateSpeed").setBoolean(saw, false);
        var validationCountdown = KineticBlockEntity.class.getDeclaredField("validationCountdown");
        validationCountdown.setAccessible(true);
        validationCountdown.setInt(saw, 1000);
        return saw;
    }

    private static List<BigItemStack> runRepackBasedOnRecipes(InventorySummary summary,
                                                              PackageOrderWithCrafts order,
                                                              String address,
                                                              RandomSource random) {
        return new TestRepackager().repackRecipes(summary, order, address, random);
    }

    private static final class TestRepackager extends PackageRepackageHelper {
        List<BigItemStack> repackRecipes(InventorySummary summary, PackageOrderWithCrafts order,
                                         String address, RandomSource random) {
            return repackBasedOnRecipes(summary, order, address, random);
        }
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
        return packageOf(slots);
    }

    private static ItemStack packageOf(List<ItemStack> contents) {
        ItemStack box = PackageItem.containing(List.of());
        box.set(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.fromItems(contents));
        return box;
    }
}
