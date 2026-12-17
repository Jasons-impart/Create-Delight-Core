package io.github.jasonsimpart.createdelightcore.compat.ali;

import com.mojang.datafixers.util.Either;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RenderTooltipEvent;

import java.util.ArrayList;
import java.util.List;

final class AliCoinTooltipTest {
    static final IDrawable SLOT = new IDrawable() {
        @Override public int getWidth() { return 18; }
        @Override public int getHeight() { return 18; }
        @Override public void draw(GuiGraphics graphics, int x, int y) {
            ((RecordingGraphics) graphics).draws.add("slot " + x + " " + y);
        }
    };

    static void run(AliCoinTooltip price, TradeCoins coins) {
        var font = new Font(key -> null, false) {
            @Override public int width(FormattedText text) { return 16; }
        };
        checkLayout(price, font, 59,
                "slot 21 0", "gold 22 1", "1 22 1", "slot 21 20", "gold 22 21", "3 22 21",
                "slot 41 0", "copper 42 1", "9 42 1", "slot 41 20", "copper 42 21", "3 42 21");

        var copper = coins.denominations(new ItemStack(Items.COPPER_INGOT), 33);
        var fixed = new AliCoinTooltip(SLOT, AliCoinTooltip.split(copper, 14, 14));
        var graphics = new RecordingGraphics();
        equal(38, fixed.getWidth(font));
        equal(20, fixed.getHeight());
        fixed.renderImage(font, 5, 6, graphics);
        equal(List.of("slot 5 6", "gold 6 7", "1 6 7", "slot 25 6", "copper 26 7", "4 26 7"), graphics.draws);
        checkEdges(fixed, font, graphics);
        // Different denominations can share a single slot position.
        checkLayout(new AliCoinTooltip(SLOT, AliCoinTooltip.split(copper, 6, 20)), font, 39,
                "slot 21 20", "gold 22 21", "2 22 21", "slot 21 0", "copper 22 1", "6 22 1");
        // A single slot sits halfway between two slots, whether it is the lower or upper price.
        checkLayout(new AliCoinTooltip(SLOT, AliCoinTooltip.split(copper, 7, 21)), font, 59,
                "slot 21 20", "gold 22 21", "2 22 21", "slot 31 0", "copper 32 1", "7 32 1",
                "slot 41 20", "copper 42 21", "1 42 21");
        checkLayout(new AliCoinTooltip(SLOT, AliCoinTooltip.split(copper, 19, 20)), font, 59,
                "slot 21 0", "gold 22 1", "1 22 1", "slot 31 20", "gold 32 21", "2 32 21",
                "slot 41 0", "copper 42 1", "9 42 1");

        var units = coins.denominations(new ItemStack(Items.IRON_INGOT), 300);
        var multi = new AliCoinTooltip(SLOT, AliCoinTooltip.split(units, 105, 234));
        equal(List.of(1, 0, 5), multi.columns().stream().map(AliCoinTooltip.Column::min).toList());
        equal(List.of(2, 3, 4), multi.columns().stream().map(AliCoinTooltip.Column::max).toList());
        checkLayout(multi, font, 79,
                "slot 31 0", "gold 32 1", "1 32 1", "slot 21 20", "gold 22 21", "2 22 21",
                "slot 41 20", "copper 42 21", "3 42 21",
                "slot 51 0", "iron 52 1", "5 52 1", "slot 61 20", "iron 62 21", "4 62 21");
        equal(39, new AliCoinTooltip(SLOT, AliCoinTooltip.split(units, 100, 300)).getWidth(font));

        List<Either<FormattedText, TooltipComponent>> lines = new ArrayList<>();
        lines.add(Either.left(Component.literal("ordinary item")));
        lines.add(Either.right(new TooltipComponent() {}));
        var gather = new RenderTooltipEvent.GatherComponents(ItemStack.EMPTY, 320, 180, lines, -1);
        AliCoinTooltip.isolatePrice(gather);
        equal(2, lines.size());
        lines.add(Either.right(price));
        lines.add(Either.left(Component.literal("mod name")));
        AliCoinTooltip.isolatePrice(gather);
        equal(List.of(Either.right(price)), lines);

        System.out.println("JEI price popup: independently centred rows, explicit counts, 1-3 slots and edges passed");
    }

    private static void checkLayout(AliCoinTooltip price, Font font, int expectedWidth, String... coins) {
        var graphics = new RecordingGraphics();
        equal(expectedWidth, price.getWidth(font));
        equal(40, price.getHeight());
        price.renderImage(font, 0, 0, graphics);
        var expected = new ArrayList<>(List.of("label 0 4", "label 0 24"));
        expected.addAll(List.of(coins));
        equal(expected, graphics.draws);

        checkEdges(price, font, graphics);
    }

    private static void checkEdges(AliCoinTooltip price, Font font, RecordingGraphics graphics) {
        var positioner = DefaultTooltipPositioner.INSTANCE;
        for (int x = 0; x < 320; x++) {
            for (int y : List.of(0, 15, 16, 90, 150, 151, 179)) {
                var event = new RenderTooltipEvent.Pre(ItemStack.EMPTY, graphics, x, y, 320, 180, font,
                        List.of(price), positioner);
                AliCoinTooltip.keepOnScreen(event);
                int width = price.getWidth(font);
                int height = price.getHeight() - 2;
                var pos = positioner.positionTooltip(320, 180, event.getX(), event.getY(), width, height);
                equal(true, pos.x() >= 4 && pos.y() >= 4 && pos.x() + width <= 316 && pos.y() + height <= 176);
            }
        }
    }

    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static final class RecordingGraphics extends GuiGraphics {
        final List<String> draws = new ArrayList<>();

        RecordingGraphics() {
            super(null, null);
        }

        @Override
        public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
            draws.add("label " + x + " " + y);
            return 0;
        }

        @Override
        public void renderItem(ItemStack stack, int x, int y) {
            equal(1, stack.getCount());
            String item = stack.is(Items.GOLD_INGOT) ? "gold" : stack.is(Items.COPPER_INGOT) ? "copper" : "iron";
            draws.add(item + " " + x + " " + y);
        }

        @Override
        public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String count) {
            draws.add(count + " " + x + " " + y);
        }
    }
}
