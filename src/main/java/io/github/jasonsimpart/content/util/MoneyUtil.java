package io.github.jasonsimpart.content.util;

import io.github.jasonsimpart.Config;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.lightman314.lightmanscurrency.api.money.MoneyAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.Objects;

/**
 * 货币换算与收付。
 * <p>
 * lightmanscurrency 在 1.21.1 是可选依赖，凡是会碰到它类型的入口都要先用
 * {@link OptionalMods#isLoaded(String)} 判断，避免缺依赖时链接失败。
 */
public class MoneyUtil {
    public static Item getBaseCoinFromChain() {
        return CoinAPI.getApi().ChainData(Config.MONEY_CHAIN.get()).getAllEntries(false).get(0).getCoin();
    }
    public static boolean playerCanAfford(Player player, MoneyValue coinValue) {
        return MoneyAPI.getApi().GetPlayersMoneyHandler(player).getStoredMoney().containsValue(coinValue);
    }

    public static boolean extractPlayerMoney(Player player, MoneyValue coinValue) {
        if (!playerCanAfford(player, coinValue)) {
            return false;
        }
        MoneyValue remainder = MoneyAPI.getApi().GetPlayersMoneyHandler(player).extractMoney(coinValue, false);
        return remainder != null && remainder.isEmpty();
    }

    public static void insertPlayerMoney(Player player, MoneyValue coinValue) {
        MoneyAPI.getApi().GetPlayersMoneyHandler(player).insertMoney(coinValue, false);
    }

    public static MoneyValue baseCoinNumberToCoinValue(int number) {
        return  CoinValue.fromNumber(Config.MONEY_CHAIN.get(), number);
    }

    /**
     * 把铜币数量渲染成可显示文本；缺失 lightmanscurrency 时退化为纯数字。
     * <p>
     * 界面层统一走这里，避免在屏幕代码里直接引用 {@link MoneyValue}。
     */
    public static Component coinText(int number) {
        if (!OptionalMods.isLoaded(ModIds.LIGHTMANS_CURRENCY)) {
            return Component.literal(Integer.toString(number));
        }
        return baseCoinNumberToCoinValue(number).getText();
    }
}
