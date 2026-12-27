package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.google.gson.*;
import io.github.jasonsimpart.createdelightcore.registry.CDItems;
import io.github.jasonsimpart.createdelightcore.registry.CDRecipeTypes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.*;

/** One datapack recipe owns the catalog, including the vanilla recipe-sync payload. */
public record BracerRecipe(ResourceLocation id, List<Tool> tools, String payload) implements SmithingRecipe {
    static final ResourceLocation ID = new ResourceLocation("createdelightcore", "tool_abilities/bracer");
    record Group(String id, String name, String heading, boolean auto) {}
    record Panel(String source, String side, int width, float scale, List<List<String>> rows,
                 List<List<String>> pending) {}
    record Hud(int order, String renderer, boolean activeOnly, Panel panel) {}
    record Tool(Group group, String ability, Item icon, String adapter, String name, String description,
                boolean selectable, boolean gui, boolean projection, int priority, boolean forgeWrench, Hud hud) {
        boolean mode() { return selectable || group.auto; }
        boolean installed(ItemStack stack) {
            var data = Bracer.data(stack).getCompound("AbilityData").getCompound(ability);
            return data.getByte("Count") > 0 && icon.builtInRegistryHolder().key().location().toString().equals(data.getString("id"));
        }
        net.minecraft.network.chat.Component label() {
            return name.isEmpty() ? icon.getDescription() : net.minecraft.network.chat.Component.translatable(name);
        }
    }

    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return CDRecipeTypes.TOOL_ABILITY.getSerializer(); }
    @Override public boolean isTemplateIngredient(ItemStack s) { return false; }
    @Override public boolean isBaseIngredient(ItemStack s) { return s.is(CDItems.TOOL_ABILITY_CHARM.get()); }
    @Override public boolean isAdditionIngredient(ItemStack s) { return tools.stream().anyMatch(t -> s.is(t.icon)); }
    @Override public boolean isSpecial() { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return CDItems.TOOL_ABILITY_CHARM.asStack(); }

    private Tool match(Container input) {
        if (!input.getItem(0).isEmpty() || !isBaseIngredient(input.getItem(1))) return null;
        for (Tool t : tools)
            if (input.getItem(2).is(t.icon) && !t.installed(input.getItem(1))) return t;
        return null;
    }

    @Override public boolean matches(Container input, Level level) {
        return match(input) != null && level.getRecipeManager().byKey(id).orElse(null) == this;
    }

    @Override public ItemStack assemble(Container input, RegistryAccess access) {
        Tool t = match(input);
        if (t == null) return ItemStack.EMPTY;
        ItemStack result = input.getItem(1).copyWithCount(1);
        Bracer.install(result, t.ability, input.getItem(2));
        if (t.mode() && !Bracer.data(result).contains("SelectedCategory")) Bracer.select(result, t);
        return result;
    }

    public static final class Serializer implements RecipeSerializer<BracerRecipe> {
        @Override public BracerRecipe fromJson(ResourceLocation id, JsonObject json) {
            return BracerCatalog.parse(id, json, true);
        }
        @Override public BracerRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return BracerCatalog.parse(id, GsonHelper.parse(buf.readUtf(262144)), false);
        }
        @Override public void toNetwork(FriendlyByteBuf buf, BracerRecipe recipe) {
            buf.writeUtf(recipe.payload, 262144);
        }
    }
}
