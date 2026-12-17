package io.github.jasonsimpart.createdelightcore.compat.ali;

import io.github.jasonsimpart.createdelightcore.util.TradeCoins.Denomination;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Each price uses consecutive coin slots centred within the wider of the two rows. */
public final class AliCoinTooltip implements TooltipComponent, ClientTooltipComponent {
    private static final Component MIN = Component.translatable("createdelightcore.trade.price_min");
    private static final Component MAX = Component.translatable("createdelightcore.trade.price_max");
    private static final int SLOT = 18;
    private static final int GAP = 2;
    private static final int STEP = SLOT + GAP;
    private static final int LABEL_GAP = 5;
    private static final int BORDER = TooltipRenderUtil.PADDING_RIGHT + 1;
    private static final int ROWS_HEIGHT = SLOT * 2 + GAP;

    record Column(ItemStack icon, int min, int max) {
    }

    private final IDrawable slot;
    private final List<Column> columns;
    private final boolean fixed;
    private final int coinsWidth;
    private final int minOffset;
    private final int maxOffset;

    AliCoinTooltip(IDrawable slot, List<Column> columns) {
        this.slot = slot;
        this.columns = columns;
        boolean samePrice = true;
        int minSlots = 0;
        int maxSlots = 0;
        for (Column column : columns) {
            samePrice &= column.min() == column.max();
            if (column.min() != 0) {
                minSlots++;
            }
            if (column.max() != 0) {
                maxSlots++;
            }
        }
        fixed = samePrice;
        int slots = Math.max(minSlots, maxSlots);
        coinsWidth = Math.max(0, slots * STEP - GAP);
        minOffset = (slots - minSlots) * STEP / 2;
        maxOffset = (slots - maxSlots) * STEP / 2;
    }

    static List<Column> split(List<Denomination> units, int min, int max) {
        List<Column> result = new ArrayList<>();
        for (int i = units.size() - 1; i >= 0; i--) {
            Denomination unit = units.get(i);
            int low = min / unit.value();
            int high = max / unit.value();
            if (low != 0 || high != 0) {
                result.add(new Column(new ItemStack(unit.coin()), low, high));
            }
            min %= unit.value();
            max %= unit.value();
        }
        return List.copyOf(result);
    }

    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(AliCoinTooltip.class, Function.identity());
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, AliCoinTooltip::isolatePrice);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, AliCoinTooltip::keepOnScreen);
    }

    static void isolatePrice(RenderTooltipEvent.GatherComponents event) {
        // JEI adds the mod name and item image after rich callbacks. The latter can restore a full item header.
        var elements = event.getTooltipElements();
        for (int i = elements.size() - 1; i >= 0; i--) {
            var line = elements.get(i);
            if (line.right().orElse(null) instanceof AliCoinTooltip) {
                elements.clear();
                elements.add(line);
                return;
            }
        }
    }

    static void keepOnScreen(RenderTooltipEvent.Pre event) {
        var components = event.getComponents();
        if (components.size() != 1 || !(components.get(0) instanceof AliCoinTooltip price)
                || event.getTooltipPositioner() != DefaultTooltipPositioner.INSTANCE) {
            return;
        }
        // Keep the outer stroke on screen. Let vanilla flip to the left when the content itself overflows.
        int offset = TooltipRenderUtil.MOUSE_OFFSET;
        int space = event.getScreenWidth() - event.getX() - offset - price.getWidth(event.getFont());
        if (space >= 0 && space < BORDER) {
            event.setX(event.getX() + space - BORDER);
        }
        int top = Math.max(BORDER, Math.min(event.getY() - offset, event.getScreenHeight() - price.contentHeight() - BORDER));
        event.setY(top + offset);
    }

    List<Column> columns() {
        return columns;
    }

    private static int labelWidth(Font font) {
        return Math.max(font.width(MIN), font.width(MAX)) + LABEL_GAP;
    }

    @Override
    public int getWidth(Font font) {
        return fixed ? coinsWidth : labelWidth(font) + coinsWidth;
    }

    @Override
    public int getHeight() {
        // GuiGraphics subtracts two pixels when a tooltip contains a single component.
        return contentHeight() + 2;
    }

    private int contentHeight() {
        return fixed ? SLOT : ROWS_HEIGHT;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        if (fixed) {
            for (Column column : columns) {
                drawCoin(graphics, font, x, y, column.icon(), column.min());
                x += STEP;
            }
            return;
        }
        int bottom = y + STEP;
        int baseline = (SLOT - font.lineHeight) / 2;
        graphics.drawString(font, MIN, x, y + baseline, 0xFFFFFF, true);
        graphics.drawString(font, MAX, x, bottom + baseline, 0xFFFFFF, true);
        int left = x + labelWidth(font);
        int minX = left + minOffset;
        int maxX = left + maxOffset;
        for (Column column : columns) {
            if (column.min() != 0) {
                drawCoin(graphics, font, minX, y, column.icon(), column.min());
                minX += STEP;
            }
            if (column.max() != 0) {
                drawCoin(graphics, font, maxX, bottom, column.icon(), column.max());
                maxX += STEP;
            }
        }
    }

    private void drawCoin(GuiGraphics graphics, Font font, int x, int y, ItemStack icon, int count) {
        slot.draw(graphics, x, y);
        graphics.renderItem(icon, x + 1, y + 1);
        graphics.renderItemDecorations(font, icon, x + 1, y + 1, Integer.toString(count));
    }
}
