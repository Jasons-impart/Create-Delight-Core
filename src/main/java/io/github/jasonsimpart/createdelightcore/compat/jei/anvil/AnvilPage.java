package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.github.jasonsimpart.createdelightcore.compat.jei.CDJEI;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.*;

/** GUI-only snapshot of the recipes already filtered by JEI. */
public final class AnvilPage implements IJeiAnvilRecipe, GridPage {
    enum Kind { ENCHANT, REPAIR, SELF, TOME }
    enum Family { PLANKS, STONE, OTHER }
    private record Book(Enchantment enchantment, int level) {}
    private record Key(Kind kind, Object subject) {}
    record StackKey(Object item, CompoundTag tag, int count) {
        StackKey(ItemStack stack) { this(stack.getItem(), stack.getTag(), stack.getCount()); }
    }

    // Each rotating material retains its source, including alternatives registered separately.
    record Choice(ItemStack right, IJeiAnvilRecipe recipe) {}
    record Entry(List<ItemStack> stacks, Enchantment enchantment, List<Choice> choices) {
        Choice resolve(ItemStack displayed) {
            for (Choice choice : choices) {
                if (choice.right() == displayed || ItemStack.matches(choice.right(), displayed)) return choice;
            }
            return choices.get(0);
        }
    }

    private final List<ItemStack> header;
    private final Enchantment enchantment;
    private final Kind kind;
    private final boolean byTool;
    final List<Entry> entries = new ArrayList<>();

    private boolean hasDetail(Entry entry) {
        if (kind == Kind.TOME || kind == Kind.SELF) return false;
        Choice choice = entry.choices().get(0);
        return kind != Kind.REPAIR || !choice.right().is(choice.recipe().getLeftInputs().get(0).getItem());
    }

    AnvilPage(List<ItemStack> header, Enchantment enchantment, Kind kind, boolean byTool) {
        this.header = header;
        this.enchantment = enchantment;
        this.kind = kind;
        this.byTool = byTool;
    }

    static List<Choice> choices(List<ItemStack> right, IJeiAnvilRecipe recipe) {
        return right.stream().map(s -> new Choice(s, recipe)).toList();
    }

    public static List<IJeiAnvilRecipe> group(List<IJeiAnvilRecipe> recipes, IFocusGroup focuses) {
        var inputs = focuses.getItemStackFocuses(RecipeIngredientRole.INPUT)
                .map(f -> f.getTypedValue().getIngredient()).toList();
        var outputs = focuses.getItemStackFocuses(RecipeIngredientRole.OUTPUT)
                .map(f -> f.getTypedValue().getIngredient()).toList();
        return group(recipes, inputs, outputs);
    }

    static Family family(ItemStack stack) {
        if (stack.is(ItemTags.PLANKS)) return Family.PLANKS;
        if (stack.is(ItemTags.STONE_TOOL_MATERIALS)) return Family.STONE;
        return Family.OTHER;
    }

    private static boolean isTome(ItemStack stack) {
        return TOME_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    private static final ResourceLocation TOME_ID = ResourceLocation.tryParse("quark:ancient_tome");

    private static List<IJeiAnvilRecipe> group(List<IJeiAnvilRecipe> recipes, List<ItemStack> inputs,
            List<ItemStack> outputs) {
        Map<Key, AnvilPage> pages = new LinkedHashMap<>();
        List<IJeiAnvilRecipe> special = new ArrayList<>();
        RepairIndex repairs = new RepairIndex();
        Map<ItemStack, Book> books = new IdentityHashMap<>();
        List<Book> selected = inputs.stream().filter(s -> s.is(Items.ENCHANTED_BOOK))
                .map(AnvilPage::book).filter(Objects::nonNull).toList();
        List<Book> selectedTomes = inputs.stream().filter(AnvilPage::isTome)
                .map(AnvilPage::book).filter(Objects::nonNull).toList();
        AnvilPage upgrades = null;
        Set<Book> seenUpgrades = new HashSet<>();
        List<Book> results = outputs.stream().filter(s -> s.is(Items.ENCHANTED_BOOK))
                .map(AnvilPage::book).filter(Objects::nonNull).toList();
        for (IJeiAnvilRecipe recipe : recipes) {
            ResourceLocation id = recipe.getUid();
            var left = recipe.getLeftInputs();
            var right = recipe.getRightInputs();
            if (left.size() != 1 || right.isEmpty()) {
                special.add(recipe);
                continue;
            }
            ItemStack tool = left.get(0);
            boolean byTool = !outputs.isEmpty() || !inputs.isEmpty() && inputs.stream().anyMatch(s -> s.is(tool.getItem()));
            if (id != null && id.getNamespace().equals("minecraft") && id.getPath().startsWith("enchantment.")) {
                Book first = books.computeIfAbsent(right.get(0), AnvilPage::book);
                if (first == null) {
                    special.add(recipe);
                    continue;
                }
                Enchantment enchantment = first.enchantment();
                if (byTool) {
                    pages.computeIfAbsent(new Key(Kind.ENCHANT, id), k -> new AnvilPage(left, null, Kind.ENCHANT, true))
                            .entries.add(new Entry(right, enchantment, choices(right, recipe)));
                } else {
                    List<ItemStack> levels = selected.isEmpty() ? right : right.stream()
                            .filter(s -> selected.contains(books.computeIfAbsent(s, AnvilPage::book))).toList();
                    if (levels.isEmpty()) continue;
                    pages.computeIfAbsent(new Key(Kind.ENCHANT, enchantment),
                                    k -> new AnvilPage(levels, enchantment, Kind.ENCHANT, false))
                            .entries.add(new Entry(left, null, choices(levels, recipe)));
                }
            } else if ((id != null && id.getPath().startsWith("self_repair."))
                    || (id == null && right.size() == 1 && right.get(0).is(tool.getItem())
                    && right.get(0).isDamaged() && sameAfterRepair(right.get(0), tool) && isRepair(recipe, tool))) {
                repairs.addSelf(recipe, byTool);
            } else if ((id != null && id.getPath().startsWith("materials_repair."))
                    || (id == null && right.size() == 1 && !right.get(0).is(tool.getItem()) && isRepair(recipe, tool))) {
                repairs.addMaterials(recipe, byTool, inputs);
            } else if (right.size() == 1 && isTome(right.get(0)) && isUpgrade(recipe)) {
                Book from = book(tool);
                if (!selected.isEmpty() && !selected.contains(from)) continue;
                if (!selectedTomes.isEmpty() && !selectedTomes.contains(book(right.get(0)))) continue;
                if (!results.isEmpty() && !results.contains(book(recipe.getOutputs().get(0)))) continue;
                if (!seenUpgrades.add(from)) continue;
                if (upgrades == null) upgrades = new AnvilPage(right, null, Kind.TOME, false);
                upgrades.entries.add(new Entry(right, from.enchantment(), choices(right, recipe)));
            } else {
                special.add(recipe);
            }
        }
        List<IJeiAnvilRecipe> result = new ArrayList<>();
        if (upgrades != null) result.add(upgrades);
        result.addAll(pages.values());
        repairs.appendTo(result);
        result.addAll(special);
        return List.copyOf(result);
    }

    private static Book book(ItemStack stack) {
        var values = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(stack));
        if (values.size() != 1) return null;
        var entry = values.entrySet().iterator().next();
        return new Book(entry.getKey(), entry.getValue());
    }

    private static boolean isUpgrade(IJeiAnvilRecipe recipe) {
        ItemStack input = recipe.getLeftInputs().get(0);
        if (!input.is(Items.ENCHANTED_BOOK) || recipe.getOutputs().size() != 1) return false;
        ItemStack output = recipe.getOutputs().get(0);
        Book from = book(input);
        // Apotheosis can transform getMaxLevel calls in Quark independently.
        // The registered book and tome carry the actual levels for this operation.
        Book tome = book(recipe.getRightInputs().get(0));
        return output.is(Items.ENCHANTED_BOOK) && from != null && tome != null
                && from.enchantment() == tome.enchantment()
                && new Book(from.enchantment(), from.level() + 1).equals(book(output));
    }

    private static boolean isRepair(IJeiAnvilRecipe recipe, ItemStack tool) {
        if (!tool.isDamaged() || recipe.getOutputs().size() != 1) return false;
        ItemStack output = recipe.getOutputs().get(0);
        if (!output.is(tool.getItem()) || output.getDamageValue() >= tool.getDamageValue()) return false;
        return sameAfterRepair(tool, output);
    }

    private static boolean sameAfterRepair(ItemStack tool, ItemStack output) {
        ItemStack repaired = tool.copy();
        repaired.setDamageValue(output.getDamageValue());
        return ItemStack.matches(repaired, output);
    }

    @Override public List<ItemStack> getLeftInputs() { return List.of(); }
    @Override public List<ItemStack> getRightInputs() { return List.of(); }
    @Override public List<ItemStack> getOutputs() { return List.of(); }
    @Override public ResourceLocation getUid() { return null; }

    @Override public List<ItemStack> header() { return header; }
    @Override public int size() { return entries.size(); }
    @Override public List<ItemStack> stacks(int index) { return entries.get(index).stacks(); }
    @Override public Component title() { return title(this); }

    @Override public void describeTitle(ITooltipBuilder tooltip) {
        if (!describe(tooltip, enchantment)) tooltip.add(title());
    }

    @Override
    public boolean tooltip(int index, ItemStack displayed, ItemStack subject, ITooltipBuilder tooltip) {
        Entry entry = entries.get(index);
        describe(tooltip, entry.enchantment());
        if (kind == Kind.ENCHANT || kind == Kind.TOME) {
            preview(tooltip, this, entry, entry.resolve(byTool ? displayed : subject));
        }
        return hasDetail(entry);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean open(int index, ItemStack displayed, ItemStack subject, IRecipeCategory<?> original) {
        Entry entry = entries.get(index);
        if (!hasDetail(entry)) return false;
        Choice choice = entry.resolve(byTool ? displayed : subject);
        var focus = CDJEI.jeiRuntime.getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, choice.right());
        CDJEI.jeiRuntime.getRecipesGui().showRecipes((IRecipeCategory<IJeiAnvilRecipe>) original,
                List.of(choice.recipe()), List.of(focus));
        return true;
    }

    // Only materialize the hovered result. JEI generates these stacks lazily.
    private static void preview(ITooltipBuilder tooltip, AnvilPage page, AnvilPage.Entry entry, AnvilPage.Choice choice) {
        var recipe = choice.recipe();
        var right = choice.right();
        var outputs = recipe.getOutputs();
        if (outputs.isEmpty()) return;
        int index = recipe.getRightInputs().indexOf(right);
        ItemStack result = outputs.get(index >= 0 && index < outputs.size() ? index : 0);
        if (page.kind == AnvilPage.Kind.TOME) {
            var enchantment = entry.enchantment();
            ItemStack input = recipe.getLeftInputs().get(0);
            tooltip.add(Component.literal("+ ").append(input.getHoverName()));
            tooltip.add(enchantment.getFullname(AnvilPage.book(input).level()).copy().append(" → ")
                    .append(enchantment.getFullname(AnvilPage.book(result).level())));
            return;
        }
        tooltip.add(Component.literal("→ ").append(result.getHoverName()).withStyle(ChatFormatting.AQUA));
        if (page.enchantment != null) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(page.enchantment, result);
            if (level > 0) tooltip.add(page.enchantment.getFullname(level));
        }
    }

    private static Component title(AnvilPage page) {
        if (page.enchantment != null) return Component.translatable(page.enchantment.getDescriptionId());
        if (page.kind == AnvilPage.Kind.SELF) return Component.translatable("jei.createdelightcore.anvil.self");
        if (page.kind == AnvilPage.Kind.TOME) return Component.translatable("jei.createdelightcore.anvil.tome");
        Component item = page.header.get(0).getHoverName();
        if (page.kind != AnvilPage.Kind.REPAIR) return item;
        if (page.header.size() > 1) {
            item = Component.translatable(AnvilPage.family(page.header.get(0)) == AnvilPage.Family.PLANKS
                    ? "jei.createdelightcore.anvil.planks" : "jei.createdelightcore.anvil.stone");
        }
        return Component.translatable("jei.createdelightcore.anvil.repair").append(" · ").append(item);
    }

    private static boolean describe(ITooltipBuilder tooltip, Enchantment enchantment) {
        if (enchantment == null) return false;
        for (String suffix : List.of(".desc", ".description")) {
            String key = enchantment.getDescriptionId() + suffix;
            if (I18n.exists(key)) {
                tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
                return true;
            }
        }
        return false;
    }
}
