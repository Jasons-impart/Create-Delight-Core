package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.github.jasonsimpart.createdelightcore.compat.jei.CDJEI;
import io.github.jasonsimpart.createdelightcore.mixin.jei.RecipeGuiLayoutsAccessor;
import io.github.jasonsimpart.createdelightcore.mixin.jei.RecipesGuiAccessor;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

public final class AnvilClicks {
    private AnvilClicks() {}

    // JEI processes ordinary ingredient clicks before the screen's own widget handlers.
    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, AnvilClicks::onClick);
    }

    private static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof RecipesGuiAccessor gui) || CDJEI.jeiRuntime == null
                || !AnvilGrid.detailClick(event.getButton(), Screen.hasShiftDown(), Screen.hasControlDown(), Screen.hasAltDown())) return;
        var layouts = (RecipeGuiLayoutsAccessor) gui.createdelightcore$getLayouts();
        for (var visible : layouts.createdelightcore$getVisibleLayouts()) {
            var layout = visible.recipeLayout();
            if (!(layout.getRecipe() instanceof GridPage page)
                    || !(layout.getRecipeCategory() instanceof AnvilGrid grid)) continue;
            var hit = layout.getSlotUnderMouse(event.getMouseX(), event.getMouseY());
            if (hit.isEmpty()) continue;
            var slot = hit.get().slot();
            var name = slot.getSlotName().orElse("");
            if (!name.startsWith("entry.")) continue;
            int index = Integer.parseInt(name.substring("entry.".length()));
            ItemStack displayed = slot.getDisplayedItemStack().orElse(ItemStack.EMPTY);
            ItemStack subject = layout.getRecipeSlotsView().findSlotByName("subject")
                    .flatMap(IRecipeSlotView::getDisplayedItemStack).orElse(page.header().get(0));
            if (page.open(index, displayed, subject, grid.original())) event.setCanceled(true);
            return;
        }
    }
}
