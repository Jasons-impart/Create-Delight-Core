package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneSource.Data;
import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneSource.Kind;
import io.redspace.ironsspellbooks.api.item.UpgradeData;
import io.redspace.ironsspellbooks.api.item.curios.AffinityData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.InkItem;
import io.redspace.ironsspellbooks.item.UpgradeOrbTypeData;
import io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** All caches belong to one JEI lookup. Never expand Iron's equipment x spell product here. */
public final class ArcaneIndex {
    record Level(AbstractSpell spell, int level) {}
    record Source(ArcaneAnvilJeiRecipe recipe, Data data) {}
    record Card(Kind kind, Item subject, boolean byTool) {}

    private final Map<Card, ArcanePage> pages = new LinkedHashMap<>();
    private final Map<Level, ItemStack> scrolls = new HashMap<>();
    private final Map<AbstractSpell, ItemStack> rings = new HashMap<>();
    private List<ItemStack> ringInputs;
    private Map<AbstractSpell, List<Level>> spells;
    private final ItemStack input;
    private final ItemStack output;
    private final AffinityData targetRing;
    private final UpgradeData targetUpgrade;
    private final Level targetSpell;
    final Level scrollFocus;
    final ItemStack ringFocus;

    private ArcaneIndex(ItemStack input, ItemStack output, Level scrollFocus, ItemStack ringFocus) {
        this.input = input;
        this.output = output;
        this.scrollFocus = scrollFocus;
        this.ringFocus = ringFocus;
        targetRing = output.hasTag() && AffinityData.hasAffinityData(output)
                ? AffinityData.getAffinityData(output) : null;
        targetUpgrade = output.hasTag() && UpgradeData.hasUpgradeData(output)
                ? UpgradeData.getUpgradeData(output) : null;
        targetSpell = scrollFocus == null ? spellOn(output) : null;
    }

    private static ItemStack focus(IFocusGroup group, RecipeIngredientRole role) {
        return group.getItemStackFocuses(role).map(f -> f.getTypedValue().getIngredient())
                .findFirst().orElse(ItemStack.EMPTY);
    }

    private static Level spellOn(ItemStack stack) {
        if (!ISpellContainer.isSpellContainer(stack)) return null;
        var container = ISpellContainer.get(stack);
        if (container == null || container.isEmpty()) return null;
        var data = container.getSpellAtIndex(0);
        return data == null || data.getSpell() == null || data.getLevel() < 1 ? null : new Level(data.getSpell(), data.getLevel());
    }

    public static List<?> group(List<?> recipes, IFocusGroup focuses) {
        var input = focus(focuses, RecipeIngredientRole.INPUT);
        var output = focus(focuses, RecipeIngredientRole.OUTPUT);
        var scroll = input.is(ItemRegistry.SCROLL.get()) ? spellOn(input)
                : output.is(ItemRegistry.SCROLL.get()) ? spellOn(output) : null;
        var ring = input.is(ItemRegistry.AFFINITY_RING.get()) ? input : ItemStack.EMPTY;
        return new ArcaneIndex(input, output, scroll, ring).collect(recipes);
    }

    private List<?> collect(List<?> recipes) {
        List<Object> special = new ArrayList<>();
        for (Object value : recipes) {
            // Preserve third-party subclasses, which can supply different getRecipeItems implementations.
            if (value.getClass() != ArcaneAnvilJeiRecipe.class || !(value instanceof ArcaneSource source)
                    || source.createdelightcore$arcaneData() == null) {
                special.add(value);
                continue;
            }
            var recipe = (ArcaneAnvilJeiRecipe) value;
            var data = source.createdelightcore$arcaneData();
            var row = new Source(recipe, data);
            switch (data.kind()) {
                case SCROLL -> addScroll(row, InkItem.getInkForRarity(data.spell().getRarity(data.level() + 1)));
                case ORB -> addOrb(row);
                case IMBUE -> addImbue(row);
                case RING -> addRing(row);
            }
        }
        List<Object> result = new ArrayList<>(pages.values());
        result.addAll(special);
        return List.copyOf(result);
    }

    private ArcanePage page(Kind kind, Item subject, boolean byTool) {
        return pages.computeIfAbsent(new Card(kind, subject, byTool), c -> new ArcanePage(this, c));
    }

    private void addScroll(Source row, Item ink) {
        var data = row.data();
        if (scrollFocus != null && (data.spell() != scrollFocus.spell()
                || data.level() + (output.isEmpty() ? 0 : 1) != scrollFocus.level())) return;
        page(Kind.SCROLL, ink, false).add(data.spell(), row, List.of(new Level(data.spell(), data.level())));
    }

    private boolean byTool(Item tool) {
        return input.is(tool) || output.is(tool);
    }

    private void addOrb(Source row) {
        var data = row.data();
        if (targetUpgrade != null) {
            var stack = new ItemStack(data.orb());
            if (!UpgradeOrbTypeData.has(stack)) return;
            var orb = UpgradeOrbTypeData.get(stack);
            if (orb == null || targetUpgrade.upgrades().keySet().stream().noneMatch(h -> h.is(orb.type()))) return;
        } else if (targetSpell != null) return;
        boolean reverse = byTool(data.tool());
        page(Kind.ORB, reverse ? data.tool() : data.orb(), reverse)
                .add(reverse ? data.orb() : data.tool(), row, List.of());
    }

    private Map<AbstractSpell, List<Level>> spells() {
        if (spells == null) {
            spells = new LinkedHashMap<>();
            for (var spell : SpellRegistry.getEnabledSpells()) {
                var levels = new ArrayList<Level>();
                for (int i = spell.getMinLevel(); i <= spell.getMaxLevel(); i++) levels.add(new Level(spell, i));
                if (!levels.isEmpty()) spells.put(spell, List.copyOf(levels));
            }
        }
        return spells;
    }

    private void addImbue(Source row) {
        var tool = row.data().tool();
        if (scrollFocus != null && !spells().getOrDefault(scrollFocus.spell(), List.of()).contains(scrollFocus)) return;
        if (byTool(tool)) {
            if (targetSpell != null) {
                if (spells().getOrDefault(targetSpell.spell(), List.of()).contains(targetSpell))
                    page(Kind.IMBUE, tool, true).add(targetSpell.spell(), row, List.of(targetSpell));
            } else if (targetUpgrade == null) {
                spells().forEach((spell, levels) -> page(Kind.IMBUE, tool, true).add(spell, row, levels));
            }
        } else {
            page(Kind.IMBUE, null, false).add(tool, row, scrollFocus == null ? List.of() : List.of(scrollFocus));
        }
    }

    private void addRing(Source row) {
        var spell = row.data().spell();
        if (scrollFocus != null && scrollFocus.spell() != spell) return;
        if (targetRing != null && !targetRing.hasBonusFor(spell)) return;
        List<Level> levels = spells().get(spell);
        if (levels == null || scrollFocus != null && !levels.contains(scrollFocus)) return;
        page(Kind.RING, null, false).add(spell, row, scrollFocus == null ? levels : List.of(scrollFocus));
    }

    ItemStack scroll(Level level) {
        return scrolls.computeIfAbsent(level, key -> imbue(ItemRegistry.SCROLL.get(), key));
    }

    static ItemStack imbue(Item item, Level level) {
        ItemStack stack = new ItemStack(item);
        ISpellContainer.createScrollContainer(level.spell(), level.level(), stack);
        return stack;
    }

    List<ItemStack> scrollHeader() {
        if (scrollFocus != null) return List.of(scroll(scrollFocus));
        return spells().values().stream().flatMap(List::stream).map(this::scroll).toList();
    }

    Level displayedScroll(ItemStack stack) {
        return scrollFocus != null ? scrollFocus : spellOn(stack);
    }

    ItemStack ring(AbstractSpell spell) {
        return rings.computeIfAbsent(spell, target -> {
            var result = new ItemStack(ItemRegistry.AFFINITY_RING.get());
            AffinityData.set(result, new AffinityData(target));
            return result;
        });
    }

    List<ItemStack> ringInputs() {
        if (ringInputs == null) {
            ringInputs = ringFocus.isEmpty() ? spells().keySet().stream().map(this::ring).toList() : List.of(ringFocus);
        }
        return ringInputs;
    }
}
