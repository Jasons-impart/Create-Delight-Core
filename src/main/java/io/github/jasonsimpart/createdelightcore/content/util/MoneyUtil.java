package io.github.jasonsimpart.createdelightcore.content.util;

import io.github.jasonsimpart.createdelightcore.CDConfig;
import io.github.lightman314.lightmanscurrency.api.capability.money.IMoneyHandler;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;

public class MoneyUtil {
    public static Item getBaseCoinFromChain() {
        return CoinAPI.getApi().ChainData(CDConfig.moneyChain).getAllEntries(false).get(0).getCoin();
    }

    public static boolean canAfford(@Nullable IMoneyHandler handler, @Nullable MoneyValue coinValue) {
        if (coinValue == null) {
            return false;
        }
        if (coinValue.isEmpty() || coinValue.isFree()) {
            return true;
        }
        if (handler == null) {
            return false;
        }
        return handler.getStoredMoney().containsValue(coinValue);
    }

    public static boolean extractMoney(@Nullable IMoneyHandler handler, @Nullable MoneyValue coinValue) {
        if (coinValue == null) {
            return false;
        }
        if (coinValue.isEmpty() || coinValue.isFree()) {
            return true;
        }
        if (handler == null || !canAfford(handler, coinValue)) {
            return false;
        }
        MoneyValue simulatedRemainder = handler.extractMoney(coinValue, true);
        if (simulatedRemainder == null || !simulatedRemainder.isEmpty()) {
            return false;
        }
        MoneyValue remainder = handler.extractMoney(coinValue, false);
        if (remainder != null && remainder.isEmpty()) {
            return true;
        }
        if (remainder != null) {
            MoneyValue taken = coinValue.subtractValue(remainder);
            if (taken != null && !taken.isEmpty() && !taken.isFree()) {
                handler.insertMoney(taken, false);
            }
        }
        return false;
    }

    public static MoneyValue insertMoney(@Nullable IMoneyHandler handler, @Nullable MoneyValue coinValue) {
        if (coinValue == null || coinValue.isEmpty() || coinValue.isFree()) {
            return MoneyValue.empty();
        }
        if (handler == null) {
            return coinValue;
        }
        MoneyValue remainder = handler.insertMoney(coinValue, false);
        return remainder == null ? MoneyValue.empty() : remainder;
    }

    public static boolean playerCanAfford(@Nullable Player player, @Nullable MoneyValue coinValue) {
        if (coinValue == null) {
            return false;
        }
        if (coinValue.isEmpty() || coinValue.isFree()) {
            return true;
        }
        if (player == null) {
            return false;
        }
        return canAfford(MoneyAPI.getApi().GetPlayersMoneyHandler(player), coinValue);
    }

    public static boolean extractPlayerMoney(@Nullable Player player, @Nullable MoneyValue coinValue) {
        if (coinValue == null) {
            return false;
        }
        if (coinValue.isEmpty() || coinValue.isFree()) {
            return true;
        }
        if (player == null) {
            return false;
        }
        return extractMoney(MoneyAPI.getApi().GetPlayersMoneyHandler(player), coinValue);
    }

    public static void insertPlayerMoney(@Nullable Player player, @Nullable MoneyValue coinValue) {
        if (player == null || coinValue == null || coinValue.isEmpty() || coinValue.isFree()) {
            return;
        }
        insertMoney(MoneyAPI.getApi().GetPlayersMoneyHandler(player), coinValue);
    }

    public static MoneyValue baseCoinNumberToCoinValue(int number) {
        return baseCoinNumberToCoinValue((long) number);
    }

    public static MoneyValue baseCoinNumberToCoinValue(long number) {
        return CoinValue.fromNumber(CDConfig.moneyChain, number);
    }
}
