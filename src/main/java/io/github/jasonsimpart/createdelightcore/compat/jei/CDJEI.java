package io.github.jasonsimpart.createdelightcore.compat.jei;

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
import com.mrcrayfish.furniture.refurbished.core.ModBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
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
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.jei.category.CDProcessingViaFanCategory;
import io.github.jasonsimpart.createdelightcore.compat.jei.category.JeiCategoryBlazeBurnerFluid;
import io.github.jasonsimpart.createdelightcore.compat.jei.category.JeiCategorySnowmanCoolerFluid;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import io.github.jasonsimpart.createdelightcore.compat.jei.category.PhantomCompostingCategory;
import io.github.jasonsimpart.createdelightcore.network.ClientFuelCache;
import io.github.jasonsimpart.createdelightcore.registry.CDBlocks;
import io.github.jasonsimpart.createdelightcore.registry.CDFluids;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.forge.ForgeTypes;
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
    static {
        io.github.jasonsimpart.createdelightcore.compat.jei.anvil.AnvilClicks.register();
    }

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

    private <T extends Recipe<?>> CategoryBuilder<T> builder(Class<? extends T> recipeClass) {
        return new CategoryBuilder<>(recipeClass);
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
        hideDuplicateVirtualFluidRecipes();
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
                List.of(new ProcessingRecipeBuilder<>(
                        ConversionRecipe::new, CreateDelightCore.id("snowman_capture"))
                        .require(CDBlocks.EMPTY_SNOWMAN_COOLER.get())
                        .output(CDBlocks.SNOWMAN_COOLER.get())
                        .build()));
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
        if (ModList.get().isLoaded("casualness_delight")) {
            var deepFryingType = com.va11halla.casualness_delight.integration.jei.JEIPlugin.INFUSION_TYPE;
            Item deepFryingPan = ForgeRegistries.ITEMS.getValue(
                    ResourceLocation.fromNamespaceAndPath("casualness_delight", "deep_frying_pan"));
            if (deepFryingPan != null && deepFryingPan != Items.AIR) {
                registration.addRecipeCatalyst(deepFryingPan.getDefaultInstance(), deepFryingType);
            }
            Item stove = ForgeRegistries.ITEMS.getValue(
                    ResourceLocation.fromNamespaceAndPath("farmersdelight", "stove"));
            if (stove != null && stove != Items.AIR) {
                registration.addRecipeCatalyst(stove.getDefaultInstance(), deepFryingType);
            }
        }
        if (ModList.get().isLoaded("refurbished_furniture")) {
            registration.addRecipeCatalyst(ModBlocks.WORKBENCH.get(), WorkbenchConstructingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.FREEZER_LIGHT.get(), FreezerSolidifyingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.STOVE_LIGHT.get(), OvenBakingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.FRYING_PAN.get(), FryingPanCookingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.CUTTING_BOARD_OAK.get(),
                    CuttingBoardSlicingCategory.TYPE, CuttingBoardCombiningCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.GRILL_WHITE.get(), GrillCookingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.MICROWAVE_LIGHT.get(), MicrowaveHeatingCategory.TYPE);
            registration.addRecipeCatalyst(ModBlocks.TOASTER_LIGHT.get(), ToasterToastingCategory.TYPE);
        }
        registration.addRecipeCatalyst(AllBlocks.BLAZE_BURNER.asStack(), JeiCategoryBlazeBurnerFluid.RECIPE_TYPE);
        if (ModList.get().isLoaded("create_dragons_plus")) {
            registration.addRecipeCatalyst(Items.POWDER_SNOW_BUCKET.getDefaultInstance(), FanFreezingCategory.TYPE);
            Item connectedFreezer = ForgeRegistries.ITEMS.getValue(
                    ResourceLocation.fromNamespaceAndPath("create_connected", "fan_freezing_catalyst"));
            if (connectedFreezer != null && connectedFreezer != Items.AIR) {
                registration.addRecipeCatalyst(connectedFreezer.getDefaultInstance(), FanFreezingCategory.TYPE);
            }
            registration.addRecipeCatalyst(CDBlocks.SNOWMAN_COOLER.asStack(),
                    FanFreezingCategory.TYPE);
        }
        registration.addRecipeCatalyst(CDBlocks.SNOWMAN_COOLER.asStack(),
                JeiCategorySnowmanCoolerFluid.RECIPE_TYPE);
        registration.addRecipeCatalyst(CDBlocks.PHANTOM_COMPOST.asStack(), PhantomCompostingCategory.RECIPE_TYPE);
    }

    @Override
    public <T> void registerFluidSubtypes(ISubtypeRegistration registration, IPlatformFluidHelper<T> platformFluidHelper) {
        GeneticCultureFluidSubtypeInterpreter interpreter = new GeneticCultureFluidSubtypeInterpreter();
        var geneticCulture = CDFluids.GENETIC_CULTURE.get();
        registration.registerSubtypeInterpreter(ForgeTypes.FLUID_STACK, geneticCulture.getSource(), interpreter);
        registration.registerSubtypeInterpreter(ForgeTypes.FLUID_STACK, geneticCulture.getFlowing(), interpreter);
    }

    /** Build recipes from the client-side fuel cache (populated via network from server). */
    public static List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> buildFluidRecipeList() {
        List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> recipes = new ArrayList<>();
        ClientFuelCache.BURNER_MAP.forEach((fluid, triplet) -> {
            Integer burnTime = triplet.getFirst();
            Boolean isSuperHeat = triplet.getSecond();
            Integer amountConsume = triplet.getThird();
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
    }

    public static List<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> buildSnowmanCoolerFluidRecipeList() {
        return ClientFuelCache.COOLER_MAP.entrySet().stream()
                .filter(entry -> !entry.getKey().is(HIDDEN_FLUIDS))
                .sorted(java.util.Comparator.comparing(entry ->
                        net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(entry.getKey())))
                .map(entry -> new JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe(entry.getKey(),
                        entry.getValue().getSecond(), entry.getValue().getFirst(), entry.getValue().getThird()))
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
                var fluids = recipe.getRequiredFluid().getMatchingFluidStacks();
                return !fluids.isEmpty() && fluids.stream().allMatch(stack -> stack.getFluid().is(HIDDEN_FLUIDS));
            }).toList();
            manager.hideRecipes(type, hiddenRecipes);
        });
    }

    private static void hideDuplicateVirtualFluidRecipes() {
        if (jeiRuntime == null) {
            return;
        }
        var manager = jeiRuntime.getRecipeManager();
        manager.getRecipeType(Create.asResource("draining"), EmptyingRecipe.class).ifPresent(type -> {
            var all = manager.createRecipeLookup(type).get().toList();
            var hidden = CreateFluidJeiDeduplicator.selectDuplicateVirtualEmptying(all);
            if (!hidden.isEmpty()) {
                manager.hideRecipes(type, hidden);
                CreateDelightCore.LOGGER.info("Hid {} duplicate virtual Create draining recipe(s) in JEI", hidden.size());
            }
        });
        manager.getRecipeType(Create.asResource("spout_filling"), FillingRecipe.class).ifPresent(type -> {
            var all = manager.createRecipeLookup(type).get().toList();
            var hidden = CreateFluidJeiDeduplicator.selectDuplicateVirtualFilling(all);
            if (!hidden.isEmpty()) {
                manager.hideRecipes(type, hidden);
                CreateDelightCore.LOGGER.info("Hid {} duplicate virtual Create filling recipe(s) in JEI", hidden.size());
            }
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

    private class CategoryBuilder<T extends Recipe<?>> {
        private final Class<? extends T> recipeClass;
        private Predicate<CRecipes> predicate = cRecipes -> true;

        private IDrawable background;
        private IDrawable icon;

        private final List<Consumer<List<T>>> recipeListConsumers = new ArrayList<>();
        private final List<Supplier<? extends ItemStack>> catalysts = new ArrayList<>();

        public CategoryBuilder(Class<? extends T> recipeClass) {
            this.recipeClass = recipeClass;
        }

        public CategoryBuilder<T> enableIf(Predicate<CRecipes> predicate) {
            this.predicate = predicate;
            return this;
        }

        public CategoryBuilder<T> enableWhen(Function<CRecipes, ConfigBase.ConfigBool> configValue) {
            predicate = c -> configValue.apply(c).get();
            return this;
        }

        public CategoryBuilder<T> addRecipeListConsumer(Consumer<List<T>> consumer) {
            recipeListConsumers.add(consumer);
            return this;
        }

        public CategoryBuilder<T> addRecipes(Supplier<Collection<? extends T>> collection) {
            return addRecipeListConsumer(recipes -> recipes.addAll(collection.get()));
        }

        public CategoryBuilder<T> addAllRecipesIf(Predicate<Recipe<?>> pred) {
            return addRecipeListConsumer(recipes -> CreateJEI.consumeAllRecipes(recipe -> {
                if (pred.test(recipe)) {
                    recipes.add((T) recipe);
                }
            }));
        }

        public CategoryBuilder<T> addAllRecipesIf(Predicate<Recipe<?>> pred, Function<Recipe<?>, T> converter) {
            return addRecipeListConsumer(recipes -> CreateJEI.consumeAllRecipes(recipe -> {
                if (pred.test(recipe)) {
                    recipes.add(converter.apply(recipe));
                }
            }));
        }

        public CategoryBuilder<T> addTypedRecipes(IRecipeTypeInfo recipeTypeEntry) {
            return addTypedRecipes(recipeTypeEntry::getType);
        }

        public CategoryBuilder<T> addTypedRecipes(Supplier<RecipeType<? extends T>> recipeType) {
            return addRecipeListConsumer(recipes -> CreateJEI.<T>consumeTypedRecipes(recipes::add, recipeType.get()));
        }

        public CategoryBuilder<T> addTypedRecipes(Supplier<RecipeType<? extends T>> recipeType, Function<Recipe<?>, T> converter) {
            return addRecipeListConsumer(recipes -> CreateJEI.<T>consumeTypedRecipes(recipe -> recipes.add(converter.apply(recipe)), recipeType.get()));
        }

        public CategoryBuilder<T> addTypedRecipesIf(Supplier<RecipeType<? extends T>> recipeType, Predicate<Recipe<?>> pred) {
            return addRecipeListConsumer(recipes -> CreateJEI.<T>consumeTypedRecipes(recipe -> {
                if (pred.test(recipe)) {
                    recipes.add(recipe);
                }
            }, recipeType.get()));
        }

        public CategoryBuilder<T> addTypedRecipesExcluding(Supplier<RecipeType<? extends T>> recipeType,
                                                           Supplier<RecipeType<? extends T>> excluded) {
            return addRecipeListConsumer(recipes -> {
                List<Recipe<?>> excludedRecipes = CreateJEI.getTypedRecipes(excluded.get());
                CreateJEI.<T>consumeTypedRecipes(recipe -> {
                    for (Recipe<?> excludedRecipe : excludedRecipes) {
                        if (CreateJEI.doInputsMatch(recipe, excludedRecipe)) {
                            return;
                        }
                    }
                    recipes.add(recipe);
                }, recipeType.get());
            });
        }

        public CategoryBuilder<T> removeRecipes(Supplier<RecipeType<? extends T>> recipeType) {
            return addRecipeListConsumer(recipes -> {
                List<Recipe<?>> excludedRecipes = CreateJEI.getTypedRecipes(recipeType.get());
                recipes.removeIf(recipe -> {
                    for (Recipe<?> excludedRecipe : excludedRecipes)
                        if (CreateJEI.doInputsMatch(recipe, excludedRecipe) && CreateJEI.doOutputsMatch(recipe, excludedRecipe))
                            return true;
                    return false;
                });
            });
        }

        public CategoryBuilder<T> removeNonAutomation() {
            return addRecipeListConsumer(recipes -> recipes.removeIf(recipe -> recipe.getId().getPath().endsWith("_manual_only")));
        }

        public CategoryBuilder<T> catalystStack(Supplier<ItemStack> supplier) {
            catalysts.add(supplier);
            return this;
        }

        public CategoryBuilder<T> catalyst(Supplier<ItemLike> supplier) {
            return catalystStack(() -> new ItemStack(supplier.get()
                    .asItem()));
        }

        public CategoryBuilder<T> icon(IDrawable icon) {
            this.icon = icon;
            return this;
        }

        public CategoryBuilder<T> itemIcon(ItemLike item) {
            icon(new ItemIcon(() -> new ItemStack(item)));
            return this;
        }

        public CategoryBuilder<T> doubleItemIcon(ItemLike item1, ItemLike item2) {
            icon(new DoubleItemIcon(() -> new ItemStack(item1), () -> new ItemStack(item2)));
            return this;
        }

        public CategoryBuilder<T> background(IDrawable background) {
            this.background = background;
            return this;
        }

        public CategoryBuilder<T> emptyBackground(int width, int height) {
            background(new EmptyBackground(width, height));
            return this;
        }

        public CreateRecipeCategory<T> build(String name, CreateRecipeCategory.Factory<T> factory) {
            Supplier<List<T>> recipesSupplier;
            if (predicate.test(AllConfigs.server().recipes)) {
                recipesSupplier = () -> {
                    List<T> recipes = new ArrayList<>();
                    for (Consumer<List<T>> consumer : recipeListConsumers)
                        consumer.accept(recipes);
                    return recipes;
                };
            } else {
                recipesSupplier = () -> Collections.emptyList();
            }

            CreateRecipeCategory.Info<T> info = new CreateRecipeCategory.Info<>(
                    new mezz.jei.api.recipe.RecipeType<>(Create.asResource(name), recipeClass),
                    Component.translatable(CreateDelightCore.MODID + ".recipe." + name), background, icon, recipesSupplier, catalysts);
            CreateRecipeCategory<T> category = factory.create(info);
            allCategories.add(category);
            return category;
        }
    }
}
