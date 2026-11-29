package io.github.jasonsimpart.mixin.createmetallurgy;

import fr.lucreeper74.createmetallurgy.content.blocks.belt_grinder.BeltGrinderBlockEntity;
import io.github.jasonsimpart.Config;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mixin(value = BeltGrinderBlockEntity.class, remap = false)
public class BeltGrinderBlockEntityMixin {

    @Inject(method = "getRecipes", at = @At("RETURN"), cancellable = true)
    private void createdelightcore$filterBlockedSandpaperRecipes(CallbackInfoReturnable<List<? extends Recipe<?>>> cir) {
        List<? extends String> blocked = Config.BELT_GRINDER_BLOCKED_SANDPAPER_RECIPES.get();
        if (blocked == null || blocked.isEmpty())
            return;

        List<? extends Recipe<?>> recipes = cir.getReturnValue();
        if (recipes == null || recipes.isEmpty())
            return;

        // 1.21.1 的配方对象不再带 id，先把被禁用的 id 解析成配方实例再按身份过滤。
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level == null)
            return;

        Set<Recipe<?>> blockedRecipes = new HashSet<>();
        for (String recipeId : blocked) {
            ResourceLocation id = ResourceLocation.tryParse(recipeId);
            if (id == null)
                continue;
            level.getRecipeManager().byKey(id).ifPresent(holder -> blockedRecipes.add(holder.value()));
        }
        if (blockedRecipes.isEmpty())
            return;

        List<Recipe<?>> filtered = new ArrayList<>(recipes.size());
        boolean changed = false;

        for (Recipe<?> recipe : recipes) {
            if (blockedRecipes.contains(recipe)) {
                changed = true;
                continue;
            }
            filtered.add(recipe);
        }

        if (changed) {
            cir.setReturnValue(filtered);
            cir.cancel();
        }
    }
}
