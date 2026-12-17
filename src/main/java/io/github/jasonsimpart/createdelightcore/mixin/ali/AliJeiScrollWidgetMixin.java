package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.yanny.aci.api.Rect;
import com.yanny.ali.compatibility.common.AbstractScrollWidget;
import com.yanny.ali.jei.compatibility.jei.JeiLootSlotWidget;
import com.yanny.ali.jei.compatibility.jei.JeiScrollWidget;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = JeiScrollWidget.class, remap = false)
public abstract class AliJeiScrollWidgetMixin extends AbstractScrollWidget {
    private AliJeiScrollWidgetMixin(Rect rect, int height) {
        super(rect, height);
    }

    // ALI scissors the entire page, but still dispatches item rendering for every off-screen slot.
    @Redirect(method = "renderWidgets", at = @At(value = "INVOKE",
            target = "Lmezz/jei/api/gui/widgets/IRecipeWidget;drawWidget(Lnet/minecraft/client/gui/GuiGraphics;DD)V"),
            require = 1, allow = 1)
    private void createdelightcore$drawVisibleSlot(IRecipeWidget widget, GuiGraphics graphics, double mouseX, double mouseY) {
        if (widget instanceof JeiLootSlotWidget slot) {
            float y = slot.getPosition().y() - getScrollAmount();
            if (y + 18 <= rect.y() || y >= rect.y() + rect.height()) {
                return;
            }
        }
        widget.drawWidget(graphics, mouseX, mouseY);
    }
}
