package io.github.jasonsimpart.createdelightcore.util;

import net.minecraft.world.item.ItemStack;

/** Keep serialized offers in their original units so both sides apply discounts to the same price. */
public interface CoinTradeOffer {
    void createdelightcore$enableCoins(TradeCoins coins);

    ItemStack createdelightcore$originalSecond();

    ItemStack createdelightcore$originalResult();
}
