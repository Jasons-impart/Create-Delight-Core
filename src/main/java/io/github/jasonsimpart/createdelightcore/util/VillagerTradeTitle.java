package io.github.jasonsimpart.createdelightcore.util;

import java.util.function.Predicate;

public record VillagerTradeTitle(String translationKey, String professionPath) {
    private static final String KEY_PREFIX = "entity.minecraft.villager.";

    public static VillagerTradeTitle resolve(String id, Predicate<String> hasTranslation) {
        int separator = id.indexOf('.');
        String path = id.substring(separator + 1);
        String key = KEY_PREFIX + id;
        if (separator >= 0 && !hasTranslation.test(key)) {
            key = KEY_PREFIX + path;
        }
        return new VillagerTradeTitle(key, path);
    }
}
