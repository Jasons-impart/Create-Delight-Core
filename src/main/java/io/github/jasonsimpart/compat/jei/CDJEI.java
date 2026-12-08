package io.github.jasonsimpart.compat.jei;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

import com.mrcrayfish.furniture.refurbished.compat.jei.categories.CuttingBoardCombiningCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.CuttingBoardSlicingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.FreezerSolidifyingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.FryingPanCookingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.GrillCookingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.MicrowaveHeatingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.OvenBakingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.ToasterToastingCategory;
import com.mrcrayfish.furniture.refurbished.compat.jei.categories.WorkbenchConstructingCategory;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import com.simibubi.create.Create;
import com.simibubi.create.compat.jei.*;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CRecipes;

import com.simibubi.create.AllBlocks;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.compat.jei.category.CDProcessingViaFanCategory;
import io.github.jasonsimpart.compat.jei.category.JeiCategoryBlazeBurnerFluid;
import io.github.jasonsimpart.compat.jei.category.JeiCategorySnowmanCoolerFluid;
import net.minecraft.core.registries.BuiltInRegistries;
import io.github.jasonsimpart.compat.jei.category.PhantomCompostingCategory;
import io.github.jasonsimpart.network.ClientFuelCache;
import io.github.jasonsimpart.registry.ModBlocks;
import io.github.jasonsimpart.registry.ModFluids;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.createmod.catnip.config.ConfigBase;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import plus.dragons.createdragonsplus.integration.jei.category.FanFreezingCategory;

@JeiPlugin
@SuppressWarnings("unused")
@ParametersAreNonnullByDefault
public class CDJEI implements IModPlugin {
    private static final ResourceLocation ID = CreateDelightCore.id("jei_plugin");
    private static final TagKey<Fluid> HIDDEN_FLUIDS = FluidTags.create(
            ResourceLocation.fromNamespaceAndPath("c", "hidden_from_recipe_viewers"));
    public static IJeiRuntime jeiRuntime = null;
    private static List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> burnerRecipes = List.of();
    private static List<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> snowmanCoolerRecipes = List.of();

    private final List<CreateRecipeCategory<?>> allCategories = new ArrayList<>();
    private IIngredientManager ingredientManager;

    private void loadCategories() {
        allCategories.clear();

    }

    @Override
    @Nonnull
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void onRuntimeAvailable(@Nonnull IJeiRuntime runtime) {
        jeiRuntime = runtime;
        // Register callback so SyncFuelMapsPacket can trigger a JEI update
        ClientFuelCache.onUpdate = CDJEI::onFuelCacheUpdated;
        updateSnowmanCoolerRecipes();
        updateBurnerRecipes();
        hideHiddenFluidFillingRecipes();
        hideFluidLogisticsFanCoolingCategory();
    }

    @Override
    public void onRuntimeUnavailable() {
        jeiRuntime = null;
        ClientFuelCache.onUpdate = null;
        snowmanCoolerRecipes = List.of();
        burnerRecipes = List.of();
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        loadCategories();
        if (!allCategories.isEmpty()) {
            registration.addRecipeCategories(allCategories.toArray(IRecipeCategory[]::new));
        }
        registration.addRecipeCategories(new JeiCategoryBlazeBurnerFluid(registration.getJeiHelpers()));
        registration.addRecipeCategories(new JeiCategorySnowmanCoolerFluid(registration.getJeiHelpers()));
        registration.addRecipeCategories(new PhantomCompostingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ingredientManager = registration.getIngredientManager();

        allCategories.forEach(c -> c.registerRecipes(registration));

        registration.addRecipes(RecipeTypes.CRAFTING, ToolboxColoringRecipeMaker.createRecipes().toList());
        registration.addRecipes(new mezz.jei.api.recipe.RecipeType<>(Create.asResource("mystery_conversion"), ConversionRecipe.class),
                List.of(ConversionRecipe.create(ModBlocks.EMPTY_SNOWMAN_COOLER.get().asItem().getDefaultInstance(),
                        ModBlocks.SNOWMAN_COOLER.get().asItem().getDefaultInstance()).value()));
        burnerRecipes = buildFluidRecipeList();
        registration.addRecipes(JeiCategoryBlazeBurnerFluid.RECIPE_TYPE, burnerRecipes);
        snowmanCoolerRecipes = buildSnowmanCoolerFluidRecipeList();
        registration.addRecipes(JeiCategorySnowmanCoolerFluid.RECIPE_TYPE, snowmanCoolerRecipes);
        registration.addRecipes(PhantomCompostingCategory.RECIPE_TYPE,
                List.of(new PhantomCompostingCategory.PhantomCompostingRecipe()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        allCategories.forEach(c -> c.registerCatalysts(registration));
        if (OptionalMods.isLoaded(ModIds.REFURBISHED_FURNITURE)) {
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.WORKBENCH.get(), WorkbenchConstructingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.FREEZER_LIGHT.get(), FreezerSolidifyingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.STOVE_LIGHT.get(), OvenBakingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.FRYING_PAN.get(), FryingPanCookingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.CUTTING_BOARD_OAK.get(),
                    CuttingBoardSlicingCategory.TYPE, CuttingBoardCombiningCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.GRILL_WHITE.get(), GrillCookingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.MICROWAVE_LIGHT.get(), MicrowaveHeatingCategory.TYPE);
            registration.addRecipeCatalyst(com.mrcrayfish.furniture.refurbished.core.ModBlocks.TOASTER_LIGHT.get(), ToasterToastingCategory.TYPE);
        }
        registration.addRecipeCatalyst(AllBlocks.BLAZE_BURNER.asStack(), JeiCategoryBlazeBurnerFluid.RECIPE_TYPE);
        if (OptionalMods.isLoaded(ModIds.CREATE_DRAGONS_PLUS)) {
            registration.addRecipeCatalyst(Items.POWDER_SNOW_BUCKET.getDefaultInstance(), FanFreezingCategory.TYPE);
            Item connectedFreezer = BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("create_connected", "fan_freezing_catalyst"));
            if (connectedFreezer != null && connectedFreezer != Items.AIR) {
                registration.addRecipeCatalyst(connectedFreezer.getDefaultInstance(), FanFreezingCategory.TYPE);
            }
            registration.addRecipeCatalyst(ModBlocks.SNOWMAN_COOLER.get().asItem().getDefaultInstance(),
                    FanFreezingCategory.TYPE);
        }
        registration.addRecipeCatalyst(ModBlocks.SNOWMAN_COOLER.get().asItem().getDefaultInstance(),
                JeiCategorySnowmanCoolerFluid.RECIPE_TYPE);
        registration.addRecipeCatalyst(ModBlocks.PHANTOM_COMPOST.get().asItem().getDefaultInstance(), PhantomCompostingCategory.RECIPE_TYPE);
    }

    @Override
    public <T> void registerFluidSubtypes(ISubtypeRegistration registration, IPlatformFluidHelper<T> platformFluidHelper) {
        GeneticCultureFluidSubtypeInterpreter interpreter = new GeneticCultureFluidSubtypeInterpreter();
        var geneticCulture = ModFluids.GENETIC_CULTURE;
        registration.registerSubtypeInterpreter(NeoForgeTypes.FLUID_STACK, geneticCulture.source().get(), interpreter);
        registration.registerSubtypeInterpreter(NeoForgeTypes.FLUID_STACK, geneticCulture.flowing().get(), interpreter);
    }

    /** Build recipes from the client-side fuel cache (populated via network from server). */
    public static List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> buildFluidRecipeList() {
        List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> recipes = new ArrayList<>();
        ClientFuelCache.BURNER_MAP.forEach((fluid, fuelData) -> {
            Integer burnTime = fuelData.burnTime();
            Boolean isSuperHeat = fuelData.strongHeat();
            Integer amountConsume = fuelData.amountConsumed();
            if (!fluid.is(HIDDEN_FLUIDS) && burnTime != null && burnTime > 0 && isSuperHeat != null && amountConsume != null && amountConsume > 0) {
                recipes.add(new JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe(fluid, isSuperHeat, burnTime, amountConsume));
            }
        });
        return recipes;
    }

    /**
     * Called by SyncFuelMapsPacket after the client fuel cache is populated.
     * Adds any new fuel recipes to JEI if the runtime is already available
     * (covers the case where the server packet arrives after JEI has initialized).
     */
    public static void onFuelCacheUpdated() {
        updateSnowmanCoolerRecipes();
        updateBurnerRecipes();
        hideHiddenFluidFillingRecipes();
        hideFluidLogisticsFanCoolingCategory();
    }

    public static List<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> buildSnowmanCoolerFluidRecipeList() {
        return ClientFuelCache.COOLER_MAP.entrySet().stream()
                .filter(entry -> !entry.getKey().is(HIDDEN_FLUIDS))
                .sorted(java.util.Comparator.comparing(entry ->
                        net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(entry.getKey())))
                .map(entry -> new JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe(entry.getKey(),
                        entry.getValue().strongHeat(), entry.getValue().burnTime(), entry.getValue().amountConsumed()))
                .toList();
    }

    private static void updateSnowmanCoolerRecipes() {
        snowmanCoolerRecipes = refreshFuelRecipes(JeiCategorySnowmanCoolerFluid.RECIPE_TYPE,
                snowmanCoolerRecipes, buildSnowmanCoolerFluidRecipeList());
    }

    private static void updateBurnerRecipes() {
        burnerRecipes = refreshFuelRecipes(JeiCategoryBlazeBurnerFluid.RECIPE_TYPE, burnerRecipes, buildFluidRecipeList());
    }

    private static <T> List<T> refreshFuelRecipes(mezz.jei.api.recipe.RecipeType<T> type, List<T> registered, List<T> current) {
        if (jeiRuntime == null) return registered;
        var manager = jeiRuntime.getRecipeManager();
        var added = current.stream().filter(recipe -> !registered.contains(recipe)).toList();
        manager.hideRecipes(type, registered);
        manager.addRecipes(type, added);
        manager.unhideRecipes(type, current);
        var history = new ArrayList<>(registered);
        history.addAll(added);
        return history;
    }

    private static void hideHiddenFluidFillingRecipes() {
        if (jeiRuntime == null) {
            return;
        }
        var manager = jeiRuntime.getRecipeManager();
        manager.getRecipeType(Create.asResource("spout_filling"), FillingRecipe.class).ifPresent(type -> {
            var hiddenRecipes = manager.createRecipeLookup(type).get().filter(recipe -> {
                var fluids = recipe.getRequiredFluid().getFluids();
                return fluids.length > 0 && java.util.Arrays.stream(fluids)
                        .allMatch(stack -> stack.getFluid().is(HIDDEN_FLUIDS));
            }).toList();
            manager.hideRecipes(type, hiddenRecipes);
        });
    }

    private static void hideFluidLogisticsFanCoolingCategory() {
        if (jeiRuntime == null) {
            return;
        }
        var manager = jeiRuntime.getRecipeManager();
        manager.getRecipeType(ResourceLocation.fromNamespaceAndPath("fluidlogistics", "fan_cooling"))
                .ifPresent(manager::hideRecipeCategory);
    }
}
