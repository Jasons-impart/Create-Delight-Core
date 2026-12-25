package io.github.jasonsimpart.createdelightcore.content.util;

import com.google.gson.JsonObject;
import io.github.lightman314.lightmanscurrency.api.capability.money.IMoneyHandler;
import io.github.lightman314.lightmanscurrency.api.misc.player.OwnerData;
import io.github.lightman314.lightmanscurrency.api.money.types.CurrencyType;
import io.github.lightman314.lightmanscurrency.api.money.types.IPlayerMoneyHandler;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValueParser;
import io.github.lightman314.lightmanscurrency.api.money.value.MoneyView;
import io.github.lightman314.lightmanscurrency.common.util.IClientTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

public final class MoneyUtilTest {
    private static final ResourceLocation TEST_TYPE = ResourceLocation.fromNamespaceAndPath("createdelightcore", "test_coin");
    private static final CurrencyType TEST_CURRENCY = new CurrencyType(TEST_TYPE) {
        @Override
        protected MoneyValue sumValuesInternal(List<MoneyValue> values) {
            long total = 0L;
            for (MoneyValue value : values) {
                if (value != null && !value.isEmpty() && !value.isFree()) {
                    total += value.getCoreValue();
                }
            }
            return total <= 0L ? MoneyValue.empty() : coins(total);
        }

        @Override
        public IPlayerMoneyHandler createMoneyHandlerForPlayer(Player player) {
            return null;
        }

        @Override
        public IMoneyHandler createMoneyHandlerForContainer(Container container, Consumer<ItemStack> overflowHandler, IClientTracker tracker) {
            return null;
        }

        @Override
        public MoneyValue loadMoneyValue(CompoundTag tag) {
            return coins(tag.getLong("Amount"));
        }

        @Override
        public MoneyValue loadMoneyValueJson(JsonObject json) {
            return coins(json.get("Amount").getAsLong());
        }

        @Override
        public MoneyValueParser getValueParser() {
            return null;
        }
    };

    private MoneyUtilTest() {
    }

    public static void main(String[] args) {
        testAffordExtractAndBoundaries();
        testSimulatedFailureBlocksRealExtraction();
        testPartialRealFailureRollsBackExactlyOnce();
        testZeroTakenRealFailureSkipsRefund();
        testExplicitRefundAfterPostPaymentFailureConservesBalance();
        System.out.println("MoneyUtil tests: 5 groups passed");
    }

    private static TestMoneyValue coins(long amount) {
        return new TestMoneyValue(amount, false);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void testAffordExtractAndBoundaries() {
        RecordingMoneyHandler wallet = new RecordingMoneyHandler(coins(50));
        MoneyValue costTooMuch = coins(64);
        MoneyValue costExact = coins(20);

        require(!MoneyUtil.canAfford(wallet, costTooMuch), "Insufficient balance should not be affordable");
        require(!MoneyUtil.extractMoney(wallet, costTooMuch), "Insufficient balance should fail extraction");
        require(wallet.realExtracts == 0, "Insufficient balance must not trigger real extract");
        require(wallet.balance() == 50L, "Balance should remain 50 after insufficient extraction");

        require(MoneyUtil.canAfford(wallet, costExact), "Sufficient balance should be affordable");
        require(MoneyUtil.extractMoney(wallet, costExact), "Sufficient balance should extract cleanly");
        require(wallet.simulatedExtracts == 1 && wallet.realExtracts == 1,
                "Successful extraction should simulate once then execute once");
        require(wallet.balance() == 30L, "Balance should decrease from 50 to 30");

        require(!MoneyUtil.canAfford(null, costExact), "Null handler must not afford non-empty cost");
        require(!MoneyUtil.extractMoney(null, costExact), "Null handler must fail extraction");
        require(!MoneyUtil.canAfford(wallet, null), "Null cost must not be affordable");
        require(!MoneyUtil.extractMoney(wallet, null), "Null cost must fail extraction");
        require(MoneyUtil.canAfford(null, MoneyValue.empty()), "Empty cost should be affordable with null handler");
        require(MoneyUtil.extractMoney(null, MoneyValue.empty()), "Empty cost should succeed");
        require(MoneyUtil.canAfford(null, MoneyValue.free()), "Free cost should be affordable with null handler");
        require(MoneyUtil.extractMoney(null, MoneyValue.free()), "Free cost should succeed");
        require(MoneyUtil.insertMoney(wallet, MoneyValue.empty()).isEmpty(), "Inserting empty value should return empty");
        require(MoneyUtil.insertMoney(wallet, MoneyValue.free()).isEmpty(), "Inserting free value should return empty");
        require(MoneyUtil.insertMoney(null, costExact).equals(costExact), "Inserting into null handler should return input");
    }

    private static void testSimulatedFailureBlocksRealExtraction() {
        RecordingMoneyHandler wallet = new RecordingMoneyHandler(coins(100));
        wallet.simulatedRemainderOverride = coins(10);

        boolean ok = MoneyUtil.extractMoney(wallet, coins(40));
        require(!ok, "Simulated non-empty remainder must reject extraction");
        require(wallet.simulatedExtracts == 1, "Simulation should be attempted once");
        require(wallet.realExtracts == 0, "Real extract must not run when simulation fails");
        require(wallet.inserts == 0, "No refund should run when nothing was extracted");
        require(wallet.balance() == 100L, "Balance must stay 100 after simulated failure");
    }

    private static void testPartialRealFailureRollsBackExactlyOnce() {
        RecordingMoneyHandler partialWallet = new RecordingMoneyHandler(coins(100));
        partialWallet.realPartialTaken = 25L;

        boolean partialOk = MoneyUtil.extractMoney(partialWallet, coins(60));
        require(!partialOk, "Partial real extraction must return false");
        require(partialWallet.simulatedExtracts == 1 && partialWallet.realExtracts == 1,
                "Partial failure should simulate once and execute once");
        require(partialWallet.inserts == 1, "Partial failure must roll back taken amount exactly once");
        require(partialWallet.lastInserted != null && partialWallet.lastInserted.getCoreValue() == 25L,
                "Rollback must refund only the actually taken 25 coins");
        require(partialWallet.balance() == 100L, "Balance must return to 100 after partial rollback");
    }

    private static void testZeroTakenRealFailureSkipsRefund() {
        RecordingMoneyHandler zeroTakenWallet = new RecordingMoneyHandler(coins(100));
        zeroTakenWallet.realPartialTaken = 0L;

        boolean zeroOk = MoneyUtil.extractMoney(zeroTakenWallet, coins(60));
        require(!zeroOk, "Zero-taken real failure must return false");
        require(zeroTakenWallet.inserts == 0, "Zero-taken failure must not trigger redundant refund");
        require(zeroTakenWallet.balance() == 100L, "Balance must stay 100 when nothing was taken");
    }

    private static void testExplicitRefundAfterPostPaymentFailureConservesBalance() {
        RecordingMoneyHandler wallet = new RecordingMoneyHandler(coins(80));
        MoneyValue commissionCost = coins(35);

        boolean paid = MoneyUtil.extractMoney(wallet, commissionCost);
        require(paid, "Payment should succeed before downstream check");
        require(wallet.balance() == 45L, "Balance should drop to 45 after payment");

        boolean downstreamOk = false;
        if (!downstreamOk) {
            MoneyValue refundRemainder = MoneyUtil.insertMoney(wallet, commissionCost);
            require(refundRemainder.isEmpty(), "Explicit refund should be accepted completely");
        }
        require(wallet.inserts == 1, "Explicit refund should happen exactly once");
        require(wallet.balance() == 80L, "Balance must be restored to 80 after explicit refund");
    }

    private static final class RecordingMoneyHandler implements IMoneyHandler {
        private long balance;
        private int simulatedExtracts;
        private int realExtracts;
        private int inserts;
        private MoneyValue lastInserted;
        private MoneyValue simulatedRemainderOverride;
        private Long realPartialTaken;

        private RecordingMoneyHandler(MoneyValue initial) {
            this.balance = initial.getCoreValue();
        }

        private long balance() {
            return balance;
        }

        @Override
        public MoneyView getStoredMoney() {
            if (balance <= 0L) {
                return MoneyView.empty();
            }
            return MoneyView.singleton(coins(balance));
        }

        @Override
        public MoneyValue insertMoney(MoneyValue insertAmount, boolean simulation) {
            if (insertAmount == null || insertAmount.isEmpty() || insertAmount.isFree()) {
                return MoneyValue.empty();
            }
            if (!simulation) {
                inserts++;
                lastInserted = insertAmount;
                balance += insertAmount.getCoreValue();
            }
            return MoneyValue.empty();
        }

        @Override
        public MoneyValue extractMoney(MoneyValue extractAmount, boolean simulation) {
            if (extractAmount == null || extractAmount.isEmpty() || extractAmount.isFree()) {
                return MoneyValue.empty();
            }
            long requested = extractAmount.getCoreValue();
            if (simulation) {
                simulatedExtracts++;
                if (simulatedRemainderOverride != null) {
                    return simulatedRemainderOverride;
                }
                return balance >= requested ? MoneyValue.empty() : coins(requested - balance);
            }
            realExtracts++;
            if (realPartialTaken != null) {
                long taken = Math.min(balance, Math.min(requested, realPartialTaken));
                balance -= taken;
                long left = requested - taken;
                return left <= 0L ? MoneyValue.empty() : coins(left);
            }
            if (balance >= requested) {
                balance -= requested;
                return MoneyValue.empty();
            }
            long taken = balance;
            balance = 0L;
            return coins(requested - taken);
        }

        @Override
        public boolean isMoneyTypeValid(MoneyValue value) {
            return value instanceof TestMoneyValue;
        }
    }

    private static final class TestMoneyValue extends MoneyValue {
        private final long amount;
        private final boolean free;

        private TestMoneyValue(long amount, boolean free) {
            this.amount = Math.max(0L, amount);
            this.free = free;
        }

        @Override
        protected ResourceLocation getType() {
            return TEST_TYPE;
        }

        @Override
        public CurrencyType getCurrency() {
            return TEST_CURRENCY;
        }

        @Override
        protected String generateUniqueName() {
            return TEST_TYPE.toString();
        }

        @Override
        public boolean isEmpty() {
            return !free && amount == 0L;
        }

        @Override
        public boolean isFree() {
            return free;
        }

        @Override
        public long getCoreValue() {
            return amount;
        }

        @Override
        public MutableComponent getText(MutableComponent emptyText) {
            return isEmpty() ? emptyText : Component.literal(Long.toString(amount));
        }

        @Override
        public MoneyValue addValue(MoneyValue addedValue) {
            if (addedValue == null || addedValue.isEmpty() || addedValue.isFree()) {
                return this;
            }
            return coins(amount + addedValue.getCoreValue());
        }

        @Override
        public boolean containsValue(MoneyValue value) {
            if (value == null) {
                return false;
            }
            if (value.isEmpty() || value.isFree()) {
                return true;
            }
            return amount >= value.getCoreValue();
        }

        @Override
        public MoneyValue subtractValue(MoneyValue removedValue) {
            if (removedValue == null || removedValue.isEmpty() || removedValue.isFree()) {
                return this;
            }
            long remaining = amount - removedValue.getCoreValue();
            return remaining <= 0L ? MoneyValue.empty() : coins(remaining);
        }

        @Override
        public MoneyValue percentageOfValue(int percentage, boolean roundUp) {
            long result = Math.round(amount * (percentage / 100.0));
            return coins(result);
        }

        @Override
        public MoneyValue multiplyValue(double multiplier) {
            return coins(Math.round(amount * multiplier));
        }

        @Override
        public List<ItemStack> onBlockBroken(OwnerData owner) {
            return List.of();
        }

        @Override
        public MoneyValue getSmallestValue() {
            return coins(1L);
        }

        @Override
        public MoneyValue fromCoreValue(long value) {
            return coins(value);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            tag.putLong("Amount", amount);
        }

        @Override
        protected void writeAdditionalToJson(JsonObject json) {
            json.addProperty("Amount", amount);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof TestMoneyValue other)) {
                return false;
            }
            return amount == other.amount && free == other.free;
        }
    }
}
