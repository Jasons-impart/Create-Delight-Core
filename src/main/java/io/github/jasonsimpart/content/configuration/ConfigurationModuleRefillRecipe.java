package io.github.jasonsimpart.content.configuration;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.jasonsimpart.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class ConfigurationModuleRefillRecipe implements CraftingRecipe {
    private final CraftingBookCategory category;
    private final Ingredient moduleIngredient;
    private final List<ConfigurationRequirement> refillRequirements;
    private final int refillCharge;

    public ConfigurationModuleRefillRecipe(CraftingBookCategory category,
                                           Ingredient moduleIngredient,
                                           List<ConfigurationRequirement> refillRequirements,
                                           int refillCharge) {
        this.category = category;
        this.moduleIngredient = moduleIngredient;
        this.refillRequirements = List.copyOf(refillRequirements);
        this.refillCharge = refillCharge;
    }

    @Override
    public boolean matches(CraftingInput container, Level level) {
        ItemStack module = ItemStack.EMPTY;
        List<ItemStack> refillStacks = new ArrayList<>();
        for (int slot = 0; slot < container.size(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (module.isEmpty() && moduleIngredient.test(stack)
                    && stack.getItem() instanceof ConfigurationModuleItem) {
                module = stack;
            } else {
                refillStacks.add(stack);
            }
        }

        List<Ingredient> ingredients = expandedRefillIngredients();
        return !module.isEmpty() && refillStacks.size() == ingredients.size()
                && matchesIngredients(refillStacks, ingredients, 0, new boolean[ingredients.size()])
                && ConfigurationModuleManager.getCharge(module) + refillCharge
                <= ConfigurationModuleManager.getMaxCharge(module);
    }

    @Override
    public ItemStack assemble(CraftingInput container, HolderLookup.Provider registries) {
        for (int slot = 0; slot < container.size(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!moduleIngredient.test(stack) || !(stack.getItem() instanceof ConfigurationModuleItem)) {
                continue;
            }
            ItemStack result = stack.copyWithCount(1);
            ConfigurationModuleManager.getDefinition(result)
                    .ifPresent(definition -> ConfigurationModuleManager.applyDefinitionSnapshot(result, definition));
            ConfigurationModuleManager.setCharge(result,
                    ConfigurationModuleManager.getCharge(result) + refillCharge);
            ConfigurationModuleManager.ensureSelectedMode(result);
            return result;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1 + expandedRefillIngredients().size();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        ItemStack[] modules = moduleIngredient.getItems();
        return modules.length == 0 ? ItemStack.EMPTY : modules[0].getItem().getDefaultInstance();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        ingredients.add(moduleIngredient);
        ingredients.addAll(expandedRefillIngredients());
        return ingredients;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.CONFIGURATION_MODULE_REFILL.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CONFIGURATION_MODULE_REFILL.getType();
    }

    @Override
    public CraftingBookCategory category() {
        return category;
    }

    public boolean supportsModule(ItemStack stack) {
        return stack.getItem() instanceof ConfigurationModuleItem && moduleIngredient.test(stack);
    }

    public List<ConfigurationRequirement> refillRequirements() {
        return refillRequirements;
    }

    public int refillCharge() {
        return refillCharge;
    }

    private List<Ingredient> expandedRefillIngredients() {
        List<Ingredient> result = new ArrayList<>();
        for (ConfigurationRequirement requirement : refillRequirements) {
            for (int count = 0; count < requirement.count(); count++) {
                result.add(requirement.ingredient());
            }
        }
        return result;
    }

    private static boolean matchesIngredients(List<ItemStack> stacks, List<Ingredient> ingredients,
                                              int stackIndex, boolean[] usedIngredients) {
        if (stackIndex >= stacks.size()) {
            return true;
        }
        ItemStack stack = stacks.get(stackIndex);
        for (int ingredientIndex = 0; ingredientIndex < ingredients.size(); ingredientIndex++) {
            if (usedIngredients[ingredientIndex] || !ingredients.get(ingredientIndex).test(stack)) {
                continue;
            }
            usedIngredients[ingredientIndex] = true;
            if (matchesIngredients(stacks, ingredients, stackIndex + 1, usedIngredients)) {
                return true;
            }
            usedIngredients[ingredientIndex] = false;
        }
        return false;
    }

    public static class Serializer implements RecipeSerializer<ConfigurationModuleRefillRecipe> {
        private static final MapCodec<ConfigurationModuleRefillRecipe> CODEC =
                RecordCodecBuilder.mapCodec(instance -> instance.group(
                        CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC)
                                .forGetter(ConfigurationModuleRefillRecipe::category),
                        Ingredient.CODEC_NONEMPTY.fieldOf("module")
                                .forGetter(recipe -> recipe.moduleIngredient),
                        ConfigurationRequirement.CODEC.listOf().fieldOf("ingredients")
                                .forGetter(ConfigurationModuleRefillRecipe::refillRequirements),
                        Codec.INT.fieldOf("charge")
                                .forGetter(ConfigurationModuleRefillRecipe::refillCharge)
                ).apply(instance, ConfigurationModuleRefillRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, ConfigurationModuleRefillRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::encode, Serializer::decode);

        @Override
        public MapCodec<ConfigurationModuleRefillRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ConfigurationModuleRefillRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static void encode(RegistryFriendlyByteBuf buffer, ConfigurationModuleRefillRecipe recipe) {
            buffer.writeEnum(recipe.category);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.moduleIngredient);
            buffer.writeVarInt(recipe.refillRequirements.size());
            for (ConfigurationRequirement requirement : recipe.refillRequirements) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, requirement.ingredient());
                ByteBufCodecs.VAR_INT.encode(buffer, requirement.count());
            }
            buffer.writeVarInt(recipe.refillCharge);
        }

        private static ConfigurationModuleRefillRecipe decode(RegistryFriendlyByteBuf buffer) {
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            Ingredient module = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            int ingredientCount = buffer.readVarInt();
            List<ConfigurationRequirement> ingredients = new ArrayList<>(ingredientCount);
            for (int index = 0; index < ingredientCount; index++) {
                ingredients.add(new ConfigurationRequirement(
                        Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                        ByteBufCodecs.VAR_INT.decode(buffer)));
            }
            return new ConfigurationModuleRefillRecipe(category, module, ingredients, buffer.readVarInt());
        }
    }
}
