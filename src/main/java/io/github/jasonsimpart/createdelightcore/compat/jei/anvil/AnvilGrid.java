package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.widgets.ISlottedWidgetFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

record AnvilGrid(IRecipeCategory<?> original) implements IRecipeCategory<GridPage> {
    // This layout has no single pair of inputs. Never let the anvil transfer handler run on it.
    private static final RecipeType<GridPage> GRID =
            RecipeType.create("createdelightcore", "anvil_grid", GridPage.class);
    @Override public RecipeType<GridPage> getRecipeType() { return GRID; }
    @Override public Component getTitle() { return original.getTitle(); }
    @Override public IDrawable getIcon() { return original.getIcon(); }
    @Override public ResourceLocation getRegistryName(GridPage page) { return null; }
    @Override public int getWidth() { return 7 * 18 + 16; }
    @Override public int getHeight() { return 29 + 4 * 18; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GridPage page, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 5, 5).setSlotName("subject").setOutputSlotBackground()
                .addItemStacks(page.header());
        var subject = new Supplier<ItemStack>() {
            private IRecipeSlotView slot;
            @Override public ItemStack get() {
                return slot == null ? page.header().get(0) : slot.getDisplayedItemStack().orElse(page.header().get(0));
            }
        };
        ISlottedWidgetFactory<GridPage> grid = (extras, ignored, slots) -> {
            subject.slot = extras.getRecipeSlots().findSlotByName("subject").orElse(null);
            extras.addScrollGridWidget(slots, 7, 4).setPosition(0, 29);
        };
        for (int i = 0; i < page.size(); i++) {
            int index = i;
            builder.addSlotToWidget(RecipeIngredientRole.RENDER_ONLY, grid)
                    .setSlotName("entry." + index).addItemStacks(page.stacks(index))
                    .addRichTooltipCallback((slot, tooltip) -> {
                        if (!page.tooltip(index, slot.getDisplayedItemStack().orElse(ItemStack.EMPTY),
                                subject.get(), tooltip)) return;
                        tooltip.add(Component.translatable("key.mouse.left").append(" · ")
                                .append(Component.translatable("jei.tooltip.show.recipes")).withStyle(ChatFormatting.GRAY));
                        tooltip.add(Component.translatable("jei.createdelightcore.anvil.detail").withStyle(ChatFormatting.GRAY));
                    });
        }
    }

    static boolean detailClick(int button, boolean shift, boolean control, boolean alt) {
        return button == 0 && shift && !control && !alt;
    }

    @Override
    public void draw(GridPage page, IRecipeSlotsView slots, GuiGraphics graphics, double x, double y) {
        var font = Minecraft.getInstance().font;
        var title = page.title();
        float scale = Math.min(1f, (getWidth() - 31f) / Math.max(1, font.width(title)));
        graphics.pose().pushPose();
        graphics.pose().translate(30, 13 - font.lineHeight * scale / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, title, 0, 0, 0x00999C, false);
        graphics.pose().popPose();
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, GridPage page, IRecipeSlotsView slots,
            double x, double y) {
        if (x >= 29 && x < getWidth() && y >= 0 && y < 26) {
            page.describeTitle(tooltip);
        }
    }

}
