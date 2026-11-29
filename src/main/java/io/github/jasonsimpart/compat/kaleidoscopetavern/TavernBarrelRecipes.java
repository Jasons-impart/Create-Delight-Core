package io.github.jasonsimpart.compat.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.container.BarrelRecipeContainer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** KubeJS declares exact amounts beside the recipe and opts in to fixed-batch brewing. */
public final class TavernBarrelRecipes {
    private static final Map<ResourceLocation, FixedBatch> FIXED_BATCHES = new ConcurrentHashMap<>();

    private TavernBarrelRecipes() {}

    public static void registerFixedBatch(String recipeId, int[] ingredientCounts) {
        if (ingredientCounts.length < 1 || ingredientCounts.length > 4
                || Arrays.stream(ingredientCounts).anyMatch(count -> count <= 0)) {
            throw new IllegalArgumentException("Invalid fixed barrel batch for " + recipeId);
        }
        var id = ResourceLocation.parse(recipeId);
        var batch = new FixedBatch(Arrays.stream(ingredientCounts).boxed().toList());
        var previous = FIXED_BATCHES.putIfAbsent(id, batch);
        if (previous != null && !previous.equals(batch)) {
            throw new IllegalStateException("Conflicting fixed barrel batch for " + recipeId + "; restart to change it");
        }
    }

    @Nullable
    public static FixedBatch fixedBatch(BarrelRecipe recipe) {
        var id = createdelightcore$idOf(recipe);
        return id == null ? null : FIXED_BATCHES.get(id);
    }

    /**
     * 1.21.1 的配方对象不再携带 id，KubeJS 却按 id 登记批次数，
     * 这里按对象身份从配方管理器反查一次 id 并缓存，避免每次查询都扫全表。
     */
    private static final Map<BarrelRecipe, ResourceLocation> ID_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Nullable
    private static ResourceLocation createdelightcore$idOf(@Nullable BarrelRecipe recipe) {
        if (recipe == null) return null;
        var cached = ID_CACHE.get(recipe);
        if (cached != null) return cached;
        RecipeManager manager = createdelightcore$recipeManager();
        if (manager == null) return null;
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            if (holder.value() == recipe) {
                ID_CACHE.put(recipe, holder.id());
                return holder.id();
            }
        }
        return null;
    }

    @Nullable
    private static RecipeManager createdelightcore$recipeManager() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.getRecipeManager();
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level != null) return level.getRecipeManager();
        }
        return null;
    }

    public record FixedBatch(List<Integer> ingredientCounts) {
        public boolean matches(BarrelRecipe recipe, BarrelRecipeContainer input) {
            var ingredients = recipe.ingredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
            if (input.getFluid() != recipe.fluid() || ingredients.size() != ingredientCounts.size()) return false;
            var stacks = input.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
            int[] remaining = ingredientCounts.stream().mapToInt(Integer::intValue).toArray();
            return matches(ingredients, stacks, remaining, 0);
        }

        // Allow an ingredient group to be split across physical slots without relying on their order.
        private static boolean matches(List<Ingredient> ingredients, List<ItemStack> stacks, int[] remaining, int slot) {
            if (slot == stacks.size()) return Arrays.stream(remaining).allMatch(count -> count == 0);

            ItemStack stack = stacks.get(slot);
            int count = stack.getCount();
            for (int index = 0; index < remaining.length; index++) {
                if (remaining[index] < count || !ingredients.get(index).test(stack)) continue;
                remaining[index] -= count;
                if (matches(ingredients, stacks, remaining, slot + 1)) return true;
                remaining[index] += count;
            }
            return false;
        }
    }
}
