package io.github.jasonsimpart.compat.fruitsdelight;

import com.gumillea.cosmopolitan.core.reg.CosmoEffects;
import dev.xkmc.fruitsdelight.init.food.EffectEntry;
import dev.xkmc.fruitsdelight.init.food.EffectFunc;
import dev.xkmc.fruitsdelight.init.food.FoodType;
import dev.xkmc.fruitsdelight.init.food.FruitType;
import dev.xkmc.fruitsdelight.init.food.IFDFood;
import io.github.jasonsimpart.registry.ModBlocks;
import io.github.jasonsimpart.registry.ModItems;

import java.util.List;

public final class LushConfitureFood {
    public static final String FRUIT_NAME = "LUSH_CONFITURE";

    public static final IFDFood FOOD = new IFDFood() {
        @Override
        public FruitType fruit() {
            return LushConfitureFood.fruit();
        }

        @Override
        public FoodType getType() {
            return FoodType.JELLO;
        }

        @Override
        public EffectEntry[] getEffects() {
            return new EffectEntry[0];
        }
    };
    public static final IFDFood JELLO_FOOD = new IFDFood() {
        @Override
        public FruitType fruit() {
            return LushConfitureFood.fruit();
        }

        @Override
        public FoodType getType() {
            return FoodType.JELLO;
        }

        @Override
        public EffectEntry[] getEffects() {
            return new EffectEntry[0];
        }
    };

    public static FruitType fruit() {
        return Holder.FRUIT;
    }

    public static IFDFood food() {
        return FOOD;
    }

    public static IFDFood jelloFood() {
        return JELLO_FOOD;
    }

    public static void bootstrap() {
        fruit();
    }

    private static class Holder {
        private static final FruitType FRUIT = CustomFDFruits.register(
                FRUIT_NAME,
                4,
                0xF0612E,
                ModBlocks.LUSH_CONFITURE_JELLY::asItem,
                null,
                List.of(
                        new EffectFunc(CosmoEffects.PHOTOTAXIS, lv -> lv * 30),
                        new EffectFunc(CosmoEffects.TRACER, lv -> lv * 30)),
                ModBlocks.LUSH_CONFITURE_JELLY::asItem,
                () -> ModItems.LUSH_CONFITURE_JELLO_ITEM.get());
    }

    private LushConfitureFood() {
    }
}
