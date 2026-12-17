package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.AnvilPage.*;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/** Index only the material/tool pairs present in this lookup, never an entire tag. */
final class RepairIndex {
    private record Group(Object family, Set<StackKey> tools) {}
    private final Map<StackKey, AnvilPage> tools = new LinkedHashMap<>();
    private final Map<AnvilPage, Map<Object, List<Choice>>> alternatives = new LinkedHashMap<>();
    private final Map<StackKey, Map<StackKey, Choice>> materials = new LinkedHashMap<>();
    private AnvilPage self;
    private final Set<StackKey> selfTools = new HashSet<>();

    private static ItemStack icon(ItemStack tool) {
        ItemStack clean = tool.copy();
        clean.setDamageValue(0);
        return clean;
    }

    private AnvilPage toolPage(ItemStack tool) {
        ItemStack clean = icon(tool);
        return tools.computeIfAbsent(new StackKey(clean), k ->
                new AnvilPage(List.of(clean), null, Kind.REPAIR, true));
    }

    void addSelf(IJeiAnvilRecipe recipe, boolean byTool) {
        var left = recipe.getLeftInputs();
        ItemStack icon = icon(left.get(0));
        if (!selfTools.add(new StackKey(icon))) return;
        var right = recipe.getRightInputs();
        AnvilPage page;
        if (byTool) {
            page = toolPage(left.get(0));
        } else {
            if (self == null) self = new AnvilPage(List.of(new ItemStack(Items.ANVIL)), null, Kind.SELF, false);
            page = self;
        }
        page.entries.add(new Entry(List.of(icon), null, AnvilPage.choices(right, recipe)));
    }

    private Object bucket(ItemStack stack) {
        Family category = AnvilPage.family(stack);
        return category == Family.OTHER ? new StackKey(stack) : category;
    }

    void addMaterials(IJeiAnvilRecipe recipe, boolean byTool, List<ItemStack> inputs) {
        ItemStack tool = recipe.getLeftInputs().get(0);
        var right = recipe.getRightInputs();
        if (byTool) {
            var groups = alternatives.computeIfAbsent(toolPage(tool), k -> new LinkedHashMap<>());
            for (ItemStack material : right) {
                groups.computeIfAbsent(bucket(material), k -> new ArrayList<>()).add(new Choice(material, recipe));
            }
            return;
        }
        boolean filter = inputs.stream().anyMatch(s -> right.stream().anyMatch(m -> s.is(m.getItem())));
        for (ItemStack material : right) {
            if (filter && inputs.stream().noneMatch(s -> s.is(material.getItem()))) continue;
            materials.computeIfAbsent(new StackKey(material), k -> new LinkedHashMap<>())
                    .putIfAbsent(new StackKey(tool), new Choice(material, recipe));
        }
    }

    void appendTo(List<IJeiAnvilRecipe> result) {
        // Self repairs have already been inserted, so they always precede materials.
        alternatives.forEach((page, groups) -> groups.values().forEach(list ->
                page.entries.add(new Entry(list.stream().map(Choice::right).toList(), null, list))));
        result.addAll(tools.values());
        if (self != null) result.add(self);

        Map<Group, List<Map<StackKey, Choice>>> groups = new LinkedHashMap<>();
        for (var row : materials.values()) {
            ItemStack material = row.values().iterator().next().right();
            Group group = new Group(bucket(material), row.keySet());
            groups.computeIfAbsent(group, k -> new ArrayList<>()).add(row);
        }
        groups.forEach((group, rows) -> {
            var header = rows.stream().map(row -> row.values().iterator().next().right()).toList();
            var page = new AnvilPage(header, null, Kind.REPAIR, false);
            for (var tool : group.tools()) {
                var choices = rows.stream().map(row -> row.get(tool)).toList();
                page.entries.add(new Entry(List.of(icon(choices.get(0).recipe().getLeftInputs().get(0))), null, choices));
            }
            result.add(page);
        });
    }
}
