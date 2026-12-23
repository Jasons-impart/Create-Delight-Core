package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.BarrelBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.DrinkBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.mixology.ShakerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.ShakerItem;
import com.github.ysbbbbbb.kaleidoscopetavern.item.SignatureCocktailBlockItem;
import com.github.ysbbbbbb.kaleidoscopetavern.util.CocktailEffectHelper;
import com.mojang.authlib.GameProfile;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelAccess;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelBatch;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelFluidOutput;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import io.github.jasonsimpart.createdelightcore.content.fluid.FixedItemFluidHandler;
import io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class TavernFluidOutputGameTests {
    static final String CIDER_ITEM = "farmersdelight:apple_cider";
    static final String CIDER_FLUID = "farmersrespite:apple_cider";
    static final String GLASS = "minecraft:glass_bottle";
    private static ItemStack earlyCider;

    @Mod.EventBusSubscriber(modid = CreateDelightCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Fixtures {
        @SubscribeEvent
        public static void register(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                earlyCider = cider();
                ItemFluidContainers.register(CIDER_ITEM, CIDER_FLUID, 250, GLASS);
                ItemFluidContainers.register("minecraft:carrot", CIDER_FLUID, 100, GLASS);
                ItemFluidContainers.register("minecraft:golden_carrot", CIDER_FLUID, 500, GLASS);
                ItemFluidContainers.registerIfPresent("minecraft:beetroot", "createdelight:test_missing_fluid", 250, GLASS);
                ItemFluidContainers.registerIfPresent("youkaishomecoming:mead", "youkaishomecoming:mead", 250, GLASS);
                // Fixed container registered without Tavern barrel eligibility (use cookie to avoid colliding with TavernBarrelPourGameTests' apple).
                ItemFluidContainers.register("minecraft:cookie", CIDER_FLUID, 250, GLASS);
                // Legacy facade registration shares the canonical content.fluid registry without granting barrel eligibility.
                io.github.jasonsimpart.createdelightcore.compat.alcohol.ItemFluidContainers.register("minecraft:pumpkin_pie", CIDER_FLUID, 250, GLASS);
                // 6.2.5 / 6.2.5b fixtures: external shaker base/mixer without crafting remainder, milk bottle, and NCD seasoning bottle.
                ItemFluidContainers.register("minecraft:melon_slice", CIDER_FLUID, 250, GLASS);
                ItemFluidContainers.register("minecraft:dried_kelp", "farmersrespite:green_tea", 250, GLASS);
                ItemFluidContainers.register("minecraft:clay_ball", "minecraft:water", 250, GLASS);
                ItemFluidContainers.registerIfPresent("farmersdelight:milk_bottle", "minecraft:milk", 250, GLASS);
                ItemFluidContainers.registerIfPresent("northeast_china_delight:vinegar", "kaleidoscope_tavern:grape_juice", 250, GLASS);
                TavernBarrelFluidOutput.allowFixedOutput(CIDER_ITEM);
                TavernBarrelFluidOutput.allowFixedOutput("minecraft:carrot");
                TavernBarrelFluidOutput.allowFixedOutput("minecraft:golden_carrot");
                // Barrel eligibility declared without fixed container registration.
                TavernBarrelFluidOutput.allowFixedOutput("minecraft:baked_potato");
                TavernBarrelFluidOutput.allowFixedOutputIfPresent("createdelight:test_missing_barrel_item");
            });
        }
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fixedBottlesDrainWholeServingsAndKeepExistingCapabilities(GameTestHelper helper) {
        helper.assertTrue(earlyCider.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent(),
                "Bottles built before registration was frozen get the fallback on query");
        ItemFluidContainers.register(CIDER_ITEM, CIDER_FLUID, 250, GLASS);
        helper.assertTrue(ItemFluidContainers.find(new ItemStack(Items.BEETROOT)) == null
                        && invalid(() -> ItemFluidContainers.register(CIDER_ITEM, CIDER_FLUID, 249, GLASS))
                        && invalid(() -> ItemFluidContainers.register(CIDER_ITEM, CIDER_FLUID, 0, GLASS))
                        && invalid(() -> ItemFluidContainers.register(CIDER_ITEM, CIDER_FLUID, 1.5, GLASS))
                        && invalid(() -> ItemFluidContainers.registerIfPresent("invalid$id", CIDER_FLUID, 250, GLASS)),
                "Optional missing entries are skipped and invalid or conflicting entries are rejected");
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            ItemStack bottle = TavernQuality.qualify(cider(), quality);
            CompoundTag before = bottle.save(new CompoundTag());
            var handler = bottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            FluidStack held = handler.getFluidInTank(0);
            helper.assertTrue(held.getFluid() == ciderFluid() && held.getAmount() == 250
                            && QualityFoodFluidsApi.getQuality(held) == quality && handler.getTankCapacity(0) == 250
                            && handler.getFluidInTank(1).isEmpty() && handler.fill(held, FluidAction.EXECUTE) == 0,
                    "The fixed bottle exposes its registered serving and exact quality");
            FluidStack wrongNbt = held.copy();
            wrongNbt.getOrCreateTag().putString("different", "identity");
            helper.assertTrue(handler.drain(249, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(wrongNbt, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(held, FluidAction.SIMULATE).getAmount() == 250
                            && handler.drain(300, FluidAction.SIMULATE).getAmount() == 250
                            && bottle.save(new CompoundTag()).equals(before),
                    "Only complete matching servings drain; simulation leaves the bottle untouched");
            helper.assertTrue(handler.drain(held, FluidAction.EXECUTE).getAmount() == 250
                            && handler.getContainer().is(Items.GLASS_BOTTLE) && !handler.getContainer().hasTag()
                            && bottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new) == handler
                            && handler.drain(250, FluidAction.EXECUTE).isEmpty(),
                    "Execution returns a clean bottle and does not refill the cached handler");
            var savedBottle = ItemStack.of(before).copyWithCount(2);
            var stacked = savedBottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            helper.assertTrue(stacked.drain(250, FluidAction.EXECUTE).isEmpty()
                            && savedBottle.split(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                            .drain(250, FluidAction.EXECUTE).getAmount() == 250,
                    "Saved bottles have independent handlers and stacks must supply one item per operation");
        }
        var nativeMead = new ItemStack(ForgeRegistries.ITEMS.getValue(id("youkaishomecoming:mead")));
        helper.assertTrue(nativeMead.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                        .getClass() != FixedItemFluidHandler.class,
                "An existing Youkai drink handler has priority over the fixed fallback");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void selectionUsesRegistrationCarrierAndActualServingCount(GameTestHelper helper) {
        var glass = Ingredient.of(Items.GLASS_BOTTLE);
        var recipe = id("createdelight:test/sizes");
        var smallStack = new ItemStack(Items.CARROT, 16);
        smallStack.invalidateCaps();
        helper.assertTrue(!smallStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent(),
                "The recipe can be resolved without consulting the bottle capability");
        var small = TavernBarrelFluidOutput.select(recipe, smallStack, glass, 3);
        var large = TavernBarrelFluidOutput.select(recipe, new ItemStack(Items.GOLDEN_CARROT, 8), glass, 3);
        helper.assertTrue(small != null && small.completeBrewing(Quality.NONE) && small.amount() == 1600
                        && large != null && large.completeBrewing(Quality.NONE) && large.amount() == 4000
                        && TavernBarrelFluidOutput.select(recipe, new ItemStack(Items.GOLDEN_CARROT, 9), glass, 3) == null,
                "The actual assembled count times 100 or 500 mB is checked against capacity");
        helper.assertTrue(TavernBarrelFluidOutput.select(recipe, cider(), Ingredient.of(Items.BUCKET), 3) == null
                        && TavernBarrelFluidOutput.select(recipe, new ItemStack(Items.HONEY_BOTTLE), glass, 3) == null,
                "Wrong carriers and unregistered drinks use item output");
        helper.assertTrue(small.transferServing(result -> false).isEmpty() && small.amount() == 1600,
                "A rejected delivery does not debit the tank");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void pipePersistsTheExactRemainderOfMigratedStock(GameTestHelper helper) {
        if (!ModList.get().isLoaded("creategearsandtavern")) { helper.succeed(); return; }
        var relative = new BlockPos(3, 1, 3);
        var barrel = barrel(helper, relative);
        var part = relative.north();
        helper.setBlock(part, barrel.getBlockState().setValue(BarrelBlock.INDEX, 1));
        barrel.tick(helper.getLevel());
        var proxy = helper.getLevel().getBlockEntity(helper.absolutePos(part));
        var proxyPipe = proxy.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        IFluidHandler pipe = barrel.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        helper.assertTrue(!barrel.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).isPresent(),
                "The new stock respects CGT's existing side rules");

        var recipe = recipe(cider(), Ingredient.of(Items.GLASS_BOTTLE));
        loadLegacy(barrel, recipe, TavernQuality.qualify(cider(), Quality.GOLD).copyWithCount(16), 2);
        withRecipe(helper, recipe, () -> barrel.tick(helper.getLevel()));
        FluidStack served = pipe.getFluidInTank(0);
        helper.assertTrue(served.getFluid() == ciderFluid() && served.getAmount() == 4000
                        && pipe.getTankCapacity(0) == 4000 && proxyPipe.getFluidInTank(0).getAmount() == 4000
                        && barrel.getOutput().getStackInSlot(0).isEmpty() && barrel.getFluid().isEmpty()
                        && QualityFoodFluidsApi.getQuality(served) == Quality.GOLD,
                "The controller and proxy see the same migrated stock and there is no item inventory");
        served.setAmount(100);
        var wrongQuality = QualityFoodFluidsApi.withQuality(served, Quality.IRON);
        helper.assertTrue(proxyPipe.drain(wrongQuality, FluidAction.EXECUTE).isEmpty()
                        && proxyPipe.fill(served, FluidAction.EXECUTE) == 0
                        && proxyPipe.drain(served, FluidAction.SIMULATE).getAmount() == 100
                        && pipe.getFluidInTank(0).getAmount() == 4000,
                "The output is drain-only and simulation matches exact NBT without changing stock");
        helper.assertTrue(proxyPipe.drain(served, FluidAction.EXECUTE).getAmount() == 100
                        && pipe.getFluidInTank(0).getAmount() == 3900, "The proxy debits the controller");
        barrel.tick(helper.getLevel());
        helper.assertTrue(QualityFoodFluidsApi.getQuality(pipe.getFluidInTank(0)) == Quality.DIAMOND
                        && QualityFoodFluidsApi.getQuality(served) == Quality.GOLD,
                "Aging upgrades only the wine still in the tank");

        helper.assertTrue(pipe.drain(3750, FluidAction.EXECUTE).getAmount() == 3750,
                "A pipe can leave less liquid than one serving");
        barrel.load(barrel.saveWithoutMetadata());
        helper.assertTrue(pipe.getFluidInTank(0).getAmount() == 150
                        && QualityFoodFluidsApi.getQuality(pipe.getFluidInTank(0)) == Quality.DIAMOND,
                "A reload preserves the exact remainder and its quality");
        helper.assertTrue(pipe.drain(600, FluidAction.EXECUTE).getAmount() == 150
                        && barrel.getBrewLevel() == 0 && ((TavernBarrelAccess) barrel).createdelightcore$getQualityBatch() == null,
                "A pipe can finish the batch with the exact remainder");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void nativeCgtVariantReturnsToAPlacedBottle(GameTestHelper helper) {
        if (!ModList.get().isLoaded("creategearsandtavern")) { helper.succeed(); return; }
        var barrel = barrel(helper, new BlockPos(3, 1, 3));
        var wine = new ItemStack(ModItems.WINE.get());
        wine.getOrCreateTag().putString("Producer", "native-variant");
        var recipe = recipe(wine, Ingredient.of(ModItems.EMPTY_BOTTLE.get()));
        loadLegacy(barrel, recipe, wine, 100);
        withRecipe(helper, recipe, () -> barrel.tick(helper.getLevel()));
        var pipe = barrel.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var fluid = pipe.getFluidInTank(0);
        helper.assertTrue(ForgeRegistries.FLUIDS.getKey(fluid.getFluid()).getNamespace().equals("creategearsandtavern")
                        && fluid.getAmount() == 250 && fluid.hasTag(), "Use the original CGT fluid variant");
        var below = new BlockPos(1, 1, 1);
        var bottle = (BlockItem) ModItems.EMPTY_BOTTLE.get();
        helper.setBlock(below, bottle.getBlock().defaultBlockState());
        barrel.doTapExtract(helper.getLevel(), helper.absolutePos(below.above()));
        var placed = (DrinkBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(below));
        var filled = placed.getItems().get(0);
        helper.assertTrue(filled.is(ModItems.WINE.get()) && QualityUtils.getQuality(filled) == Quality.GOLD
                        && filled.getTag().getString("Producer").equals("native-variant") && fluid.getTag().contains("DrinkVariant")
                        && barrel.getBrewLevel() == 0 && pipe.getFluidInTank(0).isEmpty(),
                "The native placed bottle keeps its identity, all assembled NBT and the last serving's quality");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fixedContainerRegistrationAloneDoesNotEnableBarrelOutputOrDrunk(GameTestHelper helper) {
        var glass = Ingredient.of(Items.GLASS_BOTTLE);
        var recipe = id("createdelight:test/eligibility");
        var cookie = new ItemStack(Items.COOKIE);
        var cookieHandler = cookie.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        helper.assertTrue(cookieHandler.getClass() == FixedItemFluidHandler.class
                        && cookieHandler.drain(250, FluidAction.EXECUTE).getAmount() == 250
                        && cookieHandler.getContainer().is(Items.GLASS_BOTTLE),
                "Unlisted ordinary drink still exposes fixed fluid container capability");
        helper.assertTrue(!TavernBarrelFluidOutput.isFixedOutputAllowed(Items.COOKIE)
                        && TavernBarrelFluidOutput.select(recipe, new ItemStack(Items.COOKIE, 4), glass, 3) == null,
                "Registering a fixed fluid container alone must not grant Tavern barrel fluid output");
        helper.assertTrue(AlcoholDrinks.effects(new ItemStack(Items.COOKIE)).isEmpty()
                        && AlcoholDrinks.tooltipEffects(new ItemStack(Items.COOKIE)).isEmpty(),
                "Registering a fixed fluid container alone must not trigger drunk effects");
        helper.assertTrue(TavernBarrelFluidOutput.isFixedOutputAllowed(Items.BAKED_POTATO)
                        && TavernBarrelFluidOutput.select(recipe, new ItemStack(Items.BAKED_POTATO, 4), glass, 3) == null,
                "Barrel eligibility without a fixed fluid container still uses item output");
        // Frozen state: duplicate optional/existing calls are idempotent; new items and invalid IDs fail.
        TavernBarrelFluidOutput.allowFixedOutputIfPresent("createdelight:test_missing_barrel_item");
        TavernBarrelFluidOutput.allowFixedOutput(CIDER_ITEM);
        boolean closedRejected = false;
        try { TavernBarrelFluidOutput.allowFixedOutput("minecraft:bread"); }
        catch (IllegalStateException expected) { closedRejected = true; }
        helper.assertTrue(closedRejected && invalid(() -> TavernBarrelFluidOutput.allowFixedOutput("invalid$id")),
                "New fixed barrel outputs after freeze and invalid IDs are rejected");
        if (ModList.get().isLoaded("creategearsandtavern")) {
            var nativeWine = new ItemStack(ModItems.WINE.get(), 4);
            helper.assertTrue(!TavernBarrelFluidOutput.isFixedOutputAllowed(ModItems.WINE.get())
                            && TavernBarrelFluidOutput.select(recipe, nativeWine, Ingredient.of(ModItems.EMPTY_BOTTLE.get()), 3) != null,
                    "CGT native drinks continue to use CGT fluid output without fixed allowlist registration");
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void legacyCompatFacadeSharesCanonicalFixedFluidContainerRegistry(GameTestHelper helper) {
        var pie = new ItemStack(Items.PUMPKIN_PIE);
        var canonicalRule = ItemFluidContainers.find(pie);
        var legacyRule = io.github.jasonsimpart.createdelightcore.compat.alcohol.ItemFluidContainers.find(pie);
        helper.assertTrue(canonicalRule != null && canonicalRule == legacyRule
                        && canonicalRule.fluid() == ciderFluid() && canonicalRule.amount() == 250
                        && canonicalRule.emptyContainer() == Items.GLASS_BOTTLE,
                "Legacy facade and canonical ItemFluidContainers share the exact same Rule");
        CompoundTag before = pie.save(new CompoundTag());
        var handler = pie.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        helper.assertTrue(handler.getClass() == FixedItemFluidHandler.class
                        && handler.fill(new FluidStack(ciderFluid(), 250), FluidAction.EXECUTE) == 0
                        && handler.drain(249, FluidAction.EXECUTE).isEmpty()
                        && handler.drain(250, FluidAction.SIMULATE).getAmount() == 250
                        && pie.save(new CompoundTag()).equals(before),
                "Legacy facade registration uses whole-serving drain-only FixedItemFluidHandler");
        helper.assertTrue(handler.drain(250, FluidAction.EXECUTE).getAmount() == 250
                        && handler.getContainer().is(Items.GLASS_BOTTLE)
                        && handler.drain(250, FluidAction.EXECUTE).isEmpty(),
                "Draining executes once and returns a single empty container");
        helper.assertTrue(!TavernBarrelFluidOutput.isFixedOutputAllowed(Items.PUMPKIN_PIE)
                        && TavernBarrelFluidOutput.select(id("createdelight:test/legacy_facade"),
                                new ItemStack(Items.PUMPKIN_PIE, 4), Ingredient.of(Items.GLASS_BOTTLE), 3) == null,
                "Legacy facade registration alone does not grant Tavern barrel output eligibility");
        // Frozen idempotent re-registration succeeds; new item via legacy facade fails with IllegalStateException.
        io.github.jasonsimpart.createdelightcore.compat.alcohol.ItemFluidContainers.register("minecraft:pumpkin_pie", CIDER_FLUID, 250, GLASS);
        boolean closedRejected = false;
        try {
            io.github.jasonsimpart.createdelightcore.compat.alcohol.ItemFluidContainers.register("minecraft:cake", CIDER_FLUID, 250, GLASS);
        } catch (IllegalStateException expected) {
            closedRejected = true;
        }
        helper.assertTrue(closedRejected, "Legacy facade rejects new registrations after freeze");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void fixedHandlerQualityRecursionSafetyUnrelatedNbtAndSingleReturn(GameTestHelper helper) {
        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            ItemStack bottle = TavernQuality.qualify(cider(), quality);
            bottle.getOrCreateTag().putString("CustomTag", "keep-me");
            CompoundTag before = bottle.save(new CompoundTag());

            // Calling QFF applyEmptyingQuality against a FixedItemFluidHandler must not recurse infinitely.
            FluidStack emptiedViaQff = QualityFoodFluidsCreateRules.applyEmptyingQuality(bottle, new FluidStack(ciderFluid(), 250));
            helper.assertTrue(emptiedViaQff.getFluid() == ciderFluid() && emptiedViaQff.getAmount() == 250
                            && QualityFoodFluidsApi.getQuality(emptiedViaQff) == quality
                            && !emptiedViaQff.getOrCreateTag().contains("Producer")
                            && !emptiedViaQff.getOrCreateTag().contains("CustomTag"),
                    "QFF applyEmptyingQuality must avoid recursion and preserve exact quality without unrelated NBT for " + quality);

            var handler = bottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            helper.assertTrue(handler.getClass() == FixedItemFluidHandler.class,
                    "Expected FixedItemFluidHandler for fixture bottle");
            FluidStack held = handler.getFluidInTank(0);
            helper.assertTrue(held.getFluid() == ciderFluid() && held.getAmount() == 250
                            && QualityFoodFluidsApi.getQuality(held) == quality
                            && (quality == Quality.NONE
                                    ? !held.hasTag()
                                    : held.hasTag() && held.getTag().getAllKeys().equals(Set.of(QualityFoodFluidsApi.FLUID_QUALITY_TAG))),
                    "Exposed fluid carries only quality NBT for " + quality + ": " + held.getTag());

            // Simulation, insufficient volume, and mismatched quality/NBT leave the bottle untouched.
            Quality wrongQ = quality == Quality.GOLD ? Quality.IRON : Quality.GOLD;
            FluidStack wrongQuality = QualityFoodFluidsApi.withQuality(new FluidStack(ciderFluid(), 250), wrongQ);
            FluidStack wrongNbt = held.copy();
            wrongNbt.getOrCreateTag().putString("different", "identity");
            helper.assertTrue(handler.drain(0, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(-1, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(249, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(new FluidStack(held, 249), FluidAction.EXECUTE).isEmpty()
                            && handler.drain(wrongQuality, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(wrongNbt, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(null, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(250, FluidAction.SIMULATE).getAmount() == 250
                            && handler.drain(300, FluidAction.SIMULATE).getAmount() == 250
                            && handler.drain(held, FluidAction.SIMULATE).getAmount() == 250
                            && bottle.save(new CompoundTag()).equals(before),
                    "Invalid/insufficient/mismatched/simulated drains leave the bottle untouched for " + quality);

            // Over-sized drain executes exactly one serving and returns one clean empty bottle.
            FluidStack drained = handler.drain(300, FluidAction.EXECUTE);
            helper.assertTrue(drained.getAmount() == 250 && QualityFoodFluidsApi.getQuality(drained) == quality
                            && handler.getContainer().is(Items.GLASS_BOTTLE) && handler.getContainer().getCount() == 1
                            && !handler.getContainer().hasTag(),
                    "Over-sized drain returns one whole serving and one clean glass bottle for " + quality);

            // Repeated drain, including after cap invalidation/revival, yields EMPTY and never returns a second bottle.
            bottle.invalidateCaps();
            bottle.reviveCaps();
            var handlerAfterRevive = bottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            helper.assertTrue(handlerAfterRevive == handler
                            && handler.getFluidInTank(0).isEmpty()
                            && handler.drain(250, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(held, FluidAction.EXECUTE).isEmpty()
                            && handler.getContainer().is(Items.GLASS_BOTTLE)
                            && handler.getContainer().getCount() == 1
                            && !handler.getContainer().hasTag(),
                    "Repeated drain after invalidateCaps/reviveCaps stays empty with one container for " + quality);

            // Direct drain on stack count=2 is refused; FluidUtil empties one serving from the stack once.
            ItemStack stacked = ItemStack.of(before).copyWithCount(2);
            CompoundTag stackedBefore = stacked.save(new CompoundTag());
            var stackedHandler = stacked.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            helper.assertTrue(stackedHandler.drain(250, FluidAction.EXECUTE).isEmpty()
                            && stackedHandler.drain(held, FluidAction.EXECUTE).isEmpty()
                            && stacked.save(new CompoundTag()).equals(stackedBefore),
                    "Direct drain refuses stacked containers without mutation for " + quality);

            FluidTank tank = new FluidTank(1000);
            var emptiedResult = FluidUtil.tryEmptyContainer(stacked, tank, 1000, null, true);
            helper.assertTrue(emptiedResult.isSuccess()
                            && tank.getFluidAmount() == 250
                            && QualityFoodFluidsApi.getQuality(tank.getFluid()) == quality
                            && emptiedResult.getResult().is(Items.GLASS_BOTTLE)
                            && emptiedResult.getResult().getCount() == 1
                            && !emptiedResult.getResult().hasTag(),
                    "FluidUtil empties one serving from a stack into a tank and returns a clean empty bottle for " + quality);
            var secondResult = FluidUtil.tryEmptyContainer(emptiedResult.getResult(), tank, 1000, null, true);
            helper.assertTrue(!secondResult.isSuccess() && tank.getFluidAmount() == 250,
                    "Emptying the returned empty bottle fails and adds no fluid or container for " + quality);
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void shakerReturnsFixedContainerFallbackOnlyOnceAndRespectsQuality(GameTestHelper helper) {
        var shakerBlock = ForgeRegistries.BLOCKS.getValue(id("kaleidoscope_tavern:shaker"));
        var basePos = new BlockPos(0, 1, 0);
        helper.setBlock(basePos, shakerBlock);
        var baseShaker = (ShakerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(basePos));
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ShakerFallbackTest"));

        var melonItem = Items.MELON_SLICE;
        var plainMelon = new ItemStack(melonItem);
        helper.assertTrue(plainMelon.getCraftingRemainingItem().isEmpty() && TavernQuality.isShakerBase(plainMelon),
                "Test fixture melon_slice must be a shaker base without native crafting remainder");
        helper.assertTrue(!baseShaker.addIngredient(plainMelon, player) && plainMelon.getCount() == 1
                        && player.getInventory().countItem(Items.GLASS_BOTTLE) == 0,
                "Unqualified external base is rejected without consuming or returning a bottle");

        var ironMelons = new ItemStack(melonItem, 2);
        ironMelons.getOrCreateTag().putString("Producer", "shaker-fixture");
        QualityUtils.applyQuality(ironMelons, Quality.IRON);
        helper.assertTrue(baseShaker.addIngredient(ironMelons, player) && ironMelons.getCount() == 1
                        && player.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                "First iron serving from stack consumes one and returns one glass bottle via ItemFluidContainers fallback");
        helper.assertTrue(baseShaker.addIngredient(ironMelons, player) && ironMelons.isEmpty()
                        && player.getInventory().countItem(Items.GLASS_BOTTLE) == 2,
                "Second iron serving consumes the last item and returns one glass bottle");

        // Fill remaining slot then verify a rejected gold base returns no extra bottle.
        var filler = new ItemStack(Items.POTION);
        helper.assertTrue(baseShaker.addIngredient(filler, player) && filler.isEmpty()
                        && player.getInventory().countItem(Items.GLASS_BOTTLE) == 3,
                "Vanilla potion fills the last slot and returns exactly one glass bottle");
        var extraGold = new ItemStack(melonItem);
        QualityUtils.applyQuality(extraGold, Quality.GOLD);
        helper.assertTrue(!baseShaker.addIngredient(extraGold, player) && extraGold.getCount() == 1
                        && player.getInventory().countItem(Items.GLASS_BOTTLE) == 3,
                "Full shaker rejects extra base without consuming or returning a bottle");

        // Verify quality-capable mixer (dried_kelp) requires IRON; unqualified is rejected, iron returns one glass bottle.
        var mixerPos = new BlockPos(1, 1, 0);
        helper.setBlock(mixerPos, shakerBlock);
        var mixerShaker = (ShakerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(mixerPos));
        var mixerPlayer = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ShakerMixerTest"));
        var plainKelp = new ItemStack(Items.DRIED_KELP);
        helper.assertTrue(plainKelp.getCraftingRemainingItem().isEmpty() && TavernQuality.isShakerMixer(plainKelp)
                        && TavernQuality.requiresShakerQuality(plainKelp),
                "Test fixture dried_kelp must be a quality-capable shaker mixer without native crafting remainder");
        helper.assertTrue(!mixerShaker.addIngredient(plainKelp, mixerPlayer) && plainKelp.getCount() == 1
                        && mixerPlayer.getInventory().countItem(Items.GLASS_BOTTLE) == 0,
                "Unqualified quality-capable mixer is rejected without consuming or returning a bottle");
        var ironKelp = new ItemStack(Items.DRIED_KELP);
        QualityUtils.applyQuality(ironKelp, Quality.IRON);
        helper.assertTrue(mixerShaker.addIngredient(ironKelp, mixerPlayer) && ironKelp.isEmpty()
                        && mixerPlayer.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                "Iron quality-capable mixer is accepted and returns exactly one glass bottle via fallback");

        // Non-quality fixed-container mixer (clay_ball) passes without quality and returns one glass bottle.
        var clayBall = new ItemStack(Items.CLAY_BALL);
        helper.assertTrue(clayBall.getCraftingRemainingItem().isEmpty() && TavernQuality.isShakerMixer(clayBall)
                        && !TavernQuality.requiresShakerQuality(clayBall),
                "Test fixture clay_ball must be a non-quality shaker mixer without native crafting remainder");
        helper.assertTrue(mixerShaker.addIngredient(clayBall, mixerPlayer) && clayBall.isEmpty()
                        && mixerPlayer.getInventory().countItem(Items.GLASS_BOTTLE) == 2,
                "Non-quality fixed-container mixer passes without quality and returns one glass bottle via fallback");

        // Non-quality solid mixer (ice) passes without quality and returns no container.
        var ice = new ItemStack(Items.ICE);
        helper.assertTrue(ice.getCraftingRemainingItem().isEmpty() && TavernQuality.isShakerMixer(ice)
                        && !TavernQuality.requiresShakerQuality(ice),
                "Test fixture ice must be a non-quality solid shaker mixer");
        helper.assertTrue(mixerShaker.addIngredient(ice, mixerPlayer) && ice.isEmpty()
                        && mixerPlayer.getInventory().countItem(Items.GLASS_BOTTLE) == 2,
                "Non-quality solid mixer passes without quality and returns no container");

        // Dedicated single-return check for vanilla PotionItem.
        var potionPos = new BlockPos(2, 1, 0);
        helper.setBlock(potionPos, shakerBlock);
        var potionShaker = (ShakerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(potionPos));
        var potionPlayer = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ShakerPotionTest"));
        var potion = new ItemStack(Items.POTION);
        helper.assertTrue(potionShaker.addIngredient(potion, potionPlayer) && potion.isEmpty()
                        && potionPlayer.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                "Vanilla PotionItem must return exactly one glass bottle (never double-return)");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void seasoningBottlePreservesQualityAcrossPartialDrainRefillAndEmpty(GameTestHelper helper) {
        if (!ModList.get().isLoaded("northeast_china_delight")) {
            helper.succeed();
            return;
        }
        var vinegarItem = ForgeRegistries.ITEMS.getValue(id("northeast_china_delight:vinegar"));
        var grapeJuice = ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:grape_juice"));
        var flowingGrapeJuice = ForgeRegistries.FLUIDS.getValue(id("kaleidoscope_tavern:flowing_grape_juice"));
        helper.assertTrue(vinegarItem != null && grapeJuice != null && flowingGrapeJuice != null
                        && flowingGrapeJuice.isSame(grapeJuice),
                "NCD vinegar and grape_juice source/flowing fixtures must exist");

        for (Quality quality : List.of(Quality.NONE, Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
            ItemStack bottle = new ItemStack(vinegarItem);
            bottle.getOrCreateTag().putString("Producer", "ncd-fixture");
            bottle.getOrCreateTag().putString("CustomTag", "keep-me");
            if (quality != Quality.NONE) QualityUtils.applyQuality(bottle, quality);
            helper.assertTrue(QualityUtils.getQuality(bottle) == quality,
                    "Vinegar fixture must accept quality " + quality);

            FluidStack qffDrained = QualityFoodFluidsCreateRules.applyEmptyingQuality(bottle, new FluidStack(grapeJuice, 250));
            helper.assertTrue(qffDrained.getFluid() == grapeJuice && qffDrained.getAmount() == 250
                            && QualityFoodFluidsApi.getQuality(qffDrained) == quality,
                    "QFF applyEmptyingQuality works without recursion on SeasoningBottleFluidHandler for " + quality);

            var handler = bottle.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            helper.assertTrue(handler.getClass() != FixedItemFluidHandler.class
                            && handler.getFluidInTank(0).getFluid().isSame(grapeJuice)
                            && handler.getFluidInTank(0).getAmount() == 250
                            && QualityFoodFluidsApi.getQuality(handler.getFluidInTank(0)) == quality,
                    "NCD vinegar keeps its native SeasoningBottleFluidHandler mapped to grape_juice for " + quality);

            // Stacked containers (count=2) reject drain and fill without mutation.
            ItemStack stacked = bottle.copyWithCount(2);
            CompoundTag stackedBefore = stacked.save(new CompoundTag());
            var stackedHandler = stacked.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            FluidStack match50 = QualityFoodFluidsApi.withQuality(new FluidStack(grapeJuice, 50), quality);
            helper.assertTrue(stackedHandler.drain(50, FluidAction.EXECUTE).isEmpty()
                            && stackedHandler.drain(match50, FluidAction.EXECUTE).isEmpty()
                            && stackedHandler.fill(match50, FluidAction.EXECUTE) == 0
                            && stacked.save(new CompoundTag()).equals(stackedBefore),
                    "Stacked seasoning bottles reject drain and fill for " + quality);

            // Partial drain simulation has no side effect; execute preserves quality and unrelated NBT on item.
            CompoundTag beforeDrain = bottle.save(new CompoundTag());
            FluidStack sim100 = handler.drain(100, FluidAction.SIMULATE);
            helper.assertTrue(sim100.getAmount() == 100 && QualityFoodFluidsApi.getQuality(sim100) == quality
                            && bottle.save(new CompoundTag()).equals(beforeDrain),
                    "Partial drain simulate leaves bottle untouched for " + quality);
            FluidStack drained100 = handler.drain(100, FluidAction.EXECUTE);
            helper.assertTrue(drained100.getAmount() == 100
                            && drained100.getFluid().isSame(grapeJuice)
                            && QualityFoodFluidsApi.getQuality(drained100) == quality
                            && !drained100.getOrCreateTag().contains("Producer")
                            && !drained100.getOrCreateTag().contains("CustomTag")
                            && handler.getFluidInTank(0).getAmount() == 150
                            && QualityFoodFluidsApi.getQuality(handler.getFluidInTank(0)) == quality
                            && QualityUtils.getQuality(bottle) == quality
                            && bottle.getOrCreateTag().getString("Producer").equals("ncd-fixture")
                            && bottle.getOrCreateTag().getString("CustomTag").equals("keep-me"),
                    "Partial drain 100 mB preserves quality and unrelated item NBT for " + quality);

            // Mismatched quality, unrelated fluid NBT, and flowing variant with wrong quality are all rejected.
            Quality wrongQ = quality == Quality.GOLD ? Quality.IRON : Quality.GOLD;
            FluidStack wrongFluid = QualityFoodFluidsApi.withQuality(new FluidStack(grapeJuice, 50), wrongQ);
            FluidStack wrongFlowingFluid = QualityFoodFluidsApi.withQuality(new FluidStack(flowingGrapeJuice, 50), wrongQ);
            FluidStack extraFluidNbt = QualityFoodFluidsApi.withQuality(new FluidStack(grapeJuice, 50), quality);
            extraFluidNbt.getOrCreateTag().putString("ExtraFluidTag", "nope");
            helper.assertTrue(handler.drain(wrongFluid, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(wrongFlowingFluid, FluidAction.EXECUTE).isEmpty()
                            && handler.drain(extraFluidNbt, FluidAction.EXECUTE).isEmpty()
                            && handler.getFluidInTank(0).getAmount() == 150,
                    "Mismatched quality, flowing wrong quality, and extra fluid NBT are rejected on drain for " + quality);

            // Matching quality via flowing variant succeeds (50 mB drained -> 100 mB remaining).
            FluidStack matchingFlowing = QualityFoodFluidsApi.withQuality(new FluidStack(flowingGrapeJuice, 50), quality);
            FluidStack drainedFlowing = handler.drain(matchingFlowing, FluidAction.EXECUTE);
            helper.assertTrue(drainedFlowing.getAmount() == 50
                            && QualityFoodFluidsApi.getQuality(drainedFlowing) == quality
                            && handler.getFluidInTank(0).getAmount() == 100,
                    "Matching flowing variant drain succeeds for " + quality);

            // Non-empty refill rejects mismatched quality (source & flowing); accepts matching quality up to capacity.
            helper.assertTrue(handler.fill(wrongFluid, FluidAction.EXECUTE) == 0
                            && handler.fill(wrongFlowingFluid, FluidAction.EXECUTE) == 0
                            && handler.getFluidInTank(0).getAmount() == 100,
                    "Non-empty bottle rejects mismatched refill quality (source and flowing) for " + quality);
            CompoundTag beforeRefill = bottle.save(new CompoundTag());
            helper.assertTrue(handler.fill(match50, FluidAction.SIMULATE) == 50
                            && bottle.save(new CompoundTag()).equals(beforeRefill)
                            && handler.fill(match50, FluidAction.EXECUTE) == 50
                            && handler.getFluidInTank(0).getAmount() == 150,
                    "Non-empty refill simulate/execute works for matching quality for " + quality);
            FluidStack match200 = QualityFoodFluidsApi.withQuality(new FluidStack(grapeJuice, 200), quality);
            helper.assertTrue(handler.fill(match200, FluidAction.EXECUTE) == 100
                            && handler.getFluidInTank(0).getAmount() == 250,
                    "Refill clamps at 250 mB capacity for " + quality);

            // Drain remaining in two calls (100 mB then 200 mB): second yields 150 mB and turns into one clean glass bottle.
            FluidStack firstPart = handler.drain(100, FluidAction.EXECUTE);
            FluidStack finalPart = handler.drain(200, FluidAction.EXECUTE);
            helper.assertTrue(firstPart.getAmount() == 100 && QualityFoodFluidsApi.getQuality(firstPart) == quality
                            && finalPart.getAmount() == 150 && QualityFoodFluidsApi.getQuality(finalPart) == quality
                            && handler.getContainer().is(Items.GLASS_BOTTLE)
                            && handler.getContainer().getCount() == 1
                            && !handler.getContainer().hasTag()
                            && handler.drain(100, FluidAction.EXECUTE).isEmpty(),
                    "Final draining preserves quality, returns one clean glass bottle, and never drains twice for " + quality);
        }

        // Empty bottle (Damage=250) with stale GOLD quality: simulate is side-effect free; IRON replaces; NONE clears.
        ItemStack emptyIron = new ItemStack(vinegarItem);
        emptyIron.setDamageValue(250);
        QualityUtils.applyQuality(emptyIron, Quality.GOLD);
        CompoundTag emptyBefore = emptyIron.save(new CompoundTag());
        var emptyIronHandler = emptyIron.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        FluidStack iron50 = QualityFoodFluidsApi.withQuality(new FluidStack(grapeJuice, 50), Quality.IRON);
        helper.assertTrue(emptyIronHandler.fill(iron50, FluidAction.SIMULATE) == 50
                        && emptyIron.save(new CompoundTag()).equals(emptyBefore)
                        && emptyIronHandler.fill(iron50, FluidAction.EXECUTE) == 50
                        && emptyIron.getDamageValue() == 200
                        && QualityUtils.getQuality(emptyIron) == Quality.IRON,
                "Empty seasoning bottle refill simulate is side-effect free and execute replaces stale GOLD with IRON");

        ItemStack emptyNone = new ItemStack(vinegarItem);
        emptyNone.setDamageValue(250);
        QualityUtils.applyQuality(emptyNone, Quality.GOLD);
        var emptyNoneHandler = emptyNone.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        FluidStack none50 = new FluidStack(grapeJuice, 50);
        helper.assertTrue(emptyNoneHandler.fill(none50, FluidAction.EXECUTE) == 50
                        && emptyNone.getDamageValue() == 200
                        && QualityUtils.getQuality(emptyNone) == Quality.NONE
                        && (emptyNone.getTag() == null || !emptyNone.getTag().contains(QualityUtils.QUALITY_TAG)),
                "Empty seasoning bottle refilled with NONE fluid clears stale quality_food tag");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void shakerQualityFiltersAllQualityCapableIngredientsAndRollsTogether(GameTestHelper helper) throws Exception {
        var milkBottleItem = ForgeRegistries.ITEMS.getValue(id("farmersdelight:milk_bottle"));
        helper.assertTrue(milkBottleItem != null, "Expected farmersdelight:milk_bottle in test runtime");

        // All quality-capable shaker ingredients (base + mixers) require IRON or better.
        for (var stack : List.of(new ItemStack(Items.MELON_SLICE), new ItemStack(Items.DRIED_KELP), new ItemStack(milkBottleItem))) {
            helper.assertTrue(TavernQuality.requiresShakerQuality(stack) && !BottleBlockItem.isValidForShaker(stack),
                    "Unqualified quality-capable ingredient must be rejected: " + stack);
            for (Quality q : List.of(Quality.IRON, Quality.GOLD, Quality.DIAMOND)) {
                var qualified = stack.copy();
                QualityUtils.applyQuality(qualified, q);
                helper.assertTrue(BottleBlockItem.isValidForShaker(qualified),
                        "Qualified ingredient must be accepted: " + stack + " " + q);
            }
        }

        // Non-quality mixers and vanilla potions pass without quality filtering.
        for (var stack : List.of(new ItemStack(Items.ICE), new ItemStack(Items.CLAY_BALL), new ItemStack(Items.POTION))) {
            helper.assertTrue(!TavernQuality.requiresShakerQuality(stack) && BottleBlockItem.isValidForShaker(stack),
                    "Non-quality ingredient must pass without filtering: " + stack);
        }

        // ShakerRecipe.assemble rolls using ALL quality-capable ingredients (including milk_bottle mixer), ignoring ice.
        var base = TavernQuality.qualify(new ItemStack(ModItems.WINE.get()), Quality.DIAMOND);
        var milkBottle = new ItemStack(milkBottleItem);
        QualityUtils.applyQuality(milkBottle, Quality.IRON);
        var ice = new ItemStack(Items.ICE);
        var outputTemplate = TavernQuality.qualify(new ItemStack(ModItems.MOJITO.get()), Quality.NONE);
        var recipe = new ShakerRecipe(id("createdelight:test/shaker_unified_quality"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(ModItems.WINE.get()), Ingredient.of(milkBottleItem), Ingredient.of(Items.ICE)),
                outputTemplate, new Int2ObjectOpenHashMap<>());
        var randomField = QualityFoodFluidsCreateRules.class.getDeclaredField("RANDOM");
        randomField.setAccessible(true);
        var random = (RandomSource) randomField.get(null);
        var expectedWithoutIce = List.of(base.copy(), milkBottle.copy());
        for (long seed : new long[]{1L, 17L, 42L, 104L, 256L, 999L}) {
            random.setSeed(seed);
            Quality expected = QualityFoodFluidsCreateRules.rollBasinQuality(expectedWithoutIce, List.of());
            random.setSeed(seed);
            ItemStack assembled = recipe.assemble(new SimpleContainer(base.copy(), milkBottle.copy(), ice.copy()),
                    helper.getLevel().registryAccess());
            helper.assertTrue(QualityUtils.getQuality(assembled) == expected,
                    "Assembled cocktail quality must match rollBasinQuality over all quality-capable ingredients (seed " + seed
                            + "): expected " + expected + ", got " + QualityUtils.getQuality(assembled));
        }
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void cgtShakerFluidBridgeUnifiesExternalDrinksMilkBottleAndNativeQfQuality(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("creategearsandtavern")) {
            helper.succeed();
            return;
        }
        var shaker = new ItemStack(ModItems.SHAKER.get());
        var handler = shaker.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        var storage = ShakerItem.getStorage(shaker);

        // 1. Native Youkai drink (sparrow_sake): positive fluid view/drain + negative fill quality gating.
        var sakeItem = ForgeRegistries.ITEMS.getValue(id("youkaishomecoming:sparrow_sake"));
        var sakeFluid = ForgeRegistries.FLUIDS.getValue(id("youkaishomecoming:sparrow_sake"));
        helper.assertTrue(sakeItem != null && sakeFluid != null, "Expected youkaishomecoming:sparrow_sake item and fluid");
        var goldSake = new ItemStack(sakeItem);
        QualityUtils.applyQuality(goldSake, Quality.GOLD);
        storage.setStackInSlot(0, goldSake.copy());
        ShakerItem.setStorage(shaker, storage);
        FluidStack sakeShown = handler.getFluidInTank(0);
        helper.assertTrue(sakeShown.getFluid().isSame(sakeFluid) && sakeShown.getAmount() == 250
                        && QualityFoodFluidsApi.getQuality(sakeShown) == Quality.GOLD
                        && handler.getTankCapacity(0) == 250,
                "Shaker exposes native Youkai sake as 250 mB qualified fluid: " + sakeShown);
        FluidStack sakeDrained = handler.drain(250, FluidAction.EXECUTE);
        helper.assertTrue(sakeDrained.getFluid().isSame(sakeFluid) && sakeDrained.getAmount() == 250
                        && QualityFoodFluidsApi.getQuality(sakeDrained) == Quality.GOLD
                        && ShakerItem.getStorage(shaker).getStackInSlot(0).isEmpty(),
                "Draining external sake empties the shaker slot with exact quality");
        helper.assertTrue(handler.fill(new FluidStack(sakeFluid, 250), FluidAction.EXECUTE) == 0,
                "Filling shaker with unqualified external sake fluid must be rejected");
        FluidStack goldSakeFluid = QualityFoodFluidsApi.withQuality(new FluidStack(sakeFluid, 250), Quality.GOLD);
        helper.assertTrue(handler.fill(goldSakeFluid, FluidAction.EXECUTE) == 250,
                "Filling shaker with gold external sake fluid must succeed");
        ItemStack filledSake = ShakerItem.getStorage(shaker).getStackInSlot(0);
        helper.assertTrue(filledSake.is(sakeItem) && QualityUtils.getQuality(filledSake) == Quality.GOLD,
                "Filled external sake slot holds gold sparrow_sake: " + filledSake);
        handler.drain(250, FluidAction.EXECUTE);

        // 2. Fixed-container external drink (melon_slice -> apple_cider) and milk bottle (milk_bottle -> milk).
        var milkBottleItem = ForgeRegistries.ITEMS.getValue(id("farmersdelight:milk_bottle"));
        var milkFluid = ForgeRegistries.FLUIDS.getValue(id("minecraft:milk"));
        helper.assertTrue(milkBottleItem != null && milkFluid != null, "Expected farmersdelight:milk_bottle and minecraft:milk");

        var ironMelon = new ItemStack(Items.MELON_SLICE);
        QualityUtils.applyQuality(ironMelon, Quality.IRON);
        storage = ShakerItem.getStorage(shaker);
        storage.setStackInSlot(0, ironMelon);
        ShakerItem.setStorage(shaker, storage);
        FluidStack ciderShown = handler.getFluidInTank(0);
        helper.assertTrue(ciderShown.getFluid().isSame(ciderFluid()) && ciderShown.getAmount() == 250
                        && QualityFoodFluidsApi.getQuality(ciderShown) == Quality.IRON,
                "Shaker exposes fixed-container external base drink as qualified fluid: " + ciderShown);
        handler.drain(250, FluidAction.EXECUTE);
        helper.assertTrue(handler.fill(new FluidStack(ciderFluid(), 250), FluidAction.EXECUTE) == 0,
                "Unqualified fixed-container fluid fill must be rejected");
        helper.assertTrue(handler.fill(QualityFoodFluidsApi.withQuality(new FluidStack(ciderFluid(), 250), Quality.IRON), FluidAction.EXECUTE) == 250
                        && ShakerItem.getStorage(shaker).getStackInSlot(0).is(Items.MELON_SLICE)
                        && QualityUtils.getQuality(ShakerItem.getStorage(shaker).getStackInSlot(0)) == Quality.IRON,
                "Iron fixed-container fluid fills back into iron melon_slice");
        handler.drain(250, FluidAction.EXECUTE);

        var diamondMilk = new ItemStack(milkBottleItem);
        QualityUtils.applyQuality(diamondMilk, Quality.DIAMOND);
        storage = ShakerItem.getStorage(shaker);
        storage.setStackInSlot(0, diamondMilk);
        ShakerItem.setStorage(shaker, storage);
        FluidStack milkShown = handler.getFluidInTank(0);
        helper.assertTrue(milkShown.getFluid().isSame(milkFluid) && milkShown.getAmount() == 250
                        && QualityFoodFluidsApi.getQuality(milkShown) == Quality.DIAMOND,
                "Shaker exposes milk bottle as 250 mB diamond milk: " + milkShown);
        handler.drain(250, FluidAction.EXECUTE);
        helper.assertTrue(handler.fill(new FluidStack(milkFluid, 250), FluidAction.EXECUTE) == 0,
                "Unqualified milk fluid fill must be rejected for milk bottle");
        helper.assertTrue(handler.fill(QualityFoodFluidsApi.withQuality(new FluidStack(milkFluid, 250), Quality.IRON), FluidAction.EXECUTE) == 250
                        && ShakerItem.getStorage(shaker).getStackInSlot(0).is(milkBottleItem)
                        && QualityUtils.getQuality(ShakerItem.getStorage(shaker).getStackInSlot(0)) == Quality.IRON,
                "Iron milk fluid fills back into iron milk_bottle");
        handler.drain(250, FluidAction.EXECUTE);
        helper.assertTrue(handler.fill(QualityFoodFluidsApi.withQuality(new FluidStack(milkFluid, 250), Quality.DIAMOND), FluidAction.EXECUTE) == 250
                        && ShakerItem.getStorage(shaker).getStackInSlot(0).is(milkBottleItem)
                        && QualityUtils.getQuality(ShakerItem.getStorage(shaker).getStackInSlot(0)) == Quality.DIAMOND,
                "Diamond milk fluid fills back into diamond milk_bottle");
        handler.drain(250, FluidAction.EXECUTE);

        // Non-quality water fixed container (clay_ball) exposes water positively; plain water fill prefers vanilla water potion.
        storage = ShakerItem.getStorage(shaker);
        storage.setStackInSlot(0, new ItemStack(Items.CLAY_BALL));
        ShakerItem.setStorage(shaker, storage);
        FluidStack clayWater = handler.getFluidInTank(0);
        helper.assertTrue(clayWater.getFluid().isSame(Fluids.WATER) && clayWater.getAmount() == 250,
                "Non-quality fixed container clay_ball exposes 250 mB water");
        handler.drain(250, FluidAction.EXECUTE);
        helper.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 250), FluidAction.EXECUTE) == 250,
                "Plain water fills into shaker via CGT native potion path");
        ItemStack filledWater = ShakerItem.getStorage(shaker).getStackInSlot(0);
        helper.assertTrue(filledWater.is(Items.POTION) && PotionUtils.getPotion(filledWater) == Potions.WATER,
                "Plain water fill must prefer vanilla water potion over clay_ball: " + filledWater);
        handler.drain(250, FluidAction.EXECUTE);

        // 3. Native Tavern wine CGT fluid uses QF quality instead of native brewLevel >= 4.
        var conversions = Class.forName("com.yision.creategearsandtavern.content.fluids.drink.DrinkFluidConversions");
        var fromItem = conversions.getMethod("fromItem", ItemStack.class);
        var plainWineFluid = (FluidStack) fromItem.invoke(null, TavernQuality.qualify(new ItemStack(ModItems.WINE.get()), Quality.NONE));
        var goldWineFluid = (FluidStack) fromItem.invoke(null, TavernQuality.qualify(new ItemStack(ModItems.WINE.get()), Quality.GOLD));
        helper.assertTrue(!plainWineFluid.isEmpty() && !goldWineFluid.isEmpty(),
                "CGT converts native Tavern wine at BrewLevel=3 to fluids");
        helper.assertTrue(handler.fill(plainWineFluid, FluidAction.EXECUTE) == 0,
                "Unqualified native Tavern wine CGT fluid must be rejected");
        helper.assertTrue(handler.fill(goldWineFluid, FluidAction.EXECUTE) == 250,
                "Gold BrewLevel=3 native Tavern wine CGT fluid must be accepted via QF quality");
        ItemStack filledWine = ShakerItem.getStorage(shaker).getStackInSlot(0);
        helper.assertTrue(filledWine.is(ModItems.WINE.get()) && QualityUtils.getQuality(filledWine) == Quality.GOLD,
                "Filled native Tavern wine slot holds gold wine: " + filledWine);
        handler.drain(250, FluidAction.EXECUTE);

        // 4. Pure solid mixer (ice) exposes empty fluid safely.
        storage = ShakerItem.getStorage(shaker);
        storage.setStackInSlot(0, new ItemStack(Items.ICE));
        ShakerItem.setStorage(shaker, storage);
        helper.assertTrue(handler.getFluidInTank(0).isEmpty(),
                "Solid mixer ice exposes empty fluid safely");
        helper.succeed();
    }

    @GameTest(template = "humidity_regulator_empty")
    public static void signatureCocktailInheritsExternalAlcoholEffectsAndStandardDrunk(GameTestHelper helper) {
        var slightlyTipsy = ForgeRegistries.MOB_EFFECTS.getValue(id("kaleidoscope_tavern:slightly_tipsy"));
        var drunk = ForgeRegistries.MOB_EFFECTS.getValue(id("youkaishomecoming:drunk"));
        helper.assertTrue(slightlyTipsy != null && drunk != null,
                "Expected slightly_tipsy and drunk mob effects in GameTest runtime");

        // 1. Control: ice alone produces no effects.
        ItemStackHandler iceOnly = new ItemStackHandler(3);
        iceOnly.setStackInSlot(0, new ItemStack(Items.ICE));
        helper.assertTrue(CocktailEffectHelper.collectFromStorage(iceOnly).effects().isEmpty(),
                "Ice alone must not contribute cocktail effects");

        // 2. Native FoodProperties path: DIAMOND-graded item must still yield unscaled base effects (no double QF scaling).
        ItemStack plainApple = new ItemStack(Items.GOLDEN_APPLE);
        var baseRegen = plainApple.getItem().getFoodProperties(plainApple, null).getEffects().stream()
                .map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == MobEffects.REGENERATION).findFirst().orElseThrow(AssertionError::new);
        int baseRegenSec = Math.max(1, baseRegen.getDuration() / 20);
        int baseRegenAmp = baseRegen.getAmplifier();

        ItemStack diamondApple = new ItemStack(Items.GOLDEN_APPLE);
        QualityUtils.applyQuality(diamondApple, Quality.DIAMOND);
        var qfScaledRegen = diamondApple.getItem().getFoodProperties(diamondApple, null).getEffects().stream()
                .map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == MobEffects.REGENERATION).findFirst().orElseThrow(AssertionError::new);
        helper.assertTrue(qfScaledRegen.getDuration() != baseRegen.getDuration()
                        || qfScaledRegen.getAmplifier() != baseRegen.getAmplifier(),
                "Precondition: QF ItemMixin must scale getFoodProperties for DIAMOND golden apple");

        ItemStackHandler foodStorage = new ItemStackHandler(3);
        foodStorage.setStackInSlot(0, diamondApple);
        foodStorage.setStackInSlot(1, new ItemStack(Items.ICE));
        var foodData = CocktailEffectHelper.collectFromStorage(foodStorage);
        helper.assertTrue(foodData.effects().stream().anyMatch(entry -> entry.effect() == MobEffects.REGENERATION
                        && entry.duration() == baseRegenSec && entry.amplifier() == baseRegenAmp),
                "External DIAMOND item FoodProperties must be collected unscaled (" + baseRegenSec + "s, amp " + baseRegenAmp
                        + "), got: " + foodData.effects());

        ItemStack foodCocktail = new ItemStack(ModItems.SIGNATURE_COCKTAIL.get());
        SignatureCocktailBlockItem.setEffects(foodCocktail, CocktailEffectHelper.mergeEffects(foodData.effects()));
        foodCocktail = TavernQuality.qualify(foodCocktail, Quality.DIAMOND);
        var expectedFoodRegen = FoodUtils.handleFoodProperties(foodCocktail, new FoodProperties.Builder()
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, (int) (baseRegenSec * 1.2F) * 20, baseRegenAmp), 1.0F)
                .build()).getEffects().get(0).getFirst();
        var actualFoodRegen = TavernQuality.effects(foodCocktail).stream()
                .map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == MobEffects.REGENERATION).findFirst().orElse(null);
        helper.assertTrue(actualFoodRegen != null
                        && actualFoodRegen.getDuration() == expectedFoodRegen.getDuration()
                        && actualFoodRegen.getAmplifier() == expectedFoodRegen.getAmplifier(),
                "Signature cocktail from DIAMOND FoodProperties must scale once: actual=" + actualFoodRegen
                        + ", expected=" + expectedFoodRegen);

        // 3. AlcoholDrinks profile path: unscaled bonus + native tooltip effect + slightly_tipsy marker (no duplicate drunk).
        String extId = ForgeRegistries.ITEMS.containsKey(id("youkaishomecoming:daiginjo"))
                ? "youkaishomecoming:daiginjo" : "minecraft:beetroot";
        var extItem = ForgeRegistries.ITEMS.getValue(id(extId));
        AlcoholDrinks.registerDrink(extId, AlcoholDrinks.STANDARD_DURATION);
        AlcoholDrinks.registerQualityBonus(extId, "minecraft:speed", 600, 0, false);
        AlcoholDrinks.registerTooltipEffect(extId, "minecraft:night_vision", 400, 0);

        ItemStack extDrink = new ItemStack(extItem);
        QualityUtils.applyQuality(extDrink, Quality.DIAMOND);
        ItemStackHandler extStorage = new ItemStackHandler(3);
        extStorage.setStackInSlot(0, extDrink);
        extStorage.setStackInSlot(1, new ItemStack(Items.ICE));

        var collected = CocktailEffectHelper.collectFromStorage(extStorage);
        long speedCount = collected.effects().stream().filter(entry -> entry.effect() == MobEffects.MOVEMENT_SPEED).count();
        long nvCount = collected.effects().stream().filter(entry -> entry.effect() == MobEffects.NIGHT_VISION).count();
        long tipsyCount = collected.effects().stream().filter(entry -> entry.effect() == slightlyTipsy).count();
        long drunkCount = collected.effects().stream().filter(entry -> entry.effect() == drunk).count();
        helper.assertTrue(speedCount == 1 && nvCount == 1 && tipsyCount == 1 && drunkCount == 0,
                "Expected 1x unscaled SPEED, 1x NIGHT_VISION, 1x slightly_tipsy and 0x drunk, got: " + collected.effects());
        helper.assertTrue(collected.effects().stream().anyMatch(entry -> entry.effect() == MobEffects.MOVEMENT_SPEED
                        && entry.duration() == 30 && entry.amplifier() == 0),
                "External companion effect must stay unscaled (30s, amp 0) before cocktail merge/scaling: " + collected.effects());
        helper.assertTrue(collected.effects().stream().anyMatch(entry -> entry.effect() == MobEffects.NIGHT_VISION
                        && entry.duration() == 20 && entry.amplifier() == 0),
                "External tooltip effect must stay unscaled (20s, amp 0): " + collected.effects());

        // Merge & apply GOLD quality on signature cocktail: verify single QF scaling and standardized drunk.
        var merged = CocktailEffectHelper.mergeEffects(collected.effects());
        ItemStack cocktail = new ItemStack(ModItems.SIGNATURE_COCKTAIL.get());
        SignatureCocktailBlockItem.setEffects(cocktail, merged);
        cocktail = TavernQuality.qualify(cocktail, Quality.GOLD);

        var finalEffects = TavernQuality.effects(cocktail);
        var expectedScaled = FoodUtils.handleFoodProperties(cocktail, new FoodProperties.Builder()
                .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, (int) (30 * 1.2F) * 20, 0), 1.0F)
                .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, (int) (20 * 1.2F) * 20, 0), 1.0F)
                .build()).getEffects();
        var actualSpeed = finalEffects.stream().map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == MobEffects.MOVEMENT_SPEED).findFirst().orElse(null);
        var expectedSpeed = expectedScaled.stream().map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == MobEffects.MOVEMENT_SPEED).findFirst().orElse(null);
        var actualDrunk = finalEffects.stream().map(com.mojang.datafixers.util.Pair::getFirst)
                .filter(e -> e.getEffect() == drunk).findFirst().orElse(null);
        helper.assertTrue(actualSpeed != null && expectedSpeed != null
                        && actualSpeed.getDuration() == expectedSpeed.getDuration()
                        && actualSpeed.getAmplifier() == expectedSpeed.getAmplifier(),
                "Merged SPEED must be QF-scaled once for GOLD cocktail: actual=" + actualSpeed + ", expected=" + expectedSpeed);
        helper.assertTrue(actualDrunk != null && actualDrunk.getAmplifier() == 1,
                "Signature cocktail from external alcohol must apply standardized GOLD drunk (amp 1): " + actualDrunk);
        helper.assertTrue(finalEffects.stream().noneMatch(p -> p.getFirst().getEffect() == slightlyTipsy),
                "slightly_tipsy marker must be filtered out from final cocktail effects: " + finalEffects);
        helper.succeed();
    }

    private static boolean invalid(Runnable registration) {
        try { registration.run(); } catch (IllegalArgumentException expected) { return true; }
        return false;
    }

    private static ItemStack cider() {
        var product = new ItemStack(ForgeRegistries.ITEMS.getValue(id(CIDER_ITEM)));
        product.getOrCreateTag().putString("Producer", "shared-stock");
        return product;
    }

    private static Fluid ciderFluid() { return ForgeRegistries.FLUIDS.getValue(id(CIDER_FLUID)); }
    private static ResourceLocation id(String value) { return new ResourceLocation(value); }

    private static BarrelBlockEntity barrel(GameTestHelper helper, BlockPos pos) {
        var state = ModBlocks.BARREL.get().defaultBlockState().setValue(BarrelBlock.LAYER, AttachFace.FLOOR)
                .setValue(BarrelBlock.INDEX, 4).setValue(BarrelBlock.FACING, Direction.NORTH);
        helper.setBlock(pos, state);
        return (BarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private static BarrelRecipe recipe(ItemStack result, Ingredient carrier) {
        return new BarrelRecipe(id("createdelight:test/shared_stock"), NonNullList.create(), Fluids.WATER, carrier, result, 3);
    }

    private static void loadLegacy(BarrelBlockEntity barrel, BarrelRecipe recipe, ItemStack output, int aging) {
        barrel.getOutput().setStackInSlot(0, output);
        var tag = barrel.saveWithoutMetadata();
        tag.putBoolean("open", false);
        tag.putInt("brew_level", 3);
        tag.putString("recipe_id", recipe.getId().toString());
        var batch = new TavernBarrelBatch(Quality.GOLD).save();
        batch.putInt("version", 3);
        batch.putInt("remaining_ticks", aging);
        tag.put(TavernBarrelBatch.NBT_KEY, batch);
        barrel.load(tag);
    }

    private static void withRecipe(GameTestHelper helper, Recipe<?> recipe, Runnable run) {
        var manager = helper.getLevel().getRecipeManager();
        var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        var recipes = new ArrayList<>(original);
        recipes.add(recipe);
        manager.replaceRecipes(recipes);
        try { run.run(); } finally { manager.replaceRecipes(original); }
    }
}
