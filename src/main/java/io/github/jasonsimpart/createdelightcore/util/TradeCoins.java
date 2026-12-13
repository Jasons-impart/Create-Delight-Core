package io.github.jasonsimpart.createdelightcore.util;

import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Exact conversions only. A payment may use an empty second slot, a payout has just one slot. */
public final class TradeCoins {
    public static final TradeCoins LIVE = new TradeCoins(TradeCoins::next, item -> CoinAPI.getApi().IsCoin(item, false));

    private final Function<Item, Exchange> exchange;
    private final Predicate<Item> coreCoin;

    public TradeCoins(Function<Item, Exchange> exchange) {
        this(exchange, item -> exchange.apply(item) != null);
    }

    private TradeCoins(Function<Item, Exchange> exchange, Predicate<Item> coreCoin) {
        this.exchange = exchange;
        this.coreCoin = coreCoin;
    }

    /** Includes the top denomination, which has no upper exchange. */
    public boolean isCoin(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasTag() && coreCoin.test(stack.getItem());
    }

    public record Price(ItemStack first, ItemStack second) {
    }

    public record Exchange(Item coin, int rate) {
    }

    @Nullable
    private static Exchange next(Item item) {
        CoinAPI api = CoinAPI.getApi();
        if (api == null) {
            return null;
        }
        ChainData chain = api.ChainDataOfCoin(item);
        var entry = chain == null ? null : chain.findEntry(item);
        if (entry == null || entry.isSideChain()) {
            return null;
        }
        var next = chain.getUpperExchange(item);
        return next == null ? null : new Exchange(next.getFirst().getCoin(), next.getSecond());
    }

    public boolean canPromote(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasTag() && exchange.apply(stack.getItem()) != null;
    }

    /** A coin's exact value in units of the original stack. */
    public record Denomination(Item coin, int value) {
    }

    /** All units usable for a quoted price, including the original, in ascending order. */
    public List<Denomination> denominations(ItemStack stack, int maximum) {
        if (stack.isEmpty() || stack.hasTag() || maximum < 1) {
            return List.of();
        }
        var units = new ArrayList<Denomination>();
        Item coin = stack.getItem();
        int value = 1;
        units.add(new Denomination(coin, value));
        while (maximum / value > 1) {
            Exchange upper = exchange.apply(coin);
            if (upper == null || upper.rate() < 2 || upper.rate() > maximum / value) {
                break;
            }
            value *= upper.rate();
            coin = upper.coin();
            units.add(new Denomination(coin, value));
        }
        return units;
    }

    public ItemStack single(ItemStack stack) {
        return price(stack, ItemStack.EMPTY, false).first();
    }

    public Price payment(ItemStack first, ItemStack second) {
        return price(first, single(second), second.isEmpty());
    }

    private Price price(ItemStack first, ItemStack second, boolean allowChange) {
        if (!first.hasTag()) {
            while (first.getCount() > 1) {
                Exchange upper = exchange.apply(first.getItem());
                if (upper == null || upper.rate() < 2 || upper.rate() > first.getCount()) {
                    break;
                }
                int remainder = first.getCount() % upper.rate();
                if (remainder != 0) {
                    if (!allowChange || !second.isEmpty()) {
                        break;
                    }
                    second = first.copyWithCount(remainder);
                }
                first = new ItemStack(upper.coin(), first.getCount() / upper.rate());
            }
        }
        return new Price(first, second);
    }
}
