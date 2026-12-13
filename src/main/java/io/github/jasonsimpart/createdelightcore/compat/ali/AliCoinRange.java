package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.yanny.aci.api.RangeValue;
import com.yanny.ali.plugin.common.nodes.ItemNode;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliCoinTooltip.Column;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins.Denomination;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.math.BigDecimal;
import java.util.List;

/** A fixed fractional price or an interval. Only the overlay draws the amount, never the stack or ALI. */
public final class AliCoinRange extends ItemNode implements IDrawable {
    private static final int SIZE = 16;
    private final String label;
    private final List<Column> breakdown;

    private AliCoinRange(ItemNode source, Denomination unit, String label, List<Column> breakdown) {
        super(source.getChance(), new RangeValue(1), new ItemStack(unit.coin()), source.getTooltip(),
                source.getFunctions(), source.getConditions());
        this.label = label;
        this.breakdown = breakdown;
    }

    // Already split offers (including sampled trades) can arrive in either order.
    record Payment(ItemStack currency, RangeValue count) {
        @Nullable
        Payment combine(TradeCoins coins, ItemStack second, RangeValue other) {
            if (currency.isEmpty() || second.isEmpty() || currency.hasTag() || second.hasTag()
                    || !valid(count.min()) || !valid(count.max()) || !valid(other.min()) || !valid(other.max())) {
                return null;
            }
            if (currency.is(second.getItem())) {
                return coins.isCoin(currency) ? sum(currency, count, other, 1) : null;
            }
            for (Denomination unit : coins.denominations(currency, Integer.MAX_VALUE)) {
                if (second.is(unit.coin())) {
                    return sum(currency, count, other, unit.value());
                }
            }
            for (Denomination unit : coins.denominations(second, Integer.MAX_VALUE)) {
                if (currency.is(unit.coin())) {
                    return sum(second, other, count, unit.value());
                }
            }
            return null;
        }

        @Nullable
        private static Payment sum(ItemStack base, RangeValue low, RangeValue high, int factor) {
            long min = Math.round(low.min()) + (long) Math.round(high.min()) * factor;
            long max = Math.round(low.max()) + (long) Math.round(high.max()) * factor;
            // ALI serializes counts as floats. Never erase a second cost if the sum would lose precision.
            if (max >= Integer.MAX_VALUE || (long) (float) min != min || (long) (float) max != max) {
                return null;
            }
            return new Payment(base.copyWithCount(1), new RangeValue(min, max));
        }
    }

    @Nullable
    static ItemNode promote(ItemNode node, TradeCoins coins) {
        RangeValue range = node.getCount();
        if (range.isUnknown() || !valid(range.min()) || !valid(range.max()) || range.max() < 2) {
            return null;
        }
        // Other ALI providers can supply fractional estimates. Match RangeValue.toIntString for those.
        int min = Math.round(range.min());
        int max = Math.round(range.max());
        List<Denomination> units = coins.denominations(node.getModifiedItem().left().orElseThrow(), max);
        for (int i = units.size() - 1; i > 0; i--) {
            Denomination unit = units.get(i);
            if (min == max && min % unit.value() == 0) {
                int count = min / unit.value();
                return new ItemNode(node.getChance(), new RangeValue(count), new ItemStack(unit.coin(), count),
                        node.getTooltip(), node.getFunctions(), node.getConditions());
            }
            BigDecimal divisor = BigDecimal.valueOf(unit.value());
            try {
                String label = BigDecimal.valueOf(min).divide(divisor).toPlainString();
                if (min != max) {
                    label += "-" + BigDecimal.valueOf(max).divide(divisor).toPlainString();
                }
                return new AliCoinRange(node, unit, label, AliCoinTooltip.split(units, min, max));
            } catch (ArithmeticException repeatingDecimal) {
                // A custom exchange rate may not have a finite decimal. Try the next smaller unit.
            }
        }
        return null;
    }

    private static boolean valid(float amount) {
        return amount >= 0 && amount < Integer.MAX_VALUE;
    }

    static Component choicePrice(@Nullable TradeCoins coins, ItemStack currency, float min, float max) {
        if (coins != null && valid(min) && valid(max)) {
            int low = Math.round(min);
            int high = Math.round(max);
            List<Denomination> units = coins.denominations(currency, high);
            if (units.size() > 1) {
                List<Column> columns = AliCoinTooltip.split(units, low, high);
                MutableComponent price = amount(columns, true);
                return low == high ? price : price.append(" – ").append(amount(columns, false));
            }
        }
        return Component.literal(new RangeValue(min, max).toIntString() + " × ").append(currency.getHoverName());
    }

    private static MutableComponent amount(List<Column> columns, boolean minimum) {
        MutableComponent text = Component.empty();
        boolean first = true;
        for (Column column : columns) {
            int count = minimum ? column.min() : column.max();
            if (count == 0) {
                continue;
            }
            if (!first) {
                text.append(" + ");
            }
            text.append(count + " × ").append(column.icon().getHoverName());
            first = false;
        }
        return first ? Component.literal("0") : text;
    }

    public void decorate(IRecipeSlotBuilder builder, IDrawable background) {
        builder.setOverlay(this, 0, 0);
        AliCoinTooltip price = new AliCoinTooltip(background, breakdown);
        builder.addRichTooltipCallback((view, tooltip) -> tooltip.add(price));
    }

    String label() {
        return label;
    }

    @Override
    public int getWidth() {
        return SIZE;
    }

    @Override
    public int getHeight() {
        return SIZE;
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y) {
        var font = Minecraft.getInstance().font;
        int width = font.width(label);
        float scale = Math.min(0.5F, (float) SIZE / Math.max(1, width));
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x + SIZE, y + SIZE - font.lineHeight * scale, 0);
            pose.scale(scale, scale, 1);
            graphics.drawString(font, label, -width, 0, 0xFFFFFF, true);
        } finally {
            pose.popPose();
        }
    }
}
