package io.github.jasonsimpart.content.block;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.registry.ModBlocks;
import io.github.jasonsimpart.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.List;

@PrefixGameTestTemplate(false)
public final class CropBehaviorTests {
    private static final String TEMPLATE = "mbd_single";
    private static final BlockPos CROP_POS = new BlockPos(8, 2, 8);

    private CropBehaviorTests() {
    }

    @GameTest(batch = "crop_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 40)
    public static void cropRegistryIdentity(GameTestHelper helper) {
        FourStageCropBlock gray = ModBlocks.GRAYCOTTON.get();
        FourStageCropBlock artemisia = ModBlocks.ARTEMISIA_ARGYI.get();
        helper.assertTrue(FourStageCropBlock.AGE == BlockStateProperties.AGE_3, "FourStageCropBlock.AGE must be AGE_3");
        helper.assertTrue(FourStageCropBlock.MAX_AGE == 3, "FourStageCropBlock.MAX_AGE must be 3");
        helper.assertTrue(gray.getAgeProperty() == FourStageCropBlock.AGE, "graycotton age property");
        helper.assertTrue(artemisia.getAgeProperty() == FourStageCropBlock.AGE, "artemisia_argyi age property");
        helper.assertTrue(gray.getMaxAge() == FourStageCropBlock.MAX_AGE, "graycotton max age");
        helper.assertTrue(artemisia.getMaxAge() == FourStageCropBlock.MAX_AGE, "artemisia_argyi max age");
        helper.assertTrue(gray.asItem() == ModItems.GRAYCOTTON_SEED.get(), "graycotton block asItem must be the seed item");
        helper.assertTrue(artemisia.asItem() == ModItems.ARTEMISIA_ARGYI_SEED.get(), "artemisia_argyi block asItem must be the seed item");
        helper.assertTrue(gray.asItem() != ModItems.GRAYCOTTON.get(), "graycotton block asItem must differ from the harvested item");
        helper.assertTrue(artemisia.asItem() != ModItems.MUGWORT.get(), "artemisia_argyi block asItem must differ from the harvested item");
        helper.assertTrue(gray.getBaseSeedId() == ModItems.GRAYCOTTON_SEED.get(), "graycotton base seed");
        helper.assertTrue(artemisia.getBaseSeedId() == ModItems.ARTEMISIA_ARGYI_SEED.get(), "artemisia_argyi base seed");
        helper.assertTrue(ModItems.GRAYCOTTON_SEED.get() instanceof ItemNameBlockItem, "graycotton_seed must be an ItemNameBlockItem");
        helper.assertTrue(ModItems.ARTEMISIA_ARGYI_SEED.get() instanceof ItemNameBlockItem, "artemisia_argyi_seed must be an ItemNameBlockItem");
        helper.assertTrue(((BlockItem) ModItems.GRAYCOTTON_SEED.get()).getBlock() == gray, "graycotton_seed must reference graycotton block");
        helper.assertTrue(((BlockItem) ModItems.ARTEMISIA_ARGYI_SEED.get()).getBlock() == artemisia, "artemisia_argyi_seed must reference artemisia_argyi block");
        helper.assertTrue(!(ModItems.GRAYCOTTON.get() instanceof BlockItem), "graycotton harvested item must not be a BlockItem");
        helper.assertTrue(!(ModItems.MUGWORT.get() instanceof BlockItem), "mugwort harvested item must not be a BlockItem");
        helper.succeed();
    }

    @GameTest(batch = "crop_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 40)
    public static void cropVoxelShapesMatchAges(GameTestHelper helper) {
        assertShapes(helper, ModBlocks.GRAYCOTTON.get(), new int[]{2, 6, 10, 14});
        assertShapes(helper, ModBlocks.ARTEMISIA_ARGYI.get(), new int[]{2, 4, 8, 12});
        helper.succeed();
    }

    @GameTest(batch = "crop_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 40)
    public static void cropBonemealAdvancesToMaxAge(GameTestHelper helper) {
        assertBonemealReachesMaxAge(helper, ModBlocks.GRAYCOTTON.get(), CROP_POS);
        assertBonemealReachesMaxAge(helper, ModBlocks.ARTEMISIA_ARGYI.get(), CROP_POS.offset(4, 0, 0));
        helper.succeed();
    }

    @GameTest(batch = "crop_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 40)
    public static void cropRuntimeLootDrops(GameTestHelper helper) {
        assertLoot(helper, ModBlocks.GRAYCOTTON.get(), "graycotton", ModItems.GRAYCOTTON_SEED.get(), ModItems.GRAYCOTTON.get(), CROP_POS);
        assertLoot(helper, ModBlocks.ARTEMISIA_ARGYI.get(), "artemisia_argyi", ModItems.ARTEMISIA_ARGYI_SEED.get(), ModItems.MUGWORT.get(), CROP_POS.offset(4, 0, 0));
        helper.succeed();
    }

    @GameTest(batch = "crop_behaviors", template = TEMPLATE, templateNamespace = "createdelightcore", timeoutTicks = 40)
    public static void cropRuntimeTagsAndCompostables(GameTestHelper helper) {
        FourStageCropBlock gray = ModBlocks.GRAYCOTTON.get();
        FourStageCropBlock artemisia = ModBlocks.ARTEMISIA_ARGYI.get();
        for (BlockState state : List.of(gray.defaultBlockState(), artemisia.defaultBlockState())) {
            helper.assertTrue(state.is(BlockTags.CROPS), "crop block must be in minecraft:crops");
            helper.assertTrue(state.is(BlockTags.BEE_GROWABLES), "crop block must be in minecraft:bee_growables");
        }

        TagKey<Item> grayCropTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/graycotton"));
        TagKey<Item> mugwortCropTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/mugwort"));
        TagKey<Item> graySeedTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "seeds/graycotton"));
        TagKey<Item> artemisiaSeedTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "seeds/artemisia_argyi"));

        ItemStack graycotton = new ItemStack(ModItems.GRAYCOTTON.get());
        ItemStack mugwort = new ItemStack(ModItems.MUGWORT.get());
        ItemStack graycottonSeed = new ItemStack(ModItems.GRAYCOTTON_SEED.get());
        ItemStack artemisiaSeed = new ItemStack(ModItems.ARTEMISIA_ARGYI_SEED.get());
        helper.assertTrue(graycotton.is(Tags.Items.CROPS), "graycotton must be in c:crops");
        helper.assertTrue(graycotton.is(grayCropTag), "graycotton must be in c:crops/graycotton");
        helper.assertTrue(mugwort.is(Tags.Items.CROPS), "mugwort must be in c:crops");
        helper.assertTrue(mugwort.is(mugwortCropTag), "mugwort must be in c:crops/mugwort");
        helper.assertTrue(graycottonSeed.is(Tags.Items.SEEDS), "graycotton_seed must be in c:seeds");
        helper.assertTrue(graycottonSeed.is(graySeedTag), "graycotton_seed must be in c:seeds/graycotton");
        helper.assertTrue(artemisiaSeed.is(Tags.Items.SEEDS), "artemisia_argyi_seed must be in c:seeds");
        helper.assertTrue(artemisiaSeed.is(artemisiaSeedTag), "artemisia_argyi_seed must be in c:seeds/artemisia_argyi");
        for (ItemStack seedStack : List.of(graycottonSeed, artemisiaSeed)) {
            helper.assertTrue(seedStack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS), "seed must be in minecraft:villager_plantable_seeds");
            helper.assertTrue(seedStack.is(ItemTags.CHICKEN_FOOD), "seed must be in minecraft:chicken_food");
        }

        assertCompostable(helper, "graycotton_seed", 0.3F);
        assertCompostable(helper, "artemisia_argyi_seed", 0.3F);
        assertCompostable(helper, "mugwort", 0.5F);
        assertCompostable(helper, "graycotton", 0.5F);
        helper.succeed();
    }

    private static void assertShapes(GameTestHelper helper, FourStageCropBlock crop, int[] heights) {
        for (int age = 0; age <= FourStageCropBlock.MAX_AGE; age++) {
            BlockState state = crop.defaultBlockState().setValue(FourStageCropBlock.AGE, age);
            VoxelShape shape = crop.getShape(state, helper.getLevel(), CROP_POS, CollisionContext.empty());
            helper.assertTrue(!shape.isEmpty(), "age " + age + " shape must not be empty");
            double expectedHeight = heights[age] / 16.0;
            helper.assertTrue(Math.abs(shape.max(Direction.Axis.Y) - expectedHeight) < 1.0E-6,
                    "age " + age + " shape height must be " + heights[age] + "/16, got " + shape.max(Direction.Axis.Y));
        }
    }

    private static void assertBonemealReachesMaxAge(GameTestHelper helper, FourStageCropBlock crop, BlockPos relativePos) {
        ServerLevel level = helper.getLevel();
        BlockPos worldPos = helper.absolutePos(relativePos);
        helper.setBlock(relativePos.below(), Blocks.FARMLAND.defaultBlockState());
        helper.setBlock(relativePos, crop.defaultBlockState().setValue(FourStageCropBlock.AGE, 0));
        int uses = 0;
        while (uses < 8) {
            BlockState state = helper.getBlockState(relativePos);
            if (crop.isMaxAge(state)) {
                break;
            }
            helper.assertTrue(crop.isValidBonemealTarget(level, worldPos, state), "immature crop must accept bonemeal at age " + crop.getAge(state));
            helper.assertTrue(crop.isBonemealSuccess(level, level.random, worldPos, state), "bonemeal must succeed for immature crop");
            int before = crop.getAge(state);
            crop.performBonemeal(level, level.random, worldPos, state);
            int after = crop.getAge(helper.getBlockState(relativePos));
            helper.assertTrue(after > before, "bonemeal must advance at least one stage, was " + before + " now " + after);
            uses++;
        }
        BlockState mature = helper.getBlockState(relativePos);
        helper.assertTrue(crop.isMaxAge(mature), "bonemeal must reach max age");
        helper.assertTrue(crop.getAge(mature) == FourStageCropBlock.MAX_AGE, "max age must be 3, got " + crop.getAge(mature));
        helper.assertTrue(uses <= FourStageCropBlock.MAX_AGE, "bonemeal must reach age 3 within 3 uses, used " + uses);
        helper.assertTrue(!crop.isValidBonemealTarget(level, worldPos, mature), "mature crop must reject bonemeal");
    }

    private static void assertLoot(GameTestHelper helper, FourStageCropBlock crop, String cropId, Item seed, Item harvest, BlockPos relativePos) {
        ServerLevel level = helper.getLevel();
        BlockPos worldPos = helper.absolutePos(relativePos);
        ResourceKey<LootTable> lootKey = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "blocks/" + cropId));
        helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(lootKey) != LootTable.EMPTY,
                cropId + " loot table must load without parse errors");
        helper.setBlock(relativePos.below(), Blocks.FARMLAND.defaultBlockState());

        BlockState immature = crop.defaultBlockState().setValue(FourStageCropBlock.AGE, 0);
        helper.setBlock(relativePos, immature);
        List<ItemStack> immatureDrops = Block.getDrops(immature, level, worldPos, null, null, ItemStack.EMPTY);
        int immatureSeeds = countItem(immatureDrops, seed);
        int immatureHarvest = countItem(immatureDrops, harvest);
        helper.assertTrue(immatureSeeds == 1, cropId + " age=0 must drop exactly 1 seed, dropped " + immatureSeeds);
        helper.assertTrue(immatureHarvest == 0, cropId + " age=0 must drop 0 harvest, dropped " + immatureHarvest);
        helper.assertTrue(totalCount(immatureDrops) == immatureSeeds, cropId + " age=0 must not drop unexpected items");

        BlockState mature = crop.defaultBlockState().setValue(FourStageCropBlock.AGE, FourStageCropBlock.MAX_AGE);
        helper.setBlock(relativePos, mature);
        List<ItemStack> matureDrops = Block.getDrops(mature, level, worldPos, null, null, ItemStack.EMPTY);
        int matureSeeds = countItem(matureDrops, seed);
        int matureHarvest = countItem(matureDrops, harvest);
        helper.assertTrue(matureSeeds >= 1, cropId + " age=3 must drop at least 1 seed, dropped " + matureSeeds);
        helper.assertTrue(matureHarvest >= 1, cropId + " age=3 must drop at least 1 harvest, dropped " + matureHarvest);
        helper.assertTrue(totalCount(matureDrops) == matureSeeds + matureHarvest, cropId + " age=3 drops must only contain seed and harvest");
    }

    private static int countItem(List<ItemStack> stacks, Item item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int totalCount(List<ItemStack> stacks) {
        int count = 0;
        for (ItemStack stack : stacks) {
            count += stack.getCount();
        }
        return count;
    }

    private static void assertCompostable(GameTestHelper helper, String path, float expectedChance) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, path));
        Compostable compostable = BuiltInRegistries.ITEM.getData(NeoForgeDataMaps.COMPOSTABLES, key);
        helper.assertTrue(compostable != null, "missing compostable data map entry for " + key.location());
        helper.assertTrue(Math.abs(compostable.chance() - expectedChance) < 1.0E-6F,
                "unexpected compost chance for " + path + ": " + compostable.chance());
    }
}
