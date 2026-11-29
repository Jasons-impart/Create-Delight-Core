package io.github.jasonsimpart.util;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.21.1 的配方对象本身不再带 id，但存档里判定「这条配方是否被禁用/是否继承品质」仍然按 id 走。
 * <p>
 * 这里统一做「配方对象 → {@link RecipeHolder}」的反查，并按对象身份缓存，避免每次判定都扫全表。
 */
public final class RecipeIdentity {
    private static final Map<Recipe<?>, RecipeHolder<?>> HOLDERS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private RecipeIdentity() {
    }

    @Nullable
    public static RecipeHolder<?> holderOf(@Nullable Recipe<?> recipe, @Nullable Level level) {
        if (recipe == null) {
            return null;
        }
        var cached = HOLDERS.get(recipe);
        if (cached != null) {
            return cached;
        }
        RecipeManager manager = manager(level);
        if (manager == null) {
            return null;
        }
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            if (holder.value() == recipe) {
                HOLDERS.put(recipe, holder);
                return holder;
            }
        }
        return null;
    }

    @Nullable
    public static ResourceLocation idOf(@Nullable Recipe<?> recipe) {
        return idOf(recipe, null);
    }

    @Nullable
    public static ResourceLocation idOf(@Nullable Recipe<?> recipe, @Nullable Level level) {
        RecipeHolder<?> holder = holderOf(recipe, level);
        return holder == null ? null : holder.id();
    }

    public static boolean isRecipe(@Nullable Recipe<?> recipe, ResourceLocation id) {
        return id != null && id.equals(idOf(recipe));
    }

    @Nullable
    private static RecipeManager manager(@Nullable Level level) {
        if (level != null) {
            return level.getRecipeManager();
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.getRecipeManager();
        }
        if (FMLEnvironment.dist.isClient()) {
            var clientLevel = Minecraft.getInstance().level;
            if (clientLevel != null) {
                return clientLevel.getRecipeManager();
            }
        }
        return null;
    }
}
