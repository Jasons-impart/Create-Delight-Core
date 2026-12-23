package io.github.jasonsimpart.createdelightcore.compat.jei;

import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deduplicates Create JEI virtual draining/filling entries that match a real datapack recipe.
 * Keeps real datapack recipes and keeps virtual entries that have no matching datapack recipe
 * (e.g. partial-drain bottles such as vinegar).
 */
public final class CreateFluidJeiDeduplicator {
    private static final String CREATE_NAMESPACE = "create";
    private static final int MAX_EXPANDED_COMBINATIONS = 256;

    private CreateFluidJeiDeduplicator() {}

    public static boolean isVirtualEmptyingId(@Nullable ResourceLocation id) {
        if (id == null || !CREATE_NAMESPACE.equals(id.getNamespace())) return false;
        String path = id.getPath();
        return path.startsWith("empty_") && path.contains("_of_");
    }

    public static boolean isVirtualFillingId(@Nullable ResourceLocation id) {
        if (id == null || !CREATE_NAMESPACE.equals(id.getNamespace())) return false;
        String path = id.getPath();
        return path.startsWith("fill_") && path.contains("_with_");
    }

    public static <T extends EmptyingRecipe> List<T> selectDuplicateVirtualEmptying(Collection<T> recipes) {
        List<Entry<T, EmptyingSignature>> entries = new ArrayList<>(recipes.size());
        for (T recipe : recipes) {
            if (recipe == null || recipe.getId() == null) continue;
            boolean virtual = isVirtualEmptyingId(recipe.getId());
            List<EmptyingSignature> signatures = expandEmptying(recipe);
            entries.add(new Entry<>(recipe, virtual, signatures));
        }
        return selectDuplicates(entries);
    }

    public static <T extends FillingRecipe> List<T> selectDuplicateVirtualFilling(Collection<T> recipes) {
        List<Entry<T, FillingSignature>> entries = new ArrayList<>(recipes.size());
        for (T recipe : recipes) {
            if (recipe == null || recipe.getId() == null) continue;
            boolean virtual = isVirtualFillingId(recipe.getId());
            List<FillingSignature> signatures = expandFilling(recipe);
            entries.add(new Entry<>(recipe, virtual, signatures));
        }
        return selectDuplicates(entries);
    }

    /** Pure JVM selection helper: hides virtual entries whose concrete signatures are all covered by real entries. */
    public static <T, K> List<T> selectDuplicates(Collection<Entry<T, K>> entries) {
        Set<K> realSignatures = new HashSet<>();
        for (Entry<T, K> entry : entries) {
            if (!entry.virtual()) {
                realSignatures.addAll(entry.signatures());
            }
        }
        if (realSignatures.isEmpty()) return List.of();
        List<T> duplicates = new ArrayList<>();
        for (Entry<T, K> entry : entries) {
            if (!entry.virtual() || entry.signatures().isEmpty()) continue;
            boolean allCovered = true;
            for (K signature : entry.signatures()) {
                if (!realSignatures.contains(signature)) {
                    allCovered = false;
                    break;
                }
            }
            if (allCovered) {
                duplicates.add(entry.value());
            }
        }
        return duplicates;
    }

    private static List<EmptyingSignature> expandEmptying(EmptyingRecipe recipe) {
        if (recipe.getIngredients().size() != 1) return List.of();
        List<ItemKey> inputs = expandIngredient(recipe.getIngredients().get(0));
        if (inputs.isEmpty() || inputs.size() > MAX_EXPANDED_COMBINATIONS) return List.of();
        List<FluidKey> fluidOutputs = fluidKeys(recipe.getFluidResults());
        List<OutputKey> itemOutputs = outputKeys(recipe.getRollableResults());
        if (fluidOutputs.isEmpty() && itemOutputs.isEmpty()) return List.of();

        List<EmptyingSignature> result = new ArrayList<>(inputs.size());
        for (ItemKey input : inputs) {
            result.add(new EmptyingSignature(input, fluidOutputs, itemOutputs));
        }
        return result;
    }

    private static List<FillingSignature> expandFilling(FillingRecipe recipe) {
        if (recipe.getIngredients().size() != 1 || recipe.getFluidIngredients().size() != 1) return List.of();
        List<ItemKey> itemInputs = expandIngredient(recipe.getIngredients().get(0));
        if (itemInputs.isEmpty()) return List.of();
        var requiredFluid = recipe.getRequiredFluid();
        int amount = requiredFluid.getRequiredAmount();
        List<FluidStack> matchingFluids = requiredFluid.getMatchingFluidStacks();
        if (matchingFluids.isEmpty()) return List.of();
        if ((long) itemInputs.size() * matchingFluids.size() > MAX_EXPANDED_COMBINATIONS) return List.of();

        List<OutputKey> itemOutputs = outputKeys(recipe.getRollableResults());
        if (itemOutputs.isEmpty()) return List.of();

        List<FillingSignature> result = new ArrayList<>(itemInputs.size() * matchingFluids.size());
        for (ItemKey itemInput : itemInputs) {
            for (FluidStack fluid : matchingFluids) {
                FluidKey fluidKey = fluidKey(fluid, amount);
                if (fluidKey == null) return List.of();
                result.add(new FillingSignature(itemInput, fluidKey, itemOutputs));
            }
        }
        return result;
    }

    private static List<ItemKey> expandIngredient(Ingredient ingredient) {
        ItemStack[] stacks = ingredient.getItems();
        if (stacks.length == 0) return List.of();
        List<ItemKey> keys = new ArrayList<>(stacks.length);
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (id == null) return List.of();
            keys.add(new ItemKey(id.toString(), normalizeTag(stack.getTag())));
        }
        return keys;
    }

    private static List<FluidKey> fluidKeys(List<FluidStack> fluids) {
        List<FluidKey> keys = new ArrayList<>(fluids.size());
        for (FluidStack stack : fluids) {
            FluidKey key = fluidKey(stack, stack.getAmount());
            if (key == null) return List.of();
            keys.add(key);
        }
        return keys;
    }

    @Nullable
    private static FluidKey fluidKey(FluidStack stack, int amount) {
        if (stack.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.FLUIDS.getKey(stack.getFluid());
        if (id == null) return null;
        return new FluidKey(id.toString(), amount, normalizeTag(stack.getTag()));
    }

    private static List<OutputKey> outputKeys(List<ProcessingOutput> outputs) {
        List<OutputKey> keys = new ArrayList<>(outputs.size());
        for (ProcessingOutput output : outputs) {
            ItemStack stack = output.getStack();
            if (stack.isEmpty()) continue;
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (id == null) return List.of();
            float chance = output.getChance();
            int chanceBits = Float.floatToIntBits(chance == 0.0f ? 0.0f : chance);
            keys.add(new OutputKey(id.toString(), stack.getCount(), normalizeTag(stack.getTag()), chanceBits));
        }
        return keys;
    }

    public static String normalizeTag(@Nullable CompoundTag tag) {
        return tag == null || tag.isEmpty() ? "" : tag.toString();
    }

    public record Entry<T, K>(T value, boolean virtual, List<K> signatures) {}
    public record ItemKey(String id, String nbt) {}
    public record FluidKey(String id, int amount, String nbt) {}
    public record OutputKey(String id, int count, String nbt, int chanceBits) {}
    public record EmptyingSignature(ItemKey input, List<FluidKey> fluidOutputs, List<OutputKey> itemOutputs) {}
    public record FillingSignature(ItemKey itemInput, FluidKey fluidInput, List<OutputKey> itemOutputs) {}
}
