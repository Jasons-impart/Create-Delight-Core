package io.github.jasonsimpart.compat.jei;

import com.forsteri.createliquidfuel.core.LiquidFuel;
import com.forsteri.createliquidfuel.core.LiquidFuels;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import io.github.jasonsimpart.compat.jei.category.FanFreezingCategory;
import fr.iglee42.cmr.init.CMRRegistries;
import io.github.jasonsimpart.compat.jei.category.JeiCategoryBlazeBurnerFluid;
import io.github.jasonsimpart.compat.jei.category.JeiCategorySnowmanCoolerFluid;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.recipe.FanFreezingRecipe;
import io.github.jasonsimpart.network.ClientFuelCache;
import io.github.jasonsimpart.registry.ModItems;
import io.github.jasonsimpart.registry.ModRecipeTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@JeiPlugin
public final class CreateDelightJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "jei_plugin");
    private static final String FORCE_SHOW_PROPERTY = "createdelightcore.showIntermediatesInJei";
    private static final String FORCE_HIDE_PROPERTY = "createdelightcore.hideIntermediatesInJei";
    private static IJeiRuntime jeiRuntime;
    private static final Set<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> registeredBlazeRecipes = new LinkedHashSet<>();
    private static final Set<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> visibleBlazeRecipes = new LinkedHashSet<>();
    private static final Set<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> registeredCoolerRecipes = new LinkedHashSet<>();
    private static final Set<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> visibleCoolerRecipes = new LinkedHashSet<>();
    private final List<CreateRecipeCategory<?>> createCategories = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
        ClientFuelCache.onUpdate = CreateDelightJeiPlugin::onFuelCacheUpdated;
        onFuelCacheUpdated();

        var manager = runtime.getIngredientManager();
        var hiddenCoins = List.of("gold_coinstack", "netherite_coinstack", "brass_coin", "brass_coinstack",
                "iron_coinstack", "copper_coinstack", "industrial_iron_coin", "industrial_iron_coinstack", "zinc_coin", "zinc_coinstack")
                .stream().map(path -> ResourceLocation.fromNamespaceAndPath("createdeco", path))
                .flatMap(id -> BuiltInRegistries.ITEM.getOptional(id).stream())
                .map(ItemStack::new).toList();
        manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hiddenCoins);
        BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse("minecraft:milk"))
                .ifPresent(fluid -> manager.addIngredientsAtRuntime(mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,
                        List.of(new net.neoforged.neoforge.fluids.FluidStack(fluid, 1000))));

        if (!shouldHideIntermediates()) {
            return;
        }

        List<ItemStack> stacks = intermediateStacks();
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
        CreateDelightCore.LOGGER.debug("CDC hid {} intermediate items from JEI", stacks.size());
    }

    @Override
    public void onRuntimeUnavailable() {
        jeiRuntime = null;
        registeredBlazeRecipes.clear();
        visibleBlazeRecipes.clear();
        registeredCoolerRecipes.clear();
        visibleCoolerRecipes.clear();
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        loadCreateCategories();
        registration.addRecipeCategories(createCategories.toArray(IRecipeCategory[]::new));
        registration.addRecipeCategories(new JeiCategoryBlazeBurnerFluid(registration.getJeiHelpers()));
        registration.addRecipeCategories(new JeiCategorySnowmanCoolerFluid(registration.getJeiHelpers()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(io.github.jasonsimpart.registry.ModBlocks.FRAGMENT_OF_BORDER.get().asItem().getDefaultInstance(), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.createdelightcore.fragment_of_border"));
        createCategories.forEach(category -> category.registerRecipes(registration));

        registeredBlazeRecipes.clear();
        visibleBlazeRecipes.clear();
        registeredCoolerRecipes.clear();
        visibleCoolerRecipes.clear();

        List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> blazeRecipes = buildBlazeBurnerFluidRecipes();
        List<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> coolerRecipes = buildSnowmanCoolerFluidRecipes();
        registeredBlazeRecipes.addAll(blazeRecipes);
        visibleBlazeRecipes.addAll(blazeRecipes);
        registeredCoolerRecipes.addAll(coolerRecipes);
        visibleCoolerRecipes.addAll(coolerRecipes);

        registration.addRecipes(JeiCategoryBlazeBurnerFluid.RECIPE_TYPE, blazeRecipes);
        registration.addRecipes(JeiCategorySnowmanCoolerFluid.RECIPE_TYPE, coolerRecipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        createCategories.forEach(category -> category.registerCatalysts(registration));
        registration.addRecipeCatalyst(AllBlocks.BLAZE_BURNER.asStack(), JeiCategoryBlazeBurnerFluid.RECIPE_TYPE);
        registration.addRecipeCatalyst(CMRRegistries.SNOWMAN_COOLER.asStack(), JeiCategorySnowmanCoolerFluid.RECIPE_TYPE);
    }

    private void loadCreateCategories() {
        createCategories.clear();
        createCategories.add(new CreateRecipeCategory.Builder<>(FanFreezingRecipe.class)
                .addTypedRecipes(ModRecipeTypes.FAN_FREEZING)
                .addRecipeListConsumer(recipes -> recipes.removeIf(ModRecipeTypes::shouldIgnoreInAutomation))
                .catalystStack(fanCatalyst())
                .doubleItemIcon(AllItems.PROPELLER.get(), Items.POWDER_SNOW_BUCKET)
                .emptyBackground(178, 72)
                .build(ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "fan_freezing"),
                        FanFreezingCategory::new));
    }

    private static Supplier<ItemStack> fanCatalyst() {
        return () -> {
            ItemStack stack = AllBlocks.ENCASED_FAN.asStack();
            stack.set(DataComponents.CUSTOM_NAME, Component.translatable("createdelightcore.recipe.fan_freezing.fan")
                    .withStyle(style -> style.withItalic(false)));
            return stack;
        };
    }

    private static void onFuelCacheUpdated() {
        if (jeiRuntime == null) {
            return;
        }

        IRecipeManager manager = jeiRuntime.getRecipeManager();
        reconcileRecipes(
                manager,
                JeiCategoryBlazeBurnerFluid.RECIPE_TYPE,
                registeredBlazeRecipes,
                visibleBlazeRecipes,
                buildBlazeBurnerFluidRecipes()
        );
        reconcileRecipes(
                manager,
                JeiCategorySnowmanCoolerFluid.RECIPE_TYPE,
                registeredCoolerRecipes,
                visibleCoolerRecipes,
                buildSnowmanCoolerFluidRecipes()
        );
    }

    private static <T> void reconcileRecipes(
            IRecipeManager manager,
            RecipeType<T> recipeType,
            Set<T> registered,
            Set<T> visible,
            List<T> nextRecipes
    ) {
        Set<T> next = new LinkedHashSet<>(nextRecipes);

        List<T> toHide = visible.stream()
                .filter(recipe -> !next.contains(recipe))
                .toList();
        if (!toHide.isEmpty()) {
            manager.hideRecipes(recipeType, toHide);
        }

        List<T> toUnhide = next.stream()
                .filter(recipe -> registered.contains(recipe) && !visible.contains(recipe))
                .toList();
        if (!toUnhide.isEmpty()) {
            manager.unhideRecipes(recipeType, toUnhide);
        }

        List<T> toAdd = next.stream()
                .filter(recipe -> !registered.contains(recipe))
                .toList();
        if (!toAdd.isEmpty()) {
            manager.addRecipes(recipeType, toAdd);
            registered.addAll(toAdd);
        }

        visible.clear();
        visible.addAll(next);
    }

    private static List<JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe> buildBlazeBurnerFluidRecipes() {
        Map<Fluid, ClientFuelCache.FuelData> merged = new LinkedHashMap<>(ClientFuelCache.BURNER_MAP);
        BuiltInRegistries.FLUID.forEach(fluid -> {
            if (fluid == Fluids.EMPTY || (fluid instanceof FlowingFluid && !fluid.isSource(fluid.defaultFluidState()))) {
                return;
            }
            LiquidFuel dataMapFuel = fluid.builtInRegistryHolder().getData(LiquidFuels.DATA_MAP);
            if (dataMapFuel != null) {
                merged.put(fluid, new ClientFuelCache.FuelData(
                        dataMapFuel.burnTime(),
                        dataMapFuel.superHeat(),
                        dataMapFuel.amountConsumedPerTick()
                ));
            }
        });

        return merged.entrySet().stream()
                .sorted(Comparator.comparing(entry -> String.valueOf(BuiltInRegistries.FLUID.getKey(entry.getKey()))))
                .map(entry -> new JeiCategoryBlazeBurnerFluid.BlazeBurnerFluidRecipe(
                        entry.getKey(),
                        entry.getValue().strongHeat(),
                        entry.getValue().burnTime(),
                        entry.getValue().amountConsumed()
                ))
                .toList();
    }

    private static List<JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe> buildSnowmanCoolerFluidRecipes() {
        return ClientFuelCache.COOLER_MAP.entrySet().stream()
                .sorted(Comparator.comparing(entry -> String.valueOf(BuiltInRegistries.FLUID.getKey(entry.getKey()))))
                .map(entry -> new JeiCategorySnowmanCoolerFluid.SnowmanCoolerFluidRecipe(
                        entry.getKey(),
                        entry.getValue().strongHeat(),
                        entry.getValue().burnTime(),
                        entry.getValue().amountConsumed()
                ))
                .toList();
    }

    private static boolean shouldHideIntermediates() {
        if (Boolean.getBoolean(FORCE_SHOW_PROPERTY)) {
            return false;
        }
        return FMLLoader.isProduction() || Boolean.getBoolean(FORCE_HIDE_PROPERTY);
    }

    private static List<ItemStack> intermediateStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        addAll(stacks, ModItems.UNBAKED_MUFFIN_ITEMS);
        addAll(stacks, ModItems.POPSICLE_MOLD_FILLED_ITEMS);
        addAll(stacks, ModItems.POPSICLE_MOLD_SOLID_ITEMS);
        add(stacks, ModItems.POTATO_STEW_BEEF);
        add(stacks, ModItems.OIL_DOUGH_WITH_BUTTER);
        addAll(stacks, ModItems.AE_INTERMEDIATE_ITEMS);
        addAll(stacks, ModItems.CREATE_MACHINE_TRANSITIONAL_ITEMS);
        addAll(stacks, ModItems.AMMO_TRANSITIONAL_ITEMS);
        addAll(stacks, ModItems.BURGER_SANDWICH_TRANSITIONAL_ITEMS);
        addAll(stacks, ModItems.SUSHI_TRANSITIONAL_ITEMS);
        addAll(stacks, ModItems.GENERATED_UNFINISHED_ITEMS);
        return List.copyOf(stacks);
    }

    private static void addAll(List<ItemStack> stacks, Collection<? extends DeferredItem<? extends Item>> items) {
        items.forEach(item -> add(stacks, item));
    }

    private static void add(List<ItemStack> stacks, DeferredItem<? extends Item> item) {
        stacks.add(item.get().getDefaultInstance());
    }
}
