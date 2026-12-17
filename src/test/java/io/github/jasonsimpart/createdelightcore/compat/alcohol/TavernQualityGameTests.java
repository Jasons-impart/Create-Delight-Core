package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.DrinkBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.PressingTubBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.mixology.ShakerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.container.BarrelRecipeContainer;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.PressingTubRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.serializer.BarrelRecipeSerializer;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.resources.DrinkEffectDataReloadListener;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModCreativeTabs;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.SignatureCocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.ShakerItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.CocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.util.ColorUtils;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import de.cadentem.quality_food.capability.LevelData;
import com.github.ysbbbbbb.kaleidoscopetavern.util.FluidUtils;
import de.cadentem.quality_food.config.QualityConfig;
import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelAccess;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelBatch;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernCreativeTabs;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class TavernQualityGameTests {
    @GameTestGenerator
    public static List<TestFunction> optionalCgtDeferredBarrelOutput() {
        if (!ModList.get().isLoaded("creategearsandtavern")) return List.of();
        return List.of(new TestFunction("tavern_quality", "tavernqualitygametests.cgtdeferredbarreloutput",
                "createdelightcore:humidity_regulator_empty", Rotation.NONE, 40, 0, true, helper -> {
            try {
                var barrel = barrel(helper);
                barrel.getIngredient().setStackInSlot(0, new ItemStack(Items.APPLE, 2));
                var recipe = new BarrelRecipe(id("createdelight:test/cgt_brewing_wait"),
                        NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.APPLE)),
                        ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice")),
                        Ingredient.of(ModItems.EMPTY_BOTTLE.get()), wine(), 7);
                barrel.getFluid().fill(new FluidStack(recipe.fluid(), 4000), IFluidHandler.FluidAction.EXECUTE);
                start(barrel, recipe, helper.getLevel());
                String wrapper = "com.yision.creategearsandtavern.compat.kaleidoscope.CGTKaleidoscopeBarrelFluids$";
                var fluidConstructor = Class.forName(wrapper + "BarrelFluidHandler")
                        .getDeclaredConstructor(BarrelBlockEntity.class, Direction.class);
                var itemConstructor = Class.forName(wrapper + "BarrelItemHandler")
                        .getDeclaredConstructor(BarrelBlockEntity.class, Direction.class);
                fluidConstructor.setAccessible(true);
                itemConstructor.setAccessible(true);
                var fluid = (IFluidHandler) fluidConstructor.newInstance(barrel, null);
                var items = (IItemHandler) itemConstructor.newInstance(barrel, null);
                for (int tick = 0; tick < recipe.unitTime(); tick++) {
                    helper.assertTrue(fluid.getFluidInTank(0).isEmpty()
                                    && fluid.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty()
                                    && fluid.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty()
                                    && items.getStackInSlot(0).isEmpty() && items.extractItem(0, 64, false).isEmpty(),
                            "Real CGT fluid and item wrappers expose no product before the brewing deadline");
                    barrel.tick(helper.getLevel());
                }
                helper.assertTrue(fluid.getFluidInTank(0).getAmount() == 500
                                && fluid.getTankCapacity(0) == 4000 && items.getStackInSlot(0).isEmpty(),
                        "The deadline exposes both servings in the product tank and leaves the item slot empty");
                var drained = fluid.drain(250, IFluidHandler.FluidAction.EXECUTE);
                helper.assertTrue(drained.getAmount() == 250 && QualityFoodFluidsApi.getQuality(drained) == batch(barrel).quality()
                                && fluid.getFluidInTank(0).getAmount() == 250,
                        "Completed CGT fluid extraction keeps QFF quality and consumes exactly one bottle");
                helper.assertTrue(items.extractItem(0, 1, false).isEmpty()
                                && fluid.drain(250, IFluidHandler.FluidAction.EXECUTE).getAmount() == 250,
                        "The actual CGT item wrapper cannot extract a second inventory");
                helper.assertTrue(batch(barrel) == null && fluid.getFluidInTank(0).isEmpty(),
                        "Draining a completed batch clears its state and cannot regenerate deferred output");
                helper.succeed();
            } catch (Exception exception) {
                throw new RuntimeException("Cannot exercise CGT's installed barrel wrappers", exception);
            }
        }));
    }

    @GameTestGenerator
    public static List<TestFunction> optionalCgtBottleFluidQuality() {
        if (!ModList.get().isLoaded("creategearsandtavern")) return List.of();
        return List.of(new TestFunction("tavern_quality", "tavernqualitygametests.cgtbottlefluidquality",
                "createdelightcore:humidity_regulator_empty", Rotation.NONE, 40, 0, true, helper -> {
            try {
                var conversions = Class.forName("com.yision.creategearsandtavern.content.fluids.drink.DrinkFluidConversions");
                var empty = conversions.getMethod("fromItem", ItemStack.class);
                var fill = conversions.getMethod("toItem", FluidStack.class);
                int wines = 0;
                for (var item : ForgeRegistries.ITEMS.getValues()) {
                    if (!ForgeRegistries.ITEMS.getKey(item).getNamespace().equals("kaleidoscope_tavern")) continue;
                    if (!TavernQuality.supportsQuality(new ItemStack(item))) continue;
                    wines++;
                    for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                        var bottle = TavernQuality.qualify(new ItemStack(item), quality);
                        if (item instanceof SignatureCocktailBlockItem) {
                            SignatureCocktailBlockItem.setEffects(bottle, List.of(new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 60, 0, 1)));
                            SignatureCocktailBlockItem.setColor(bottle, 0x5a6b7c);
                        }
                        var fluid = (FluidStack) empty.invoke(null, bottle);
                        helper.assertTrue(!fluid.isEmpty() && QualityFoodFluidsApi.getQuality(fluid) == quality,
                                "CGT exposes actual QFF fluid quality to tanks and pipes for " + item + " " + quality);
                        var name = fluid.getFluid().getFluidType().getDescription(fluid);
                        helper.assertTrue(name.equals(fluid.getFluid().getFluidType().getDescription()),
                                "CGT fluid names have no native aging prefix for " + item + " " + quality + ": " + name);
                        var intact = (ItemStack) fill.invoke(null, fluid.copy());
                        if (item instanceof SignatureCocktailBlockItem) {
                            helper.assertTrue(SignatureCocktailBlockItem.getEffects(intact).equals(SignatureCocktailBlockItem.getEffects(bottle))
                                            && SignatureCocktailBlockItem.getColor(intact) == 0x5a6b7c,
                                    "CGT quality bridging preserves signature cocktail effects and color");
                        }
                        var transferred = fluid.copy();
                        if (transferred.getTag() != null) transferred.getTag().remove("DrinkItemTag");
                        var restored = (ItemStack) fill.invoke(null, transferred);
                        helper.assertTrue(restored.is(item) && QualityUtils.getQuality(restored) == quality
                                        && !restored.getOrCreateTag().contains("createdelightcore:tavern_quality"),
                                "QFF root quality alone restores the same bottle without a CDC marker");
                    }
                }
                helper.assertTrue(wines == 38, "Cover 23 base wines, vinegar and all 14 cocktails in the CGT bridge");
                helper.succeed();
            } catch (ReflectiveOperationException exception) {
                throw new RuntimeException("Cannot exercise the installed CGT conversion API", exception);
            }
        }));
    }

    // Kept as a regression for the upstream QFF Forge bucket-capability fix; no CDC bucket workaround.
    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernJuiceBucketsPreserveAllQualitiesThroughTheNativeBarrel(GameTestHelper helper) {
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        boolean creative = player.getAbilities().instabuild;
        player.getAbilities().instabuild = false;
        try {
            for (String fruit : List.of("grape", "ice_grape", "gold_grape", "green_grape", "sweet_berries", "glow_berries")) {
                var fluid = ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:" + fruit + "_juice"));
                var bucketItem = ForgeRegistries.ITEMS.getValue(id("kaleidoscope_tavern:" + fruit + "_bucket"));
                for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                    player.getInventory().clearContent();
                    var qualified = QualityFoodFluidsApi.withQuality(new FluidStack(fluid, 1000), quality);
                    var bucket = FluidUtil.getFilledBucket(qualified.copy());
                    helper.assertTrue(bucket.is(bucketItem) && QualityUtils.getQuality(bucket) == quality,
                            "Native " + fruit + " bucket inherits " + quality + ", got " + bucket + " " + bucket.getTag());
                    helper.assertTrue(QualityFoodFluidsApi.getQuality(FluidUtil.getFluidContained(bucket).orElse(FluidStack.EMPTY)) == quality,
                            "Bucket capability exposes the same qualified juice");
                    var barrel = barrel(helper);
                    barrel.setOpen(true);
                    helper.assertTrue(barrel.addFluid(player, bucket), "Fill the barrel through its real bucket interaction");
                    helper.assertTrue(barrel.getFluid().getFluidAmount() == 1000
                                    && QualityFoodFluidsApi.getQuality(barrel.getFluid().getFluid()) == quality,
                            "Bucket-to-barrel transfer preserves " + quality + " " + fruit + " juice");
                    helper.assertTrue(FluidUtils.fillItem(player, new ItemStack(Items.BUCKET), barrel.getFluid(), 1000),
                            "Extract the last bucket through Tavern's native container helper");
                    helper.assertTrue(barrel.getFluid().isEmpty() && player.getInventory().items.stream()
                                    .anyMatch(stack -> stack.is(bucketItem) && QualityUtils.getQuality(stack) == quality),
                            "The final extracted juice bucket retains its quality");
                }
            }
        } finally {
            player.getInventory().clearContent();
            player.getAbilities().instabuild = creative;
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernPressingInheritsFruitQualityAndDoesNotConsumeRejectedInputs(GameTestHelper helper) throws Exception {
        var block = ForgeRegistries.BLOCKS.getValue(id("kaleidoscope_tavern:pressing_tub"));
        var press = PressingTubBlockEntity.class.getDeclaredMethod("lambda$press$0", ItemStack.class,
                SimpleContainer.class, PressingTubRecipe.class);
        press.setAccessible(true);
        var fluid = ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice"));
        var recipe = new PressingTubRecipe(id("createdelight:test/qualified_juice"), Ingredient.of(Items.APPLE), fluid, 125);
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            var tub = new PressingTubBlockEntity(helper.absolutePos(new BlockPos(2, 1, 1)), block.defaultBlockState());
            tub.setLevel(helper.getLevel());
            var apples = new ItemStack(Items.APPLE, 2);
            if (quality != Quality.NONE) QualityUtils.applyQuality(apples, quality);
            tub.getItems().setStackInSlot(0, apples);
            for (int count = 1; count <= 2; count++) {
                var input = tub.getItems().getStackInSlot(0);
                helper.assertTrue(Boolean.TRUE.equals(press.invoke(tub, input, new SimpleContainer(input), recipe)),
                        "Repeated pressing accepts the same qualified ingredient");
                helper.assertTrue(tub.getFluidAmount() == 125 * count
                                && QualityFoodFluidsApi.getQuality(tub.getFluid().getFluid()) == quality,
                        "Juice inherits the pressed fruit's QF quality before native fluid comparison");
            }
            helper.assertTrue(tub.getItems().getStackInSlot(0).isEmpty(), "Consume exactly one fruit per successful press");
            tub.getFluid().setFluid(QualityFoodFluidsApi.withQuality(new FluidStack(fluid, 950), quality));
            var last = new ItemStack(Items.APPLE);
            if (quality != Quality.NONE) QualityUtils.applyQuality(last, quality);
            tub.getItems().setStackInSlot(0, last);
            helper.assertTrue(Boolean.FALSE.equals(press.invoke(tub, last, new SimpleContainer(last), recipe))
                            && tub.getItems().getStackInSlot(0).getCount() == 1 && tub.getFluidAmount() == 950,
                    "Insufficient capacity neither partially fills nor consumes fruit");
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernCreativeTabUsesDiamondBaseWineAndPreservesOtherItems(GameTestHelper helper) throws Exception {
        var entries = new MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility>();
        var parameters = new CreativeModeTab.ItemDisplayParameters(
                FeatureFlags.DEFAULT_FLAGS, false, helper.getLevel().registryAccess());
        var generator = ModCreativeTabs.class.getDeclaredMethod("lambda$static$0",
                CreativeModeTab.ItemDisplayParameters.class, CreativeModeTab.Output.class);
        generator.setAccessible(true);
        generator.invoke(null, parameters, (CreativeModeTab.Output) (stack, visibility) -> entries.put(stack.copy(), visibility));
        var event = new BuildCreativeModeTabContentsEvent(ModCreativeTabs.TAVERN_MAIN_TAB.get(),
                ModCreativeTabs.TAVERN_MAIN_TAB.getKey(), parameters, entries);
        TavernCreativeTabs.onBuildContents(event);
        List<ItemStack> displayed = new ArrayList<>();
        for (var entry : entries) displayed.add(entry.getKey());
        var wines = displayed.stream().filter(TavernQuality::isQualityWine).toList();
        helper.assertTrue(wines.size() == 23 && wines.stream().map(ItemStack::getItem).distinct().count() == 23,
                "The native tab displays each of its 23 base wines exactly once, got "
                        + wines.size() + ": " + wines.stream().map(stack -> stack.getItem().toString()).toList());
        helper.assertTrue(wines.stream().allMatch(stack -> QualityUtils.getQuality(stack) == Quality.DIAMOND
                        && BottleBlockItem.getBrewLevel(stack) == TavernQuality.NORMAL_BREW_LEVEL
                        && BottleBlockItem.isValidForShaker(stack)),
                "Creative base wines use the same diamond quality, effects and shaker rules as aged wine");
        helper.assertTrue(displayed.stream().anyMatch(stack -> stack.is(ModItems.VINEGAR.get())
                        && !TavernQuality.isQualityWine(stack) && QualityUtils.getQuality(stack) == Quality.DIAMOND
                        && BottleBlockItem.getBrewLevel(stack) == 3), "The standalone Tavern tab qualifies vinegar without aging it");
        helper.assertTrue(displayed.stream().anyMatch(stack -> stack.is(ModItems.SIGNATURE_COCKTAIL.get())
                        && !TavernQuality.isQualityWine(stack) && QualityUtils.getQuality(stack) == Quality.DIAMOND),
                "Creative signature cocktail uses diamond quality");
        var cocktails = displayed.stream().filter(stack -> stack.getItem() instanceof CocktailBlockItem).toList();
        helper.assertTrue(cocktails.size() == 14 && cocktails.stream().allMatch(stack -> QualityUtils.getQuality(stack) == Quality.DIAMOND),
                "All 14 creative cocktails display diamond quality");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernBatchUsesActualItemsAndFluidsAndCapsInitialQuality(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        var template = wine();
        QualityUtils.applyQuality(template, Quality.DIAMOND);
        template.setCount(16);
        var recipe = recipe(template);
        Quality[][] cases = {{Quality.NONE, Quality.NONE}, {Quality.GOLD, Quality.NONE},
                {Quality.NONE, Quality.GOLD}, {Quality.DIAMOND, Quality.DIAMOND}, {Quality.NONE, Quality.NONE}};
        for (Quality[] qualities : cases) {
            var apple = new ItemStack(Items.APPLE, 4);
            if (qualities[0] != Quality.NONE) QualityUtils.applyQuality(apple, qualities[0]);
            var fluid = QualityFoodFluidsApi.withQuality(new FluidStack(recipe.fluid(), 4000), qualities[1]);
            barrel.getIngredient().setStackInSlot(0, apple.copy());
            barrel.getFluid().fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
            long seed = 0;
            Quality expected;
            do {
                qffRandom().setSeed(seed++);
                expected = QualityFoodFluidsCreateRules.rollBasinQuality(List.of(apple.copy()), List.of(fluid.copy()));
            } while ((qualities[0] != Quality.NONE || qualities[1] != Quality.NONE)
                    && expected == Quality.NONE && seed < 10000);
            helper.assertTrue(seed < 10000, "Qualified inputs must offer a non-normal QFF roll");
            qffRandom().setSeed(seed - 1);
            start(barrel, recipe, helper.getLevel());
            Quality capped = expected == Quality.DIAMOND ? Quality.GOLD : expected;
            helper.assertTrue(batch(barrel) != null && batch(barrel).quality() == capped
                            && batch(barrel).brewingTicks() == recipe.unitTime(),
                    "Use actual inputs and the recipe's exact brewing time");
            assertNoBrewedOutput(helper, barrel);
            barrel.tick(helper.getLevel());
            var output = barrel.getOutput().getStackInSlot(0);
            helper.assertTrue(batch(barrel) != null && batch(barrel).quality() == capped
                    && QualityUtils.getQuality(output) == capped && output.getCount() == 4,
                    "Use both actual inputs, clear old template quality, and cap the initial roll at gold");
            helper.assertTrue(TavernQuality.isQualityWine(output) && barrel.getBrewLevel() == 3 && !batch(barrel).brewing()
                            && !output.getOrCreateTag().contains("createdelightcore:tavern_quality"),
                    "Only completed base wine enters the output slot and uses QF directly");
            helper.assertTrue(barrel.getIngredient().getStackInSlot(0).isEmpty() && barrel.getFluid().isEmpty(),
                    "Keep native ingredient consumption");
            barrel.getOutput().setStackInSlot(0, ItemStack.EMPTY);
            invoke(barrel, "resetIfOutputEmpty", new Class<?>[0]);
            helper.assertTrue(batch(barrel) == null, "Emptying the barrel clears the old batch");
        }
        helper.assertTrue(QualityUtils.getQuality(template) == Quality.DIAMOND && !template.getOrCreateTag().contains("BrewLevel"),
                "Never mutate the shared recipe result");
        var capped = new TavernBarrelBatch(Quality.DIAMOND);
        helper.assertTrue(capped.quality() == Quality.GOLD && capped.durationTicks() == 108000,
                "A diamond roll always starts at gold");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernAgingTakesThirtySixtyNinetyMinutesAndUpgradesOnlyOnce(GameTestHelper helper) {
        for (Quality initial : List.of(Quality.NONE, Quality.IRON, Quality.GOLD)) {
            var batch = new TavernBarrelBatch(initial);
            int duration = 36000 * (initial.level() + 1);
            helper.assertTrue(batch.remainingTicks() == duration, "Use 30/60/90 minute durations");
            for (int tick = 1; tick < duration; tick++) {
                if (batch.tick()) throw new AssertionError("Aging finished before its deadline");
            }
            helper.assertTrue(batch.quality() == initial && batch.remainingTicks() == 1,
                    "Do not upgrade before the last tick");
            helper.assertTrue(batch.tick() && batch.aged() && batch.quality() == Quality.get(initial.level() + 1),
                    "The deadline upgrades exactly one QF level");
            var restored = TavernBarrelBatch.load(batch.save());
            for (int tick = 0; tick < duration; tick++) {
                if (restored.tick()) throw new AssertionError("A completed batch upgraded twice");
            }
            helper.assertTrue(restored.quality() == batch.quality() && restored.remainingTicks() == 0,
                    "A completed upgrade survives persistence");
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernRealBarrelTickReplacesNativeAgingAndPersistsForJade(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        start(barrel, recipe(wine()), helper.getLevel());
        barrel.tick(helper.getLevel());
        var saved = barrel.saveWithoutMetadata();
        var state = saved.getCompound(TavernBarrelBatch.NBT_KEY);
        state.putInt("initial_quality", 2);
        state.putInt("brewing_ticks", 0);
        state.putInt("remaining_ticks", 2);
        barrel.load(saved);
        barrel.setOpen(true);
        barrel.tick(helper.getLevel());
        helper.assertTrue(batch(barrel).remainingTicks() == 2, "Open barrels do not age");
        barrel.setOpen(false);
        barrel.tick(helper.getLevel());
        helper.assertTrue(batch(barrel).remainingTicks() == 1 && !barrel.isMaxBrewLevel(), "Advance only the QF timer");
        var restored = barrel(helper);
        restored.load(barrel.getUpdateTag());
        helper.assertTrue(batch(restored).remainingTicks() == 1 && batch(restored).quality() == Quality.GOLD,
                "The vanilla BE update tag carries the same state as disk persistence");
        restored.tick(helper.getLevel());
        helper.assertTrue(batch(restored).aged() && restored.isMaxBrewLevel() && restored.getBrewLevel() == 3
                        && QualityUtils.getQuality(restored.getOutput().getStackInSlot(0)) == Quality.DIAMOND,
                "Upgrade QF to diamond without advancing the native BrewLevel");
        for (int tick = 0; tick < 200; tick++) restored.tick(helper.getLevel());
        helper.assertTrue(batch(restored).quality() == Quality.DIAMOND && restored.getBrewTime() == 0,
                "No further native or QF aging after completion");
        var lines = TavernQuality.barrelTooltip(restored);
        helper.assertTrue(lines.size() == 3 && translation(lines.get(1)).endsWith(".quality")
                        && translation(lines.get(2)).endsWith(".aged"), "Jade shows current QF quality and completion");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernBottlingAndPlacedBottlesPreserveTheFinalBottleQuality(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        var template = wine();
        template.setCount(2);
        // Native assemble ignores the result template count and uses min(16, actual input counts).
        barrel.getIngredient().setStackInSlot(0, new ItemStack(Items.APPLE, 2));
        start(barrel, recipe(template), helper.getLevel());
        barrel.tick(helper.getLevel());
        var saved = barrel.saveWithoutMetadata();
        saved.getCompound(TavernBarrelBatch.NBT_KEY).putInt("initial_quality", 2);
        saved.getCompound(TavernBarrelBatch.NBT_KEY).putInt("brewing_ticks", 0);
        barrel.load(saved);
        var first = (ItemStack) invoke(barrel, "extractOneOutput", new Class<?>[]{ItemStack.class}, wine());
        helper.assertTrue(QualityUtils.getQuality(first) == Quality.GOLD && TavernQuality.isQualityWine(first),
                "Extracted bottles inherit the batch quality");
        var before = batch(barrel).remainingTicks();
        helper.assertTrue(barrel.getOutput().getStackInSlot(0).getCount() == 1 && before == 36000,
                "Partial extraction neither rerolls nor restarts the current timer");
        var last = (ItemStack) invoke(barrel, "extractOneOutput", new Class<?>[]{ItemStack.class}, wine());
        var placedPos = helper.absolutePos(new BlockPos(2, 1, 2));
        invoke(barrel, "placeBottleResult", new Class<?>[]{Level.class, BlockPos.class,
                        net.minecraft.world.level.block.state.BlockState.class, BottleBlockItem.class},
                helper.getLevel(), placedPos, Blocks.AIR.defaultBlockState(), (BottleBlockItem) wine().getItem());
        var placed = (DrinkBlockEntity) helper.getLevel().getBlockEntity(placedPos);
        var returned = placed.removeItem();
        helper.assertTrue(TavernQuality.isQualityWine(last) && QualityUtils.getQuality(last) == Quality.GOLD
                        && TavernQuality.isQualityWine(returned) && QualityUtils.getQuality(returned) == Quality.GOLD,
                "Even the last extraction and native placement reconstruction preserve quality");
        placed.addItem(returned.copy());
        var stored = placed.saveWithoutMetadata();
        placed.load(stored);
        helper.assertTrue(QualityUtils.getQuality(placed.removeItem()) == Quality.GOLD,
                "Placed bottle NBT survives save/load and retrieval");
        placed.addItem(returned.copy());
        var drops = helper.getLevel().getBlockState(placedPos).getDrops(
                new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, placed)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                                net.minecraft.world.phys.Vec3.atCenterOf(placedPos))
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY));
        helper.assertTrue(drops.stream().anyMatch(stack -> TavernQuality.isQualityWine(stack)
                        && QualityUtils.getQuality(stack) == Quality.GOLD), "Ordinary bottle-block drops retain quality NBT");
        invoke(barrel, "resetIfOutputEmpty", new Class<?>[0]);
        helper.assertTrue(batch(barrel) == null && barrel.getBrewLevel() == 0, "Reset only after the last bottle is handed off");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernShakerUsesOnlyQfQualityAndQualifiesCocktailOutput(GameTestHelper helper) throws Exception {
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            var bottle = TavernQuality.qualify(wine(), quality);
            helper.assertTrue(BottleBlockItem.isValidForShaker(bottle) == (quality.level() >= Quality.IRON.level()),
                    "Base spirits require QF iron or better, despite native BrewLevel 3");
        }
        var plain = wine();
        BottleBlockItem.setBrewLevel(plain, 6);
        helper.assertTrue(!BottleBlockItem.isValidForShaker(plain), "Native BrewLevel cannot replace QF iron quality");
        QualityUtils.applyQuality(plain, Quality.IRON);
        helper.assertTrue(BottleBlockItem.isValidForShaker(plain), "QF iron alone is enough without a CDC marker");
        for (var item : cocktailItems()) {
            var result = TavernQuality.qualify(new ItemStack(item, 2), Quality.DIAMOND);
            result.getOrCreateTag().putString("fixture", "unchanged");
            var recipe = new ShakerRecipe(id("createdelight:test/tavern_cocktail"),
                    NonNullList.of(Ingredient.EMPTY, Ingredient.of(wine().getItem())), result, new Int2ObjectOpenHashMap<>());
            for (Quality quality : List.of(Quality.DIAMOND, Quality.GOLD, Quality.IRON, Quality.NONE)) {
                var ingredient = TavernQuality.qualify(wine(), quality);
                qffRandom().setSeed(104);
                Quality expected = QualityFoodFluidsCreateRules.rollBasinQuality(List.of(ingredient.copy()), List.of());
                qffRandom().setSeed(104);
                var output = recipe.assemble(new SimpleContainer(ingredient), helper.getLevel().registryAccess());
                helper.assertTrue(output.is(item) && output.getCount() == 2 && output != result
                                && QualityUtils.getQuality(output) == expected
                                && output.getOrCreateTag().getString("fixture").equals("unchanged"),
                        "Cocktail quality uses actual inputs, clears stale template quality and keeps custom NBT");
            }
            helper.assertTrue(QualityUtils.getQuality(result) == Quality.DIAMOND, "Do not mutate the shared cocktail recipe template");
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void taggedShakerBaseUsesActualQualityAndReturnsNativeContainer(GameTestHelper helper) {
        var pos = new BlockPos(0, 1, 0);
        var block = ForgeRegistries.BLOCKS.getValue(id("kaleidoscope_tavern:shaker"));
        helper.setBlock(pos, block);
        var shaker = (ShakerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ShakerTest"));
        var item = ForgeRegistries.ITEMS.getValue(id("youkaishomecoming:sparrow_sake"));
        var plain = new ItemStack(item);
        var remainder = plain.getCraftingRemainingItem();
        helper.assertTrue(TavernQuality.isShakerBase(plain) && !remainder.isEmpty(),
                "The foreign sake is a base solely through its native shaker color tag and has a remainder");
        helper.assertTrue(!shaker.addIngredient(plain, player) && plain.getCount() == 1
                        && player.getInventory().countItem(remainder.getItem()) == 0,
                "An ordinary serving is rejected without consuming the drink or giving its container");

        var iron = new ItemStack(item, 2);
        QualityUtils.applyQuality(iron, Quality.IRON);
        helper.assertTrue(shaker.addIngredient(iron, player) && iron.getCount() == 1
                        && player.getInventory().countItem(remainder.getItem()) == 1,
                "An iron serving is consumed from the stack and returns one original container");
        helper.assertTrue(shaker.addIngredient(iron, player) && iron.isEmpty()
                        && player.getInventory().countItem(remainder.getItem()) == 2,
                "The last serving returns the same container");
        var potion = new ItemStack(Items.POTION);
        helper.assertTrue(shaker.addIngredient(potion, player) && potion.isEmpty(),
                "A vanilla potion still works without food quality");
        var extra = new ItemStack(item);
        QualityUtils.applyQuality(extra, Quality.GOLD);
        helper.assertTrue(!shaker.addIngredient(extra, player) && extra.getCount() == 1
                        && player.getInventory().countItem(remainder.getItem()) == 2,
                "A full shaker keeps both the serving and its container count");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernDrinkingAndTooltipUseQfScaledOrdinaryEffects(GameTestHelper helper) {
        var item = wine().getItem();
        var previous = DrinkEffectDataReloadListener.INSTANCE.get(item);
        var tipsy = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse("kaleidoscope_tavern:slightly_tipsy"));
        var drunk = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse("youkaishomecoming:drunk"));
        var ordinary = List.of(new DrinkEffectData.Entry(tipsy, 120, 4, 1),
                new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 60, 0, 1),
                new DrinkEffectData.Entry(MobEffects.MOVEMENT_SLOWDOWN, 60, 3, 1),
                new DrinkEffectData.Entry(MobEffects.LUCK, 15, 0, 0.25F));
        var elite = List.of(new DrinkEffectData.Entry(MobEffects.DAMAGE_BOOST, 300, 10, 1));
        DrinkEffectDataReloadListener.INSTANCE.put(item,
                new DrinkEffectData(item, List.of(elite, elite, ordinary, elite, elite, elite)));
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        try {
            for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                helper.assertTrue(translation(TavernQuality.qualityName(quality)).startsWith("quality_type.quality_food."),
                        "Quality names stay translatable when sent from the server to Jade and the action bar");
                player.removeAllEffects();
                var bottle = TavernQuality.qualify(wine(), quality);
                var base = new FoodProperties.Builder().effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200), 1)
                        .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 3), 1)
                        .effect(() -> new MobEffectInstance(MobEffects.LUCK, 300), 0.25F).build();
                var expected = new ArrayList<>(FoodUtils.handleFoodProperties(bottle, base).getEffects());
                expected.add(Pair.of(new MobEffectInstance(drunk, 600, 3 - quality.level()), 1.0F));
                helper.assertTrue(TavernQuality.effects(bottle).equals(expected), "Scale companion effects and use a standard Drunk dose");
                helper.assertTrue(TavernQuality.tooltipEffects(bottle).equals(expected),
                        "Bottle tooltip icons use the same effects and probabilities as drinking at " + quality);
                ((com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem) item)
                        .finishUsingItem(bottle.copy(), helper.getLevel(), player);
                helper.assertTrue(!player.hasEffect(MobEffects.DAMAGE_BOOST), "Never use native high-grade effects for new wine");
                helper.assertTrue(!player.hasEffect(tipsy), "The Drunk dose replaces native Slightly Tipsy");
                for (var entry : expected) {
                    if (entry.getSecond() >= 1) helper.assertTrue(entry.getFirst().equals(player.getEffect(entry.getFirst().getEffect())),
                            "Native drink action applies guaranteed QF-scaled effects exactly once");
                }
                List<Component> tooltip = new ArrayList<>();
                item.appendHoverText(bottle, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
                helper.assertTrue(tooltip.stream().map(TavernQualityGameTests::translation).toList().equals(List.of(
                                "color.kaleidoscope_tavern.prefix", "tooltip.createdelightcore.tavern.quality")),
                        "Tavern wine hover text consists of its color and QF quality at " + quality);
            }
            player.removeAllEffects();
            var plain = wine();
            BottleBlockItem.setBrewLevel(plain, 6);
            ((com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem) item).finishUsingItem(plain, helper.getLevel(), player);
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED) && !player.hasEffect(MobEffects.DAMAGE_BOOST),
                    "Unmarked ordinary wine also uses QF-scaled ordinary effects");
        } finally {
            player.removeAllEffects();
            player.getInventory().clearContent();
            if (previous == null) DrinkEffectDataReloadListener.INSTANCE.remove(item);
            else DrinkEffectDataReloadListener.INSTANCE.put(item, previous);
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernWineUsesQfWithoutAnyCdcBottleMarker(GameTestHelper helper) {
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            var bottle = wine();
            if (quality != Quality.NONE) QualityUtils.applyQuality(bottle, quality);
            helper.assertTrue(TavernQuality.isQualityWine(bottle), "Identify base wine by item, including untagged ordinary wine");
            List<Component> tooltip = new ArrayList<>();
            bottle.getItem().appendHoverText(bottle, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
            helper.assertTrue(tooltip.stream().anyMatch(line -> translation(line).equals("tooltip.createdelightcore.tavern.quality"))
                            && tooltip.stream().noneMatch(line -> translation(line).equals("tooltip.kaleidoscope_tavern.bottle_block.brew_level")),
                    "QF tags alone select QF tooltips without any native aging row");
            helper.assertTrue(bottle.getTag() == null || !bottle.getTag().contains("createdelightcore:tavern_quality"),
                    "Do not create a second bottle-quality marker");
        }
        helper.assertTrue(!TavernQuality.isQualityWine(new ItemStack(ModItems.VINEGAR.get()))
                        && !TavernQuality.isQualityWine(new ItemStack(ModItems.SIGNATURE_COCKTAIL.get()))
                        && !TavernQuality.isQualityWine(new ItemStack(ModItems.WATERMELON_JUICE.get()))
                        && TavernQuality.supportsQuality(new ItemStack(ModItems.VINEGAR.get()))
                        && TavernQuality.supportsQuality(new ItemStack(ModItems.SIGNATURE_COCKTAIL.get())),
                "Vinegar and cocktails support QF while remaining separate from aging base wine and watermelon juice");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernBrewingUsesRecipeDurationAndCreatesOutputOnlyAtCompletion(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        barrel.getIngredient().setStackInSlot(0, new ItemStack(Items.APPLE, 2));
        var recipe = new BarrelRecipe(id("createdelight:test/brewing_wait"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.APPLE)),
                ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice")), Ingredient.of(Items.GLASS_BOTTLE), wine(), 7);
        barrel.getFluid().fill(new FluidStack(recipe.fluid(), 4000), IFluidHandler.FluidAction.EXECUTE);
        start(barrel, recipe, helper.getLevel());
        helper.assertTrue(batch(barrel).brewingTicks() == 7 && batch(barrel).remainingTicks() == 36000,
                "Use unit_time once and leave the aging timer untouched during brewing");
        assertNoBrewedOutput(helper, barrel);
        invoke(barrel, "resetIfOutputEmpty", new Class<?>[0]);
        helper.assertTrue(batch(barrel) != null && batch(barrel).brewingTicks() == 7,
                "An empty native output slot must not reset an unfinished batch");
        var preview = batch(barrel).pendingOutput();
        preview.shrink(preview.getCount());
        helper.assertTrue(batch(barrel).pendingOutput().getCount() == 2,
                "Display snapshots cannot mutate the pending recipe record");
        var carrier = new ItemStack(Items.GLASS_BOTTLE, 3);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        helper.assertTrue(Boolean.FALSE.equals(invoke(barrel, "canTapExtract", new Class<?>[]{Level.class, BlockPos.class,
                        net.minecraft.world.entity.LivingEntity.class}, helper.getLevel(), barrel.getBlockPos(), player)),
                "The tap cannot advertise extraction during brewing");
        var dropped = new ItemEntity(helper.getLevel(), 0, 0, 0, carrier.copy());
        invoke(barrel, "transformItemCarrier", new Class<?>[]{Level.class, BlockPos.class, ItemEntity.class, ItemStack.class},
                helper.getLevel(), barrel.getBlockPos(), dropped, wine());
        var placedPos = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(placedPos, Blocks.GLASS.defaultBlockState(), 3);
        invoke(barrel, "transformPlacedCarrier", new Class<?>[]{Level.class, BlockPos.class,
                        net.minecraft.world.level.block.state.BlockState.class, ItemStack.class},
                helper.getLevel(), placedPos, Blocks.GLASS.defaultBlockState(), wine());
        helper.assertTrue(dropped.getItem().getCount() == 3 && helper.getLevel().getBlockState(placedPos).is(Blocks.GLASS)
                        && barrel.getOutput().getStackInSlot(0).isEmpty(),
                "Dropped and placed carriers cannot consume output or containers while brewing");
        barrel.setOpen(true);
        barrel.tick(helper.getLevel());
        helper.assertTrue(batch(barrel).brewingTicks() == 7, "Opening the barrel pauses brewing");
        barrel.setOpen(false);
        for (int tick = 0; tick < 3; tick++) {
            barrel.tick(helper.getLevel());
            assertNoBrewedOutput(helper, barrel);
        }
        var restored = barrel(helper);
        restored.load(barrel.getUpdateTag());
        helper.assertTrue(batch(restored).brewingTicks() == 4
                        && translation(TavernQuality.barrelTooltip(restored).get(2)).endsWith(".brewing"),
                "Persistence and the native update tag carry brewing progress to Jade");
        for (int tick = 0; tick < 3; tick++) {
            assertNoBrewedOutput(helper, restored);
            restored.tick(helper.getLevel());
        }
        assertNoBrewedOutput(helper, restored);
        var early = (ItemStack) invoke(restored, "extractOneOutput", new Class<?>[]{ItemStack.class}, wine());
        helper.assertTrue(early.isEmpty() && batch(restored).brewingTicks() == 1 && carrier.getCount() == 3,
                "Even the tick before completion cannot extract or consume a bottle");
        restored.tick(helper.getLevel());
        helper.assertTrue(!batch(restored).brewing() && batch(restored).remainingTicks() == 36000
                        && !batch(restored).hasPendingOutput() && restored.getOutput().getStackInSlot(0).getCount() == 2
                        && restored.getBrewLevel() == 3 && translation(TavernQuality.barrelTooltip(restored).get(2)).endsWith(".aging"),
                "The deadline generates the exact batch once, then starts the full QF aging countdown");
        var completedSave = restored.saveWithoutMetadata();
        restored.load(completedSave);
        restored.tick(helper.getLevel());
        helper.assertTrue(restored.getOutput().getStackInSlot(0).getCount() == 2 && !batch(restored).hasPendingOutput(),
                "Reloading a completed batch cannot generate its output twice");
        var output = (ItemStack) invoke(restored, "extractOneOutput", new Class<?>[]{ItemStack.class}, wine());
        helper.assertTrue(output.is(wine().getItem()) && batch(restored).remainingTicks() == 35999
                        && restored.getOutput().getStackInSlot(0).getCount() == 1,
                "Bottling becomes available after brewing without resetting the remaining batch");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernUnfinishedSavedWineIsHiddenUntilItsDeadline(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        barrel.getIngredient().setStackInSlot(0, new ItemStack(Items.APPLE, 2));
        start(barrel, recipe(wine()), helper.getLevel());
        barrel.tick(helper.getLevel());
        var previousBuild = barrel.saveWithoutMetadata();
        var state = previousBuild.getCompound(TavernBarrelBatch.NBT_KEY);
        state.putInt("version", 2);
        state.putInt("brewing_ticks", 2);
        state.remove("pending_output");
        barrel.load(previousBuild);
        helper.assertTrue(batch(barrel).pendingOutput().getCount() == 2,
                "Loading an unfinished earlier test batch removes its premature output from the native inventory");
        assertNoBrewedOutput(helper, barrel);
        barrel.tick(helper.getLevel());
        assertNoBrewedOutput(helper, barrel);
        barrel.tick(helper.getLevel());
        helper.assertTrue(barrel.getOutput().getStackInSlot(0).getCount() == 2 && !batch(barrel).hasPendingOutput(),
                "The saved unfinished batch generates its original quantity exactly once at completion");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernKeepsUnmatchedInputsAndPreviouslySavedVinegar(GameTestHelper helper) throws Exception {
        var barrel = barrel(helper);
        var ingredient = new ItemStack(Items.COBBLESTONE, 2);
        var fluid = new FluidStack(ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice")), 4000);
        barrel.getIngredient().setStackInSlot(0, ingredient.copy());
        barrel.getFluid().fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);

        invoke(barrel, "lambda$tick$1", new Class<?>[0]);
        helper.assertTrue(batch(barrel) == null && barrel.getBrewLevel() == 0
                        && barrel.getOutput().getStackInSlot(0).isEmpty()
                        && ItemStack.matches(barrel.getIngredient().getStackInSlot(0), ingredient)
                        && barrel.getFluid().getFluidAmount() == 4000,
                "Closing a full barrel without a recipe preserves all materials and creates no batch");

        var oldBarrel = barrel(helper);
        var tag = oldBarrel.saveWithoutMetadata();
        tag.putInt("brew_level", 1);
        tag.putInt("brew_time", 1);
        tag.putString("recipe_id", BarrelRecipeSerializer.EMPTY_RECIPE_ID.toString());
        var previous = new TavernBarrelBatch(Quality.GOLD, 1, false);
        previous.deferOutput(new ItemStack(ModItems.VINEGAR.get(), 16));
        var previousTag = previous.save();
        previousTag.putInt("version", 3);
        tag.put(TavernBarrelBatch.NBT_KEY, previousTag);
        oldBarrel.load(tag);
        assertNoBrewedOutput(helper, oldBarrel);
        oldBarrel.tick(helper.getLevel());

        var tank = batch(oldBarrel).fluidOutput();
        int servings = tank == null ? oldBarrel.getOutput().getStackInSlot(0).getCount() : tank.servings();
        helper.assertTrue(servings == 16 && batch(oldBarrel).finished(),
                "The saved legacy vinegar batch retains its original servings and quality state");
        var bottle = (ItemStack) invoke(oldBarrel, "extractOneOutput", new Class<?>[]{ItemStack.class},
                new ItemStack(ModItems.EMPTY_BOTTLE.get()));
        helper.assertTrue(bottle.is(ModItems.VINEGAR.get()) && QualityUtils.getQuality(bottle) == Quality.GOLD,
                "Legacy stored vinegar still bottles with its original quality");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernVinegarAndAllCocktailsUseQfEffectsAndTooltips(GameTestHelper helper) {
        var ordinary = List.of(new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 60, 0, 1),
                new DrinkEffectData.Entry(MobEffects.MOVEMENT_SLOWDOWN, 60, 3, 1),
                new DrinkEffectData.Entry(MobEffects.NIGHT_VISION, 60, 0, 0.1F));
        var elite = List.of(new DrinkEffectData.Entry(MobEffects.DAMAGE_BOOST, 300, 10, 1));
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        List<Item> drinks = new ArrayList<>(cocktailItems());
        drinks.add(ModItems.VINEGAR.get());
        for (var item : drinks) {
            var previous = DrinkEffectDataReloadListener.INSTANCE.get(item);
            boolean vinegar = item == ModItems.VINEGAR.get();
            DrinkEffectDataReloadListener.INSTANCE.put(item, new DrinkEffectData(item,
                    List.of(vinegar ? elite : ordinary, elite, vinegar ? ordinary : elite, elite, elite, elite)));
            try {
                for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                    var bottle = TavernQuality.qualify(new ItemStack(item), quality);
                    if (item instanceof SignatureCocktailBlockItem) {
                        SignatureCocktailBlockItem.setEffects(bottle, ordinary);
                        SignatureCocktailBlockItem.setColor(bottle, 0x5a6b7c);
                    }
                    var base = new FoodProperties.Builder().effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200), 1)
                            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 3), 1)
                            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 1200), 0.1F).build();
                    var expected = FoodUtils.handleFoodProperties(bottle, base).getEffects();
                    helper.assertTrue(TavernQuality.effects(bottle).equals(expected),
                            "Vinegar uses ordinary effects, cocktails use their own first-level or custom NBT effects through QF");
                    player.removeAllEffects();
                    item.finishUsingItem(bottle.copy(), helper.getLevel(), player);
                    helper.assertTrue(!player.hasEffect(MobEffects.DAMAGE_BOOST), "Never substitute unrelated native effect levels");
                    for (var entry : expected) {
                        if (entry.getSecond() >= 1) helper.assertTrue(entry.getFirst().equals(player.getEffect(entry.getFirst().getEffect())),
                                "Vinegar and every cocktail apply guaranteed QF-scaled effects exactly once");
                    }
                    List<Component> tooltip = new ArrayList<>();
                    item.appendHoverText(bottle, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
                    var icons = TavernQuality.tooltipEffects(bottle);
                    if (vinegar) {
                        helper.assertTrue(icons.equals(expected), "Vinegar supplies its drinking effects to the QF icons");
                        var keys = ColorUtils.ITEM_COLOR_CACHE.apply(item) == ChatFormatting.RESET
                                ? List.of("tooltip.createdelightcore.tavern.quality")
                                : List.of("color.kaleidoscope_tavern.prefix", "tooltip.createdelightcore.tavern.quality");
                        helper.assertTrue(tooltip.stream().map(TavernQualityGameTests::translation).toList().equals(keys),
                                "Vinegar hover text contains its QF quality and any native color");
                    } else {
                        helper.assertTrue(icons.isEmpty(), "No QF effect icons for " + item);
                        List<Component> expectedTooltip = new ArrayList<>();
                        expectedTooltip.add(TavernQuality.qualityLine(quality).copy().withStyle(ChatFormatting.GRAY));
                        expectedTooltip.add(Component.empty());
                        var certain = expected.stream().filter(entry -> entry.getSecond() >= 1).map(Pair::getFirst).toList();
                        PotionUtils.addPotionTooltip(certain, expectedTooltip, 1);
                        helper.assertTrue(tooltip.equals(expectedTooltip),
                                "Cocktail hover text shows quality and guaranteed effects as potion text for " + item + " at " + quality);
                    }
                    if (item instanceof SignatureCocktailBlockItem) {
                        helper.assertTrue(SignatureCocktailBlockItem.getColor(bottle) == 0x5a6b7c
                                        && SignatureCocktailBlockItem.getEffects(bottle).equals(ordinary),
                                "QF effect handling preserves signature color and custom effects NBT");
                    }
                }
            } finally {
                player.removeAllEffects();
                player.getInventory().clearContent();
                if (previous == null) DrinkEffectDataReloadListener.INSTANCE.remove(item);
                else DrinkEffectDataReloadListener.INSTANCE.put(item, previous);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void absolutVodkaTooltipUsesWorldLiquorColorAndQfIcons(GameTestHelper helper) {
        var vodka = new ItemStack(item("kaleidoscope_world_liquor:absolut_vodka"));
        QualityUtils.applyQuality(vodka, Quality.GOLD);
        helper.assertTrue(BottleBlockItem.getBrewLevel(vodka) == 0 && QualityUtils.getQuality(vodka) == Quality.GOLD,
                "Use a World Liquor bottle carrying QF quality with no native brew level");
        List<Component> tooltip = new ArrayList<>();
        vodka.getItem().appendHoverText(vodka, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
        helper.assertTrue(tooltip.stream().map(TavernQualityGameTests::translation).toList().equals(List.of(
                        "color.kaleidoscope_tavern.prefix", "tooltip.createdelightcore.tavern.quality")),
                "Absolut Vodka shows exactly its custom color and QF quality");
        var color = tooltip.get(0).getSiblings();
        helper.assertTrue(color.size() == 1 && translation(color.get(0)).equals("color.kaleidoscope_world_liquor.light_blue")
                        && color.get(0).getStyle().getColor() != null && color.get(0).getStyle().getColor().getValue() == 0x3AB3DA,
                "Absolut Vodka keeps the World Liquor light blue name and RGB");
        helper.assertTrue(tooltip.get(1).getContents().equals(TavernQuality.qualityLine(Quality.GOLD).getContents()),
                "Absolut Vodka displays its actual gold quality");
        var tooltipEffects = TavernQuality.tooltipEffects(vodka);
        helper.assertTrue(tooltipEffects.equals(TavernQuality.effects(vodka))
                        && findEffect(tooltipEffects, effect("kaleidoscope_world_liquor:reverse_gravity")) != null,
                "Absolut Vodka supplies reverse gravity to the effect icon tooltip");
        helper.assertTrue(TavernQuality.tooltipEffects(new ItemStack(Items.STONE)).isEmpty(),
                "An unrelated item supplies no Tavern effect icons");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernMysteryAndInheritedTipsyUseStandardDrunkDoses(GameTestHelper helper) {
        var tipsy = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse("kaleidoscope_tavern:slightly_tipsy"));
        var drunk = ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.parse("youkaishomecoming:drunk"));
        var inherited = List.of(new DrinkEffectData.Entry(tipsy, 72, 2, 1),
                new DrinkEffectData.Entry(MobEffects.NIGHT_VISION, 20, 0, 1));
        var mystery = new ItemStack(ModItems.MYSTERY_COCKTAIL.get());
        var signature = new ItemStack(ModItems.SIGNATURE_COCKTAIL.get());
        SignatureCocktailBlockItem.setEffects(signature, inherited);
        var drinker = EntityType.COW.create(helper.getLevel());
        for (var template : List.of(mystery, signature)) {
            int doseTicks = template.is(ModItems.MYSTERY_COCKTAIL.get()) ? 3600 : 600;
            for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                var cocktail = TavernQuality.qualify(template, quality);
                var expected = new MobEffectInstance(drunk, doseTicks, 3 - quality.level());
                var effects = TavernQuality.effects(cocktail);
                helper.assertTrue(effects.stream().filter(entry -> entry.getFirst().getEffect() == drunk).count() == 1
                                && effects.contains(Pair.of(expected, 1.0F))
                                && effects.stream().noneMatch(entry -> entry.getFirst().getEffect() == tipsy),
                        "One quality-matched Drunk dose for " + template.getItem() + " / " + quality);

                drinker.removeAllEffects();
                cocktail.copy().finishUsingItem(helper.getLevel(), drinker);
                helper.assertTrue(expected.equals(drinker.getEffect(drunk)) && !drinker.hasEffect(tipsy),
                        "Handheld cocktail applies the shown Drunk dose exactly once");

                List<Component> tooltip = new ArrayList<>();
                cocktail.getItem().appendHoverText(cocktail, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
                List<Component> drunkTooltip = new ArrayList<>();
                PotionUtils.addPotionTooltip(List.of(expected), drunkTooltip, 1);
                helper.assertTrue(!tooltip.isEmpty()
                                && tooltip.get(0).equals(TavernQuality.qualityLine(quality).copy().withStyle(ChatFormatting.GRAY))
                                && tooltip.containsAll(drunkTooltip),
                        "Mystery and signature cocktails show their QF quality and standard Drunk dose as potion text");
                helper.assertTrue(TavernQuality.tooltipEffects(cocktail).isEmpty(),
                        "Mystery and signature cocktails supply no QF effect icons");
                if (cocktail.is(ModItems.SIGNATURE_COCKTAIL.get())) {
                    helper.assertTrue(SignatureCocktailBlockItem.getEffects(cocktail).equals(inherited),
                            "Keep the inherited effects in the stored cocktail");
                }
            }
        }

        var plainSignature = new ItemStack(ModItems.SIGNATURE_COCKTAIL.get());
        SignatureCocktailBlockItem.setEffects(plainSignature, List.of(new DrinkEffectData.Entry(MobEffects.NIGHT_VISION, 20, 0, 1)));
        drinker.removeAllEffects();
        plainSignature.finishUsingItem(helper.getLevel(), drinker);
        helper.assertTrue(drinker.hasEffect(MobEffects.NIGHT_VISION) && !drinker.hasEffect(drunk),
                "A signature made solely from a potion applies only its inherited effect");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernNativeInstantEffectsSurviveAllQualities(GameTestHelper helper) {
        String[][] drinks = {
                {"carignan", "minecraft:instant_health"},
                {"godfather", "kaleidoscope_tavern:zenith"},
                {"screwdriver", "kaleidoscope_tavern:upside_down"},
                {"sculk_special", "kaleidoscope_tavern:shriek_attack"}
        };
        for (var drink : drinks) {
            var item = ForgeRegistries.ITEMS.getValue(id("kaleidoscope_tavern:" + drink[0]));
            var instant = ForgeRegistries.MOB_EFFECTS.getValue(id(drink[1]));
            helper.assertTrue(item != null && instant != null && instant.isInstantenous(), "Load the real instant-effect fixture");
            var data = DrinkEffectDataReloadListener.INSTANCE.get(item);
            int level = TavernQuality.isBarrelProduct(new ItemStack(item)) ? TavernQuality.NORMAL_BREW_LEVEL : 1;
            var source = data.effects().get(level - 1).stream().filter(entry -> entry.effect() == instant).findFirst().orElseThrow();
            helper.assertTrue(source.duration() == 0, "Exercise the native zero-duration entry for " + drink[0]);
            for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                var bottle = TavernQuality.qualify(new ItemStack(item), quality);
                var actual = TavernQuality.effects(bottle).stream().filter(entry -> entry.getFirst().getEffect() == instant)
                        .findFirst().orElseThrow(() -> new AssertionError("Missing instant effect for " + drink[0] + " / " + quality));
                // A positive-duration control already passes QF's original validation and exposes its exact scaling.
                var control = new FoodProperties.Builder().effect(() -> new MobEffectInstance(instant, 20, source.amplifier()),
                        source.probability()).build();
                var expected = FoodUtils.handleFoodProperties(bottle, control).getEffects().get(0);
                helper.assertTrue(actual.getFirst().getDuration() == 0
                                && actual.getFirst().getAmplifier() == expected.getFirst().getAmplifier()
                                && actual.getSecond().equals(expected.getSecond()),
                        "Keep instant duration zero and preserve QF amplifier/probability for " + drink[0] + " / " + quality);
                if (drink[0].equals("carignan")) {
                    var drinker = EntityType.PIG.create(helper.getLevel());
                    drinker.setHealth(2);
                    TavernQuality.drink(bottle, drinker);
                    helper.assertTrue(drinker.getHealth() > 2, "Zero-duration healing actually applies at " + quality);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernSignatureInstantEffectsKeepQfScalingAndFiltering(GameTestHelper helper) {
        var heal = ForgeRegistries.MOB_EFFECTS.getValue(id("minecraft:instant_health"));
        var harm = ForgeRegistries.MOB_EFFECTS.getValue(id("minecraft:instant_damage"));
        var source = List.of(new DrinkEffectData.Entry(heal, 0, 0, 0.4f),
                new DrinkEffectData.Entry(harm, 0, 2, 1),
                new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 0, 0, 1),
                new DrinkEffectData.Entry(MobEffects.REGENERATION, 10, 0, 1));
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            var bottle = TavernQuality.qualify(new ItemStack(ModItems.SIGNATURE_COCKTAIL.get()), quality);
            SignatureCocktailBlockItem.setEffects(bottle, source);
            var actual = TavernQuality.effects(bottle);
            var control = new FoodProperties.Builder().effect(() -> new MobEffectInstance(heal, 20), 0.4f)
                    .effect(() -> new MobEffectInstance(harm, 20, 2), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200), 1).build();
            var expected = FoodUtils.handleFoodProperties(bottle, control).getEffects();
            helper.assertTrue(actual.size() == expected.size() + (quality == Quality.NONE ? 1 : 0),
                    "Only instant zero-duration effects bypass duration validation at " + quality);
            for (var entry : expected) {
                var effect = entry.getFirst();
                var restored = actual.stream().filter(candidate -> candidate.getFirst().getEffect() == effect.getEffect())
                        .findFirst().orElseThrow();
                helper.assertTrue(restored.getFirst().getAmplifier() == effect.getAmplifier()
                                && restored.getSecond().equals(entry.getSecond())
                                && restored.getFirst().getDuration() == (effect.getEffect().isInstantenous() ? 0 : effect.getDuration()),
                        "Signature NBT effects retain QF duration, amplifier and probability rules at " + quality);
            }
            helper.assertTrue(SignatureCocktailBlockItem.getEffects(bottle).equals(source), "Never rewrite stored cocktail effects");
            SignatureCocktailBlockItem.setEffects(bottle, List.of(new DrinkEffectData.Entry(harm, 0, 0, 1)));
            var weakControl = new FoodProperties.Builder().effect(() -> new MobEffectInstance(harm, 20), 1).build();
            var weakExpected = FoodUtils.handleFoodProperties(bottle, weakControl).getEffects();
            var weakActual = TavernQuality.effects(bottle);
            helper.assertTrue(weakActual.size() == weakExpected.size(),
                    "Keep QF's removal of harmful effects whose adjusted amplifier is negative at " + quality);
            if (!weakExpected.isEmpty()) {
                helper.assertTrue(weakActual.get(0).getFirst().getAmplifier() == weakExpected.get(0).getFirst().getAmplifier()
                                && weakActual.get(0).getSecond().equals(weakExpected.get(0).getSecond()),
                        "Retained harmful instant effects still use QF scaling and chance");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernShakerTimingAndMissingRecipeFallbacksRollQualityOnce(GameTestHelper helper) throws Exception {
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        var item = (ShakerItem) ModItems.SHAKER.get();
        for (int usedTicks : List.of(20, 80, 95, 100)) {
            for (Quality quality : List.of(Quality.DIAMOND, Quality.GOLD, Quality.IRON, Quality.NONE)) {
                var shaker = new ItemStack(item);
                var input = new ItemStack(Items.APPLE);
                if (quality != Quality.NONE) QualityUtils.applyQuality(input, quality);
                var storage = new ItemStackHandler(3);
                storage.setStackInSlot(0, input.copy());
                ShakerItem.setStorage(shaker, storage);
                qffRandom().setSeed(104);
                Quality expected = QualityFoodFluidsCreateRules.rollBasinQuality(List.of(input.copy()), List.of());
                qffRandom().setSeed(104);
                item.releaseUsing(shaker, helper.getLevel(), player, item.getUseDuration(shaker) - usedTicks);
                var output = ShakerItem.getResult(shaker);
                var expectedItem = usedTicks == 20 || usedTicks == 100 ? ModItems.MYSTERY_COCKTAIL.get() : ModItems.SIGNATURE_COCKTAIL.get();
                helper.assertTrue(output.is(expectedItem) && QualityUtils.getQuality(output) == expected,
                        "Timing and no-recipe cocktails use their real ingredients in one QF roll: " + usedTicks + " " + quality);
                var stored = output.copy();
                ShakerItem.setResult(shaker, stored);
                helper.assertTrue(ItemStack.matches(stored, ShakerItem.getResult(shaker)),
                        "Serializing an existing shaker result never rerolls its quality");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernCocktailPouringPlacementAndBothDropPathsKeepQuality(GameTestHelper helper) throws Exception {
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var emptyState = ((BlockItem) ModItems.EMPTY_GLASSWARE.get()).getBlock().defaultBlockState();
        var effects = List.of(new DrinkEffectData.Entry(MobEffects.MOVEMENT_SPEED, 60, 0, 1));
        var pour = ShakerItem.class.getDeclaredMethod("pourResult", Level.class, ItemStack.class, BlockPos.class,
                net.minecraft.world.level.block.state.BlockState.class);
        pour.setAccessible(true);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        boolean creative = player.getAbilities().instabuild;
        player.getAbilities().instabuild = false;
        try {
            helper.getLevel().setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
            for (var item : cocktailItems()) {
                for (Quality quality : List.of(Quality.DIAMOND, Quality.GOLD, Quality.IRON, Quality.NONE)) {
                    helper.getLevel().setBlock(pos, emptyState, 3);
                    var shaker = new ItemStack(ModItems.SHAKER.get());
                    ShakerItem.setStorage(shaker, new ItemStackHandler(3));
                    ShakerItem.setResult(shaker, TavernQuality.qualify(new ItemStack(item), quality));
                    pour.invoke(shaker.getItem(), helper.getLevel(), shaker, pos, emptyState);
                    helper.assertTrue(helper.getLevel().getBlockState(pos).getBlock().asItem() == item
                                    && LevelData.get(helper.getLevel(), pos).level() == quality.level(),
                            "Poured cocktails store standard QF position quality for " + item + " " + quality);
                    var entity = helper.getLevel().getBlockEntity(pos);
                    if (item instanceof SignatureCocktailBlockItem) {
                        entity.getClass().getMethod("setEffects", List.class).invoke(entity, effects);
                        entity.getClass().getMethod("setColor", int.class).invoke(entity, 0x5a6b7c);
                    }
                    var state = helper.getLevel().getBlockState(pos);
                    var pickup = Block.getDrops(state, helper.getLevel(), pos, entity);
                    var broken = Block.getDrops(state, helper.getLevel(), pos, entity, player, ItemStack.EMPTY);
                    for (var drops : List.of(pickup, broken)) {
                        var output = drops.stream().filter(stack -> stack.is(item)).findFirst().orElse(ItemStack.EMPTY);
                        helper.assertTrue(!output.isEmpty() && QualityUtils.getQuality(output) == quality,
                                "Pickup and breaking preserve poured cocktail quality: " + item + " " + quality + " " + drops);
                        if (item instanceof SignatureCocktailBlockItem) {
                            helper.assertTrue(SignatureCocktailBlockItem.getEffects(output).equals(effects)
                                            && SignatureCocktailBlockItem.getColor(output) == 0x5a6b7c,
                                    "Reconstructed signature drops keep effects and color alongside QF quality");
                        }
                    }
                    player.getInventory().clearContent();
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                    helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> stack.is(item)
                                    && QualityUtils.getQuality(stack) == quality) && helper.getLevel().getBlockState(pos).isAir(),
                            "Empty-hand pickup returns a poured cocktail with the same quality: " + item + " " + quality);
                    helper.assertTrue(LevelData.get(helper.getLevel(), pos).level() == 0, "Removing a cocktail clears QF position quality");
                    var placed = TavernQuality.qualify(new ItemStack(item, 2), quality);
                    if (item instanceof SignatureCocktailBlockItem) {
                        SignatureCocktailBlockItem.setEffects(placed, effects);
                        SignatureCocktailBlockItem.setColor(placed, 0x5a6b7c);
                    }
                    player.setItemInHand(InteractionHand.MAIN_HAND, placed);
                    var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
                    var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, placed, hit);
                    helper.assertTrue(((BlockItem) item).place(context).consumesAction(), "Place the qualified cocktail through BlockItem");
                    var returned = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos,
                            helper.getLevel().getBlockEntity(pos), player, ItemStack.EMPTY);
                    helper.assertTrue(returned.stream().anyMatch(stack -> stack.is(item) && QualityUtils.getQuality(stack) == quality),
                            "Manual placement and retrieval retain the same QF quality for " + item + " " + quality);
                    player.getInventory().clearContent();
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    helper.getLevel().getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                    helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> stack.is(item)
                                    && QualityUtils.getQuality(stack) == quality) && helper.getLevel().getBlockState(pos).isAir(),
                            "Empty-hand pickup also returns a manually placed cocktail with its quality");
                }
            }
        } finally {
            player.getInventory().clearContent();
            player.getAbilities().instabuild = creative;
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void tavernPrimaryDrinkEffectsScaleAcrossAllQualities(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            Quality[] qualities = {Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND};
            double[] durationMults = {1.0, 1.5, 1.5, 3.0};
            int[] ampAdditions = {0, 0, 1, 2};

            // World Liquor instant cocktails: keep instant zero-duration and scale amplifier with quality.
            String[][] instantCocktails = {
                    {"kaleidoscope_world_liquor:shrimp_cocktail", "kaleidoscope_world_liquor:level_boost"},
                    {"kaleidoscope_world_liquor:jerk", "kaleidoscope_world_liquor:explosion"},
                    {"kaleidoscope_world_liquor:around_the_world", "kaleidoscope_world_liquor:crazy"},
                    {"kaleidoscope_world_liquor:long_island_iced_tea", "kaleidoscope_world_liquor:respawn"},
                    {"kaleidoscope_tavern:screwdriver", "kaleidoscope_tavern:upside_down"}
            };
            for (var spec : instantCocktails) {
                var drinkItem = item(spec[0]);
                var primary = effect(spec[1]);
                helper.assertTrue(drinkItem != null && primary != null && primary.isInstantenous(),
                        "Load instant primary drink fixture: " + spec[0] + " / " + spec[1]);
                for (int i = 0; i < qualities.length; i++) {
                    var stack = TavernQuality.qualify(new ItemStack(drinkItem), qualities[i]);
                    var found = findEffect(TavernQuality.effects(stack), primary);
                    helper.assertTrue(found != null && found.getFirst().getDuration() == 0
                                    && found.getFirst().getAmplifier() == ampAdditions[i]
                                    && found.getSecond() == 1.0F,
                            "Instant primary effect scales cleanly for " + spec[0] + " at " + qualities[i]);
                }
            }

            // Start with experience to verify a fixed point award at every quality.
            var xpPlayer = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ShrimpTest"));
            int[] expectedPoints = {120, 120, 240, 360};
            for (int i = 0; i < qualities.length; i++) {
                xpPlayer.giveExperiencePoints(73);
                int startingPoints = xpPlayer.totalExperience;
                var stack = TavernQuality.qualify(new ItemStack(item("kaleidoscope_world_liquor:shrimp_cocktail")), qualities[i]);
                stack.finishUsingItem(helper.getLevel(), xpPlayer);
                int gained = xpPlayer.totalExperience - startingPoints;
                helper.assertTrue(gained == expectedPoints[i],
                        "Shrimp cocktail grants " + expectedPoints[i] + " points at " + qualities[i] + ", got " + gained);
            }

            // Around the World at DIAMOND applies vanilla status effects at level III (amplifier 2) for 200 ticks.
            var crazyDrinker = EntityType.COW.create(helper.getLevel());
            var diamondAround = TavernQuality.qualify(new ItemStack(item("kaleidoscope_world_liquor:around_the_world")), Quality.DIAMOND);
            diamondAround.finishUsingItem(helper.getLevel(), crazyDrinker);
            var crazySpeed = crazyDrinker.getEffect(MobEffects.MOVEMENT_SPEED);
            helper.assertTrue(crazySpeed != null && crazySpeed.getDuration() == 200 && crazySpeed.getAmplifier() == 2,
                    "Diamond Around the World applies vanilla effects for 10s at level III, got " + crazySpeed);

            // Bottle drinks from World Liquor, Tavern, and Fruit Brew.
            record DrinkEffectSpec(String itemId, String effectId, int baseTicks, int baseAmp, boolean scalesAmp) {}
            List<DrinkEffectSpec> bottleSpecs = List.of(
                    new DrinkEffectSpec("kaleidoscope_world_liquor:maotai", "minecraft:levitation", 15 * 20, 1, true),
                    new DrinkEffectSpec("kaleidoscope_tavern:rum", "minecraft:bad_omen", 1200 * 20, 1, true),
                    new DrinkEffectSpec("kaleidoscope_world_liquor:absolut_vodka", "kaleidoscope_world_liquor:reverse_gravity", 80 * 20, 0, false),
                    new DrinkEffectSpec("kaleidoscope_fruit_brew:persimmon_wine", "fruitsdelight:astringent", 80 * 20, 0, false),
                    new DrinkEffectSpec("kaleidoscope_fruit_brew:mangosteen_wine", "fruitsdelight:sliding", 80 * 20, 0, false),
                    new DrinkEffectSpec("kaleidoscope_fruit_brew:mango_wine", "fruitsdelight:rage_aura", 20 * 20, 0, false),
                    new DrinkEffectSpec("kaleidoscope_fruit_brew:glowberry_wine", "minecraft:glowing", 80 * 20, 0, false)
            );
            var drinker = EntityType.COW.create(helper.getLevel());
            var drunk = effect("youkaishomecoming:drunk");
            for (var spec : bottleSpecs) {
                var drinkItem = item(spec.itemId());
                var primary = effect(spec.effectId());
                helper.assertTrue(drinkItem != null && primary != null, "Load bottle fixture: " + spec.itemId());
                for (int i = 0; i < qualities.length; i++) {
                    var bottle = TavernQuality.qualify(new ItemStack(drinkItem), qualities[i]);
                    int expectedDuration = (int) (spec.baseTicks() * durationMults[i]);
                    int expectedAmp = spec.baseAmp() + (spec.scalesAmp() ? ampAdditions[i] : 0);
                    var effects = TavernQuality.tooltipEffects(bottle);
                    var found = findEffect(effects, primary);
                    helper.assertTrue(found != null && found.getFirst().getDuration() == expectedDuration
                                    && found.getFirst().getAmplifier() == expectedAmp && found.getSecond() == 1.0F,
                            "Primary effect mismatch for " + spec.itemId() + " at " + qualities[i] + ": " + found);
                    var drunkEntry = findEffect(effects, drunk);
                    helper.assertTrue(drunkEntry != null && drunkEntry.getFirst().getDuration() == 600
                                    && drunkEntry.getFirst().getAmplifier() == 3 - qualities[i].level(),
                            "CDC independent drunk calculation remains unchanged for " + spec.itemId() + " at " + qualities[i]);
                    List<Component> tooltip = new ArrayList<>();
                    drinkItem.appendHoverText(bottle, helper.getLevel(), tooltip, TooltipFlag.NORMAL);
                    var keys = tooltip.stream().map(TavernQualityGameTests::translation).toList();
                    helper.assertTrue(keys.equals(List.of("tooltip.createdelightcore.tavern.quality"))
                                    || keys.equals(List.of("color.kaleidoscope_tavern.prefix", "tooltip.createdelightcore.tavern.quality")),
                            "Bottle hover text shows quality and any color for " + spec.itemId() + ": " + keys);
                    drinker.removeAllEffects();
                    bottle.finishUsingItem(helper.getLevel(), drinker);
                    var applied = drinker.getEffect(primary);
                    helper.assertTrue(applied != null && applied.getDuration() == expectedDuration
                                    && applied.getAmplifier() == expectedAmp,
                            "Drinking " + spec.itemId() + " applies the displayed primary effect at " + qualities[i]);
                }
            }
            // Maotai's companion Slow Falling keeps its base level while its duration triples.
            var diamondMaotai = TavernQuality.qualify(new ItemStack(item("kaleidoscope_world_liquor:maotai")), Quality.DIAMOND);
            var slowFalling = findEffect(TavernQuality.effects(diamondMaotai), MobEffects.SLOW_FALLING);
            helper.assertTrue(slowFalling != null && slowFalling.getFirst().getDuration() == 40 * 20 * 3
                            && slowFalling.getFirst().getAmplifier() == 0,
                    "Diamond Maotai triples Slow Falling duration at level I alongside scaled Levitation");
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void worldLiquorTimedEffectsScaleWithQuality(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            record DrinkEffectSpec(String item, String effect, boolean scalesAmplifier) {}
            var specs = List.of(
                    new DrinkEffectSpec("sour_plum", "tequila", true),
                    new DrinkEffectSpec("highball", "creative_flight", false),
                    new DrinkEffectSpec("gin_tonic", "continuous_heal", true),
                    new DrinkEffectSpec("pine_colada", "double_damage", true)
            );
            var qualities = List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND);
            double[] multipliers = {1.0, 1.5, 1.5, 3.0};
            int[] amplifierAdditions = {0, 0, 1, 2};
            var drinker = EntityType.COW.create(helper.getLevel());
            String worldLiquor = "kaleidoscope_world_liquor:";
            for (var spec : specs) {
                var template = new ItemStack(item(worldLiquor + spec.item()));
                var primary = effect(worldLiquor + spec.effect());
                int tier = template.is(item(worldLiquor + "sour_plum")) ? TavernQuality.NORMAL_BREW_LEVEL - 1 : 0;
                var data = DrinkEffectDataReloadListener.INSTANCE.get(template.getItem());
                var entry = data.effects().get(tier).stream().filter(e -> e.effect() == primary).findFirst().orElseThrow();
                for (int i = 0; i < qualities.size(); i++) {
                    var quality = qualities.get(i);
                    var stack = TavernQuality.qualify(template, quality);
                    drinker.removeAllEffects();
                    stack.finishUsingItem(helper.getLevel(), drinker);
                    var applied = drinker.getEffect(primary);
                    int expectedTicks = (int) (entry.duration() * 20 * multipliers[i]);
                    int expectedAmp = entry.amplifier() + (spec.scalesAmplifier() ? amplifierAdditions[i] : 0);
                    helper.assertTrue(applied != null && applied.getDuration() == expectedTicks
                                    && applied.getAmplifier() == expectedAmp,
                            spec.item() + " should apply " + expectedTicks + " ticks at amplifier " + expectedAmp
                                    + " for " + quality + ", got " + applied);
                }
            }
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void diamondFoodEffectsPreserveDurationOnlyEffectLevels(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            record EffectSpec(String id, int diamondAmplifier) {}
            var specs = List.of(
                    new EffectSpec("minecraft:slow_falling", 0),
                    new EffectSpec("minecraft:fire_resistance", 0),
                    new EffectSpec("minecraft:night_vision", 0),
                    new EffectSpec("kaleidoscope_world_liquor:creative_flight", 0),
                    new EffectSpec("kaleidoscope_world_liquor:captain_gift", 0),
                    new EffectSpec("kaleidoscope_tavern:ardent_heat", 0),
                    new EffectSpec("kaleidoscope_tavern:grass_stealth", 0),
                    new EffectSpec("fruitsdelight:leaf_piercing", 0),
                    new EffectSpec("fruitsdelight:shrinking", 0),
                    new EffectSpec("minecraft:strength", 2),
                    new EffectSpec("kaleidoscope_tavern:vision", 2),
                    new EffectSpec("kaleidoscope_world_liquor:beheading", 2)
            );
            var food = new FoodProperties.Builder();
            for (var spec : specs) {
                var target = effect(spec.id());
                helper.assertTrue(target != null, "Load the registered effect " + spec.id());
                food.effect(() -> new MobEffectInstance(target, 300, 0), 0.25F);
            }
            food.effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 300, 2), 0.75F);
            var apple = new ItemStack(Items.APPLE);
            QualityUtils.applyQuality(apple, Quality.DIAMOND);
            var effects = FoodUtils.handleFoodProperties(apple, food.build()).getEffects();
            for (var spec : specs) {
                var adjusted = findEffect(effects, effect(spec.id()));
                helper.assertTrue(adjusted != null && adjusted.getFirst().getDuration() == 900
                                && adjusted.getFirst().getAmplifier() == spec.diamondAmplifier()
                                && adjusted.getSecond() == 0.75F,
                        "Diamond food triples duration and raises chance for " + spec.id()
                                + " with amplifier " + spec.diamondAmplifier() + ", got " + adjusted);
            }
            var blindness = findEffect(effects, MobEffects.BLINDNESS);
            helper.assertTrue(blindness != null && blindness.getFirst().getDuration() == 100
                            && blindness.getFirst().getAmplifier() == 0 && blindness.getSecond() == 0.25F,
                    "Ordinary food still reduces harmful Blindness through QF, got " + blindness);

            var higherLevel = FoodUtils.modifyEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 1), Quality.DIAMOND);
            helper.assertTrue(higherLevel.isPresent() && higherLevel.get().getDuration() == 900
                            && higherLevel.get().getAmplifier() == 1,
                    "Duration-only scaling preserves a nonzero base amplifier, got " + higherLevel);
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void longIslandIcedTeaAppliesRespawnEffectsByQuality(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "RespawnTest"));
            var origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
            var tea = new ItemStack(item("kaleidoscope_world_liquor:long_island_iced_tea"));
            var hunger = new MobEffectInstance(MobEffects.HUNGER, 300, 0);
            var regeneration = new MobEffectInstance(MobEffects.REGENERATION, 300, 1);
            var absorption = new MobEffectInstance(MobEffects.ABSORPTION, 600, 1);
            try {
                for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                    player.removeAllEffects();
                    player.setPos(origin.x, origin.y, origin.z);
                    TavernQuality.qualify(tea, quality).finishUsingItem(helper.getLevel(), player);

                    boolean grantsHunger = quality == Quality.NONE || quality == Quality.IRON;
                    helper.assertTrue(grantsHunger ? hunger.equals(player.getEffect(MobEffects.HUNGER))
                                    : !player.hasEffect(MobEffects.HUNGER),
                            "Long Island Iced Tea grants 15s Hunger I at ordinary or iron quality: " + quality);
                    helper.assertTrue(grantsHunger ? !player.hasEffect(MobEffects.REGENERATION)
                                    : regeneration.equals(player.getEffect(MobEffects.REGENERATION)),
                            "Long Island Iced Tea grants 15s Regeneration II at gold and diamond quality: " + quality);
                    helper.assertTrue(quality == Quality.DIAMOND ? absorption.equals(player.getEffect(MobEffects.ABSORPTION))
                                    : !player.hasEffect(MobEffects.ABSORPTION),
                            "Long Island Iced Tea grants 30s Absorption II at diamond quality: " + quality);
                }
            } finally {
                player.removeAllEffects();
            }
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void screwdriverUpsideDownRangeScalesByQuality(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            Quality[] qualities = {Quality.NONE, Quality.GOLD, Quality.DIAMOND};
            int[] ranges = {16, 24, 32};
            var level = helper.getLevel();
            var drinker = EntityType.COW.create(level);
            var center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
            drinker.setPos(center.x, center.y, center.z);
            var screwdriver = new ItemStack(item("kaleidoscope_tavern:screwdriver"));
            var upsideDown = effect("kaleidoscope_tavern:upside_down");

            for (int i = 0; i < qualities.length; i++) {
                int range = ranges[i];
                var inside = EntityType.PIG.create(level);
                inside.setPos(center.x + range, center.y, center.z);
                var outside = EntityType.PIG.create(level);
                // The sum of the cow and pig half widths is less than one block.
                outside.setPos(center.x + range + 1, center.y, center.z);
                try {
                    helper.assertTrue(level.addFreshEntity(inside) && level.addFreshEntity(outside),
                            "Spawn both pigs for the " + range + "-block Upside Down test");
                    TavernQuality.qualify(screwdriver, qualities[i]).finishUsingItem(level, drinker);
                    helper.assertTrue(Component.literal("Grumm").equals(inside.getCustomName()) && !outside.hasCustomName(),
                            "Drinking " + qualities[i] + " Screwdriver applies Upside Down at " + range + " blocks");

                    inside.setCustomName(null);
                    upsideDown.applyEffectTick(drinker, i);
                    helper.assertTrue(Component.literal("Grumm").equals(inside.getCustomName()) && !outside.hasCustomName(),
                            "Upside Down effect ticks use the same " + range + "-block range");
                } finally {
                    inside.discard();
                    outside.discard();
                }
            }
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void godfatherAppliesZenithEffectsByQuality(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            var level = helper.getLevel();
            BlockPos column = helper.absolutePos(new BlockPos(2, 0, 2));
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            BlockPos surface = new BlockPos(column.getX(), Math.max(groundY, column.getY()) + 4, column.getZ());
            level.setBlockAndUpdate(surface, Blocks.STONE.defaultBlockState());
            Vec3 origin = Vec3.atBottomCenterOf(surface.below(3));
            Vec3 destination = Vec3.atBottomCenterOf(surface.above());
            var drinker = EntityType.COW.create(level);
            var godfather = new ItemStack(item("kaleidoscope_tavern:godfather"));
            var zenith = effect("kaleidoscope_tavern:zenith");
            Quality[] qualities = {Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND};
            int[] amplifiers = {0, 0, 1, 2};
            for (int i = 0; i < qualities.length; i++) {
                drinker.removeAllEffects();
                drinker.setPos(origin.x, origin.y, origin.z);
                TavernQuality.qualify(godfather, qualities[i]).finishUsingItem(level, drinker);
                assertZenithEffects(helper, drinker, destination, amplifiers[i], "Godfather " + qualities[i]);
            }

            drinker.removeAllEffects();
            drinker.setPos(origin.x, origin.y, origin.z);
            zenith.applyEffectTick(drinker, 3);
            assertZenithEffects(helper, drinker, destination, 3, "Zenith level IV tick");
        });
        helper.succeed();
    }

    private static void assertZenithEffects(GameTestHelper helper, LivingEntity drinker, Vec3 destination,
                                            int amplifier, String context) {
        helper.assertTrue(drinker.position().equals(destination),
                context + " teleports to " + destination + ", got " + drinker.position());
        var hunger = amplifier == 0 ? new MobEffectInstance(MobEffects.HUNGER, 600, 0) : null;
        var slowFalling = amplifier >= 1 ? new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0) : null;
        var regeneration = amplifier >= 1 ? new MobEffectInstance(MobEffects.REGENERATION, 300, amplifier >= 2 ? 1 : 0) : null;
        var absorption = amplifier >= 2 ? new MobEffectInstance(MobEffects.ABSORPTION, 600, 0) : null;
        helper.assertTrue(Objects.equals(drinker.getEffect(MobEffects.HUNGER), hunger), context + " Hunger: " + hunger);
        helper.assertTrue(Objects.equals(drinker.getEffect(MobEffects.SLOW_FALLING), slowFalling),
                context + " Slow Falling: " + slowFalling);
        helper.assertTrue(Objects.equals(drinker.getEffect(MobEffects.REGENERATION), regeneration),
                context + " Regeneration: " + regeneration);
        helper.assertTrue(Objects.equals(drinker.getEffect(MobEffects.ABSORPTION), absorption),
                context + " Absorption: " + absorption);
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void sculkSpecialShriekAttackDamageScalesByQuality(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            var level = helper.getLevel();
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
            var drinker = EntityType.COW.create(level);
            drinker.moveTo(origin.x, origin.y, origin.z, 0, 0);
            drinker.setHealth(5.0F);
            // Sonic booms can randomly crit through Apothic Attributes. Measure only the drink's multiplier.
            var critDamage = ForgeRegistries.ATTRIBUTES.getValue(id("attributeslib:crit_damage"));
            if (critDamage != null && drinker.getAttributes().hasAttribute(critDamage)) {
                drinker.getAttribute(critDamage).setBaseValue(1.0);
            }
            var sculkSpecial = new ItemStack(item("kaleidoscope_tavern:sculk_special"));
            var shriekAttack = effect("kaleidoscope_tavern:shriek_attack");
            Quality[] qualities = {Quality.NONE, Quality.GOLD, Quality.DIAMOND};
            float[] multipliers = {1.2F, 1.5F, 1.8F};
            for (int i = 0; i < qualities.length; i++) {
                var target = EntityType.COW.create(level);
                target.setPos(origin.x, origin.y, origin.z + 4);
                // Leave enough health to observe excess damage instead of capping it at the cow's normal 10 HP.
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
                target.setHealth(target.getMaxHealth());
                float targetHealth = target.getHealth();
                float expectedDamage = drinker.getHealth() * multipliers[i];
                try {
                    helper.assertTrue(level.addFreshEntity(target), "Spawn the target in front of the drinker");
                    TavernQuality.qualify(sculkSpecial, qualities[i]).finishUsingItem(level, drinker);
                    float dealtDamage = targetHealth - target.getHealth();
                    helper.assertTrue(Math.abs(dealtDamage - expectedDamage) < 1.0E-4F,
                            qualities[i] + " Sculk Special deals " + expectedDamage + " damage, got " + dealtDamage);

                    target.setHealth(targetHealth);
                    target.invulnerableTime = 0;
                    shriekAttack.applyEffectTick(drinker, i);
                    dealtDamage = targetHealth - target.getHealth();
                    helper.assertTrue(Math.abs(dealtDamage - expectedDamage) < 1.0E-4F,
                            "Shriek Attack tick deals " + expectedDamage + " damage at level " + (i + 1) + ", got " + dealtDamage);
                } finally {
                    target.discard();
                }
            }
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void standardPrimaryDrinkEffectsReadAndApplyAcrossAllQualities(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            Quality[] qualities = {Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND};
            double[] durationMults = {1.0, 1.5, 1.5, 3.0};
            int[] ampAdditions = {0, 0, 1, 2};
            var drinker = EntityType.COW.create(helper.getLevel());

            // 1. Ghastly Spirits: Levitation I (15s) scales up across all four qualities; Slow Falling keeps beneficial QF scaling.
            var ghastly = item("dungeonsdelight:ghastly_spirits");
            for (int i = 0; i < qualities.length; i++) {
                var stack = qualifyStandardDrink(ghastly, qualities[i]);
                var props = stack.getFoodProperties(drinker);
                var lev = findEffect(props.getEffects(), MobEffects.LEVITATION);
                int expectedDur = (int) (300 * durationMults[i]);
                int expectedAmp = ampAdditions[i];
                helper.assertTrue(lev != null && lev.getFirst().getDuration() == expectedDur
                                && lev.getFirst().getAmplifier() == expectedAmp && lev.getSecond() == 1.0F,
                        "Ghastly Spirits getFoodProperties scales Levitation at " + qualities[i] + ": " + lev);
                drinker.removeAllEffects();
                stack.copy().finishUsingItem(helper.getLevel(), drinker);
                var applied = drinker.getEffect(MobEffects.LEVITATION);
                helper.assertTrue(applied != null && applied.getDuration() == expectedDur
                                && applied.getAmplifier() == expectedAmp,
                        "Drinking Ghastly Spirits applies Levitation at " + qualities[i] + ": " + applied);
            }

            // 2. Withering Dross: Blindness stays at level I, while Weakness, Slowness and Wither also scale in level.
            var dross = item("brewinandchewin:withering_dross");
            var tipsy = effect("brewinandchewin:tipsy");
            var intoxication = effect("brewinandchewin:intoxication");
            record BaseEffect(MobEffect mobEffect, int ticks) {}
            List<BaseEffect> drossEffects = List.of(
                    new BaseEffect(MobEffects.BLINDNESS, 200),
                    new BaseEffect(MobEffects.WEAKNESS, 3000),
                    new BaseEffect(MobEffects.MOVEMENT_SLOWDOWN, 3000),
                    new BaseEffect(MobEffects.WITHER, 1200)
            );
            for (int i = 0; i < qualities.length; i++) {
                var stack = qualifyStandardDrink(dross, qualities[i]);
                var readEffects = stack.getFoodProperties(drinker).getEffects();
                for (var spec : drossEffects) {
                    var found = findEffect(readEffects, spec.mobEffect());
                    int expectedDur = (int) (spec.ticks() * durationMults[i]);
                    int expectedAmp = spec.mobEffect() == MobEffects.BLINDNESS ? 0 : ampAdditions[i];
                    helper.assertTrue(found != null && found.getFirst().getDuration() == expectedDur
                                    && found.getFirst().getAmplifier() == expectedAmp && found.getSecond() == 1.0F,
                            "Withering Dross getFoodProperties keeps " + spec.mobEffect() + " at " + qualities[i] + ": " + found);
                }
                if (qualities[i] == Quality.DIAMOND) {
                    helper.assertTrue(findEffect(readEffects, intoxication) == null,
                            "Unlisted harmful Intoxication on Withering Dross still follows QF removal at DIAMOND");
                }
                drinker.removeAllEffects();
                stack.copy().finishUsingItem(helper.getLevel(), drinker);
                for (var spec : drossEffects) {
                    var applied = drinker.getEffect(spec.mobEffect());
                    int expectedDur = (int) (spec.ticks() * durationMults[i]);
                    int expectedAmp = spec.mobEffect() == MobEffects.BLINDNESS ? 0 : ampAdditions[i];
                    helper.assertTrue(applied != null && applied.getDuration() == expectedDur
                                    && applied.getAmplifier() == expectedAmp,
                            "Drinking Withering Dross applies " + spec.mobEffect() + " at " + qualities[i] + ": " + applied);
                }
            }
            drinker.removeAllEffects();
            qualifyStandardDrink(dross, Quality.DIAMOND).finishUsingItem(helper.getLevel(), drinker);
            var diamondWither = drinker.getEffect(MobEffects.WITHER);
            helper.assertTrue(diamondWither != null && diamondWither.getAmplifier() == 2 && diamondWither.getDuration() == 3600,
                    "Diamond Withering Dross applies Wither III for 180s (3600 ticks), got " + diamondWither);
            helper.assertTrue(tipsy == null || findEffect(qualifyStandardDrink(dross, Quality.DIAMOND).getFoodProperties(drinker).getEffects(), tipsy) != null
                            || findEffect(qualifyStandardDrink(dross, Quality.NONE).getFoodProperties(drinker).getEffects(), tipsy) == null,
                    "Tipsy keeps its original QF handling");

            // 3. Dread Nog: Bad Omen I (60 min = 72000t) scales across all qualities and stacks up to V (amp 4) taking max duration.
            var dreadNog = item("brewinandchewin:dread_nog");
            for (int i = 0; i < qualities.length; i++) {
                var stack = qualifyStandardDrink(dreadNog, qualities[i]);
                var badOmen = findEffect(stack.getFoodProperties(drinker).getEffects(), MobEffects.BAD_OMEN);
                int expectedDur = (int) (72000 * durationMults[i]);
                int expectedAmp = ampAdditions[i];
                helper.assertTrue(badOmen != null && badOmen.getFirst().getDuration() == expectedDur
                                && badOmen.getFirst().getAmplifier() == expectedAmp && badOmen.getSecond() == 1.0F,
                        "Dread Nog getFoodProperties scales Bad Omen at " + qualities[i] + ": " + badOmen);
                drinker.removeAllEffects();
                stack.copy().finishUsingItem(helper.getLevel(), drinker);
                var applied = drinker.getEffect(MobEffects.BAD_OMEN);
                helper.assertTrue(applied != null && applied.getDuration() == expectedDur
                                && applied.getAmplifier() == expectedAmp,
                        "Single Dread Nog applies scaled Bad Omen at " + qualities[i] + ": " + applied);
            }
            // Repeated drinking stacking: NONE -> NONE (II, 72000) -> DIAMOND (V capped, 216000) -> DIAMOND (stays V, 216000)
            drinker.removeAllEffects();
            qualifyStandardDrink(dreadNog, Quality.NONE).finishUsingItem(helper.getLevel(), drinker);
            qualifyStandardDrink(dreadNog, Quality.NONE).finishUsingItem(helper.getLevel(), drinker);
            var stacked = drinker.getEffect(MobEffects.BAD_OMEN);
            helper.assertTrue(stacked != null && stacked.getAmplifier() == 1 && stacked.getDuration() == 72000,
                    "Two ordinary Dread Nogs stack to Bad Omen II (60 min), got " + stacked);
            qualifyStandardDrink(dreadNog, Quality.DIAMOND).finishUsingItem(helper.getLevel(), drinker);
            stacked = drinker.getEffect(MobEffects.BAD_OMEN);
            helper.assertTrue(stacked != null && stacked.getAmplifier() == 4 && stacked.getDuration() == 216000,
                    "Drinking diamond Dread Nog after II caps at Bad Omen V and takes the longer 180 min duration, got " + stacked);
            qualifyStandardDrink(dreadNog, Quality.NONE).finishUsingItem(helper.getLevel(), drinker);
            stacked = drinker.getEffect(MobEffects.BAD_OMEN);
            helper.assertTrue(stacked != null && stacked.getAmplifier() == 4 && stacked.getDuration() == 216000,
                    "Drinking ordinary Dread Nog at V keeps level V and preserves the longer 180 min duration, got " + stacked);

            // 4. Glittering Grenadine: Glowing (30s = 600t) scales duration across all qualities.
            var grenadine = item("brewinandchewin:glittering_grenadine");
            for (int i = 0; i < qualities.length; i++) {
                var stack = qualifyStandardDrink(grenadine, qualities[i]);
                var glowing = findEffect(stack.getFoodProperties(drinker).getEffects(), MobEffects.GLOWING);
                int expectedDur = (int) (600 * durationMults[i]);
                helper.assertTrue(glowing != null && glowing.getFirst().getDuration() == expectedDur
                                && glowing.getFirst().getAmplifier() == 0 && glowing.getSecond() == 1.0F,
                        "Glittering Grenadine getFoodProperties scales Glowing at " + qualities[i] + ": " + glowing);
                drinker.removeAllEffects();
                stack.copy().finishUsingItem(helper.getLevel(), drinker);
                var applied = drinker.getEffect(MobEffects.GLOWING);
                helper.assertTrue(applied != null && applied.getDuration() == expectedDur && applied.getAmplifier() == 0,
                        "Drinking Glittering Grenadine applies Glowing at " + qualities[i] + ": " + applied);
            }

            // 5. Scarlet Mist: Youkaified I (60s = 1200t) scales level/duration and increases MAX_HEALTH from +20 to +60.
            var scarletMist = item("youkaishomecoming:scarlet_mist");
            var youkaified = effect("youkaishomecoming:youkaified");
            var scarletDrinker = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ScarletMistTest"));
            scarletDrinker.removeAllEffects();
            double baseMaxHealth = scarletDrinker.getAttributeValue(Attributes.MAX_HEALTH);
            double[] expectedBonus = {20.0, 20.0, 40.0, 60.0};
            for (int i = 0; i < qualities.length; i++) {
                var stack = qualifyStandardDrink(scarletMist, qualities[i]);
                var read = findEffect(stack.getFoodProperties(scarletDrinker).getEffects(), youkaified);
                int expectedDur = (int) (1200 * durationMults[i]);
                int expectedAmp = ampAdditions[i];
                helper.assertTrue(read != null && read.getFirst().getDuration() == expectedDur
                                && read.getFirst().getAmplifier() == expectedAmp && read.getSecond() == 1.0F,
                        "Scarlet Mist getFoodProperties scales Youkaified at " + qualities[i] + ": " + read);
                scarletDrinker.removeAllEffects();
                stack.copy().finishUsingItem(helper.getLevel(), scarletDrinker);
                var applied = scarletDrinker.getEffect(youkaified);
                double actualBonus = scarletDrinker.getAttributeValue(Attributes.MAX_HEALTH) - baseMaxHealth;
                helper.assertTrue(applied != null && applied.getDuration() == expectedDur
                                && applied.getAmplifier() == expectedAmp
                                && Math.abs(actualBonus - expectedBonus[i]) < 1.0E-4,
                        "Scarlet Mist at " + qualities[i] + " grants +" + expectedBonus[i] + " max health, got +" + actualBonus);
            }
            scarletDrinker.removeAllEffects();
        });
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty", timeoutTicks = 40)
    public static void unlistedDrinksAndEffectsFollowOriginalQfRules(GameTestHelper helper) {
        withPackQualityConfig(() -> {
            var drinker = EntityType.COW.create(helper.getLevel());

            // Control 1: Bellini Cocktail's 5s Nausea is NOT in the primary-effect table and follows normal QF harmful scaling.
            var bellini = item("fruitsdelight:bellini_cocktail");
            var belliniNone = findEffect(qualifyStandardDrink(bellini, Quality.NONE).getFoodProperties(drinker).getEffects(), MobEffects.CONFUSION);
            var belliniIron = findEffect(qualifyStandardDrink(bellini, Quality.IRON).getFoodProperties(drinker).getEffects(), MobEffects.CONFUSION);
            var belliniGold = findEffect(qualifyStandardDrink(bellini, Quality.GOLD).getFoodProperties(drinker).getEffects(), MobEffects.CONFUSION);
            var belliniDiamond = findEffect(qualifyStandardDrink(bellini, Quality.DIAMOND).getFoodProperties(drinker).getEffects(), MobEffects.CONFUSION);
            helper.assertTrue(belliniNone != null && belliniNone.getFirst().getDuration() == 100 && belliniNone.getSecond() == 1.0F,
                    "Ordinary Bellini keeps its base 5s Nausea, got " + belliniNone);
            helper.assertTrue(belliniIron != null && belliniIron.getFirst().getDuration() == 66
                            && Math.abs(belliniIron.getSecond() - 0.7F) < 1.0E-4,
                    "Iron Bellini reduces Nausea to 66 ticks and 70% probability, got " + belliniIron);
            helper.assertTrue(belliniGold == null && belliniDiamond == null,
                    "Gold and Diamond Bellini remove Nausea via normal QF harmful scaling");

            // Control 2: Listed drink preserves order, clamps probability to [0, 1], keeps item-attached extra QF effects,
            // and still delegates unlisted harmful effects to the original QF handler.
            var drossDiamond = qualifyStandardDrink(item("brewinandchewin:withering_dross"), Quality.DIAMOND);
            var extraTag = new CompoundTag();
            extraTag.putDouble("chance", 0.5);
            new MobEffectInstance(MobEffects.LUCK, 100, 0).save(extraTag);
            var extraList = new ListTag();
            extraList.add(extraTag);
            drossDiamond.getOrCreateTagElement("quality_food").put("effects", extraList);

            var custom = new FoodProperties.Builder()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.WITHER, 100, 0), 0.75F)
                    .effect(() -> new MobEffectInstance(MobEffects.POISON, 100, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.WEAKNESS, 200, 0), 0.25F)
                    .build();
            var handled = FoodUtils.handleFoodProperties(drossDiamond, custom).getEffects();
            helper.assertTrue(handled.size() == 4
                            && handled.get(0).getFirst().getEffect() == MobEffects.REGENERATION
                            && handled.get(1).getFirst().getEffect() == MobEffects.WITHER
                            && handled.get(1).getFirst().getDuration() == 300
                            && handled.get(1).getFirst().getAmplifier() == 2
                            && handled.get(1).getSecond() == 1.0F
                            && handled.get(2).getFirst().getEffect() == MobEffects.WEAKNESS
                            && handled.get(2).getFirst().getDuration() == 600
                            && handled.get(2).getFirst().getAmplifier() == 2
                            && Math.abs(handled.get(2).getSecond() - 0.75F) < 1.0E-4
                            && handled.get(3).getFirst().getEffect() == MobEffects.LUCK
                            && Math.abs(handled.get(3).getSecond() - 0.5F) < 1.0E-4,
                    "Preserve entry order, clamp probability, drop unlisted Poison, and append extra NBT effects: " + handled);
        });
        helper.succeed();
    }

    static void withPackQualityConfig(Runnable test) {
        Map<Quality, double[]> savedDoubles = new EnumMap<>(Quality.class);
        Map<Quality, Integer> savedAmps = new EnumMap<>(Quality.class);
        for (Quality quality : List.of(Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            QualityConfig config = ServerConfig.QUALITY_CONFIG.get(quality);
            if (config == null) continue;
            savedDoubles.put(quality, new double[]{config.durationMultiplier.get(), config.probabilityAddition.get()});
            savedAmps.put(quality, config.amplifierAddition.get());
        }
        try {
            setQualityConfig(Quality.IRON, 1.5, 0, 0.3);
            setQualityConfig(Quality.GOLD, 1.5, 1, 0.4);
            setQualityConfig(Quality.DIAMOND, 3.0, 2, 0.5);
            test.run();
        } finally {
            savedDoubles.forEach((quality, values) -> setQualityConfig(quality, values[0], savedAmps.get(quality), values[1]));
        }
    }

    private static void setQualityConfig(Quality quality, double durationMultiplier, int amplifierAddition, double probabilityAddition) {
        QualityConfig config = ServerConfig.QUALITY_CONFIG.get(quality);
        if (config == null) return;
        config.durationMultiplier.set(durationMultiplier);
        config.amplifierAddition.set(amplifierAddition);
        config.probabilityAddition.set(probabilityAddition);
    }

    private static ItemStack qualifyStandardDrink(Item item, Quality quality) {
        var stack = QualityFoodFluidsApi.clearItemQuality(new ItemStack(item));
        if (quality != Quality.NONE) QualityUtils.applyQuality(stack, quality);
        return stack;
    }

    private static Pair<MobEffectInstance, Float> findEffect(List<Pair<MobEffectInstance, Float>> effects, MobEffect target) {
        return effects.stream().filter(entry -> entry.getFirst().getEffect() == target).findFirst().orElse(null);
    }

    private static Item item(String value) { return ForgeRegistries.ITEMS.getValue(id(value)); }

    private static MobEffect effect(String value) { return ForgeRegistries.MOB_EFFECTS.getValue(id(value)); }

    private static TavernBarrelBatch batch(BarrelBlockEntity barrel) {
        return ((TavernBarrelAccess) barrel).createdelightcore$getQualityBatch();
    }

    private static List<Item> cocktailItems() {
        return ForgeRegistries.ITEMS.getValues().stream()
                .filter(item -> item instanceof CocktailBlockItem && TavernQuality.supportsQuality(new ItemStack(item))).toList();
    }

    private static BarrelBlockEntity barrel(GameTestHelper helper) {
        var block = ForgeRegistries.BLOCKS.getValue(id("kaleidoscope_tavern:barrel"));
        var barrel = new BarrelBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)), block.defaultBlockState());
        barrel.setLevel(helper.getLevel());
        barrel.setOpen(false);
        return barrel;
    }

    private static void assertNoBrewedOutput(GameTestHelper helper, BarrelBlockEntity barrel) {
        helper.assertTrue(barrel.getOutput().getStackInSlot(0).isEmpty()
                        && barrel.getOutput().extractItem(0, 64, false).isEmpty(),
                "Unfinished wine does not exist in the real output inventory, even for direct extraction");
        for (int index = 0; index <= Direction.values().length; index++) {
            Direction side = index < Direction.values().length ? Direction.values()[index] : null;
            var fluid = barrel.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
            if (fluid == null) continue;
            for (int tank = 0; tank < fluid.getTanks(); tank++) {
                helper.assertTrue(fluid.getFluidInTank(tank).isEmpty(),
                        "The actual fluid view contains no unfinished wine from " + side);
            }
            helper.assertTrue(fluid.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE).isEmpty()
                            && fluid.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                    "No barrel fluid capability can expose or extract unfinished wine from " + side);
        }
    }

    private static ItemStack wine() { return new ItemStack(ForgeRegistries.ITEMS.getValue(id("kaleidoscope_tavern:wine"))); }

    private static BarrelRecipe recipe(ItemStack output) {
        return new BarrelRecipe(id("createdelight:test/tavern_wine"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.APPLE)),
                ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice")), Ingredient.of(Items.GLASS_BOTTLE), output, 1);
    }

    private static void start(BarrelBlockEntity barrel, BarrelRecipe recipe, Level level) throws Exception {
        invoke(barrel, "lambda$tick$0", new Class<?>[]{BarrelRecipeContainer.class, Level.class, BarrelRecipe.class},
                new BarrelRecipeContainer(barrel.getIngredient(), barrel.getFluid()), level, recipe);
    }

    private static Object invoke(BarrelBlockEntity barrel, String name, Class<?>[] parameters, Object... args) throws Exception {
        var method = BarrelBlockEntity.class.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method.invoke(barrel, args);
    }

    private static RandomSource qffRandom() throws Exception {
        var field = QualityFoodFluidsCreateRules.class.getDeclaredField("RANDOM");
        field.setAccessible(true);
        return (RandomSource) field.get(null);
    }

    private static String translation(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }

    private static ResourceLocation id(String value) { return ResourceLocation.tryParse(value); }
}
