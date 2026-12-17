package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.github.jasonsimpart.createdelightcore.compat.jei.CDJEI;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneIndex.Card;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneIndex.Level;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneIndex.Source;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneSource.Kind;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.*;

final class ArcanePage extends ArcaneAnvilJeiRecipe implements GridPage {
    private static final String PREFIX = "jei.createdelightcore.arcane_anvil.";
    private final ArcaneIndex lookup;
    private final Card card;
    private final List<Cell> cells = new ArrayList<>();
    private final Map<Object, Cell> byKey = new LinkedHashMap<>();
    private List<ItemStack> header;
    private Cell hovered;
    private Level hoveredLevel;
    private ItemStack hoveredResult;

    private static final class Cell {
        final Object key;
        final Source source;
        final Map<Level, ArcaneAnvilJeiRecipe> steps = new LinkedHashMap<>();
        final List<Level> levels;

        Cell(Object key, Source source, List<Level> levels) {
            this.key = key;
            this.source = source;
            this.levels = levels;
        }
    }

    ArcanePage(ArcaneIndex lookup, Card card) {
        // Only the private grid category renders this page. It is never registered as a recipe.
        super((AbstractSpell) null);
        this.lookup = lookup;
        this.card = card;
    }

    void add(Object key, Source source, List<Level> levels) {
        Cell cell = byKey.computeIfAbsent(key, k -> {
            var created = new Cell(k, source, levels);
            cells.add(created);
            return created;
        });
        if (card.kind() == Kind.SCROLL) cell.steps.putIfAbsent(levels.get(0), source.recipe());
    }

    @Override
    public Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>> getRecipeItems() {
        return new Tuple<>(List.of(), List.of(), List.of());
    }

    @Override public int size() { return cells.size(); }

    @Override
    public List<ItemStack> header() {
        if (header == null) {
            if (card.subject() != null) header = List.of(new ItemStack(card.subject()));
            else if (card.kind() == Kind.RING) header = List.of(lookup.ringFocus.isEmpty()
                    ? new ItemStack(ItemRegistry.AFFINITY_RING.get()) : lookup.ringFocus);
            else header = lookup.scrollHeader();
        }
        return header;
    }

    @Override
    public Component title() {
        var title = Component.translatable(PREFIX + card.kind().name().toLowerCase(Locale.ROOT));
        if (card.subject() != null || card.kind() == Kind.IMBUE && lookup.scrollFocus != null)
            title.append(" · ").append(header().get(0).getHoverName());
        return title;
    }

    private Collection<Level> levels(int index) {
        Cell cell = cells.get(index);
        return card.kind() == Kind.SCROLL ? cell.steps.keySet() : cell.levels;
    }

    @Override
    public List<ItemStack> stacks(int index) {
        Cell cell = cells.get(index);
        if (cell.key instanceof Item item) return List.of(new ItemStack(item));
        return levels(index).stream().map(lookup::scroll).toList();
    }

    @Override
    public boolean tooltip(int index, ItemStack displayed, ItemStack subject, ITooltipBuilder tooltip) {
        Cell cell = cells.get(index);
        switch (card.kind()) {
            case SCROLL -> {
                tooltip.add(subject.getHoverName());
                for (var step : cell.steps.keySet()) {
                    tooltip.add(Component.literal("Lv. " + step.level() + " → Lv. " + (step.level() + 1))
                            .withStyle(ChatFormatting.AQUA));
                }
            }
            case ORB -> {
                if (hovered != cell) {
                    hoveredResult = cell.source.recipe().getRecipeItems().c().get(0);
                    hovered = cell;
                }
                if (!card.byTool()) {
                    // Iron's tooltip supplies the localized attribute name, sign and percentage.
                    var lines = subject.getTooltipLines(Minecraft.getInstance().player, TooltipFlag.NORMAL);
                    tooltip.addAll(lines);
                }
                result(tooltip, hoveredResult);
            }
            case IMBUE -> {
                tooltip.add(Component.translatable(PREFIX + "imbue_hint"));
                Level level = lookup.displayedScroll(card.byTool() ? displayed : subject);
                if (level == null) return false;
                tooltip.add(level.spell().getDisplayName(Minecraft.getInstance().player).copy().append(" · Lv. " + level.level()));
                if (hovered != cell || !level.equals(hoveredLevel)) {
                    hoveredResult = ArcaneIndex.imbue(cell.source.data().tool(), level);
                    hovered = cell;
                    hoveredLevel = level;
                }
                result(tooltip, hoveredResult);
            }
            case RING -> {
                tooltip.add(Component.translatable(PREFIX + "ring_hint"));
                result(tooltip, lookup.ring(cell.source.data().spell()));
            }
        }
        return true;
    }

    private static void result(ITooltipBuilder tooltip, ItemStack stack) {
        tooltip.add(Component.literal("→ ").append(stack.getHoverName()).withStyle(ChatFormatting.AQUA));
    }

    private List<ArcaneAnvilJeiRecipe> details(int index, ItemStack subject) {
        Cell cell = cells.get(index);
        var data = cell.source.data();
        return switch (card.kind()) {
            case SCROLL -> cell.steps.size() == 1 ? List.of(cell.source.recipe())
                    : List.of(new Selection(data.spell(), data.level(), cell.steps.values()));
            case ORB -> List.of(cell.source.recipe());
            case IMBUE -> {
                List<Level> levels = cell.levels;
                if (levels.isEmpty()) {
                    var selected = lookup.displayedScroll(subject);
                    if (selected == null) yield List.of();
                    levels = List.of(selected);
                }
                yield List.of(new Selection(data.tool(), levels.stream().map(lookup::scroll).toList(),
                        levels.stream().map(level -> ArcaneIndex.imbue(data.tool(), level)).toList()));
            }
            case RING -> List.of(new Selection(data.spell(), lookup.ringInputs(),
                    cell.levels.stream().map(lookup::scroll).toList(), lookup.ring(data.spell())));
        };
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean open(int index, ItemStack displayed, ItemStack subject, IRecipeCategory<?> original) {
        var recipes = details(index, subject);
        if (recipes.isEmpty()) return false;
        CDJEI.jeiRuntime.getRecipesGui().showRecipes((IRecipeCategory<ArcaneAnvilJeiRecipe>) original, recipes, List.of());
        return true;
    }

    /** Use the original category's slots and transfer handler, limited to the selected alternatives. */
    private static final class Selection extends ArcaneAnvilJeiRecipe {
        private final Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>> items;

        Selection(AbstractSpell spell, int level, Collection<ArcaneAnvilJeiRecipe> stages) {
            super(spell, level);
            // Iron links equal-length slots. Keep each original input/ink/output triple aligned.
            List<ItemStack> inputs = new ArrayList<>(), inks = new ArrayList<>(), outputs = new ArrayList<>();
            for (var stage : stages) {
                var tuple = stage.getRecipeItems();
                inputs.add(tuple.a().get(0));
                inks.add(tuple.b().get(0));
                outputs.add(tuple.c().get(0));
            }
            items = new Tuple<>(inputs, inks, outputs);
        }

        Selection(Item tool, List<ItemStack> scrolls, List<ItemStack> outputs) {
            super(tool, (AbstractSpell) null);
            items = new Tuple<>(List.of(new ItemStack(tool)), scrolls, outputs);
        }

        Selection(AbstractSpell target, List<ItemStack> rings, List<ItemStack> scrolls, ItemStack result) {
            super(target);
            items = new Tuple<>(rings, scrolls, List.of(result));
        }

        @Override public Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>> getRecipeItems() { return items; }
    }
}
