package io.github.jasonsimpart.createdelightcore.mixin.lightmanscurrency;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.jasonsimpart.createdelightcore.util.CoinTradeOffer;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MerchantOffer.class)
public abstract class MerchantOfferMixin implements CoinTradeOffer {
    @Shadow @Final private ItemStack baseCostA;
    @Shadow @Final private ItemStack costB;
    @Shadow @Final private ItemStack result;
    @Shadow public abstract ItemStack getCostA();

    @Unique private TradeCoins createdelightcore$coins;
    @Unique private ItemStack createdelightcore$change = ItemStack.EMPTY;
    @Unique private ItemStack createdelightcore$second;
    @Unique private ItemStack createdelightcore$payout;

    @Override
    public void createdelightcore$enableCoins(TradeCoins coins) {
        createdelightcore$coins = coins.canPromote(baseCostA) ? coins : null;
        ItemStack second = coins.single(costB);
        ItemStack payout = coins.single(result);
        createdelightcore$second = second == costB ? null : second;
        createdelightcore$payout = payout == result ? null : payout;
    }

    @Override
    public ItemStack createdelightcore$originalSecond() {
        return createdelightcore$second == null && createdelightcore$coins == null
                ? ((MerchantOffer) (Object) this).getCostB() : costB;
    }

    @Override
    public ItemStack createdelightcore$originalResult() {
        return createdelightcore$payout == null ? ((MerchantOffer) (Object) this).getResult() : result;
    }

    @ModifyReturnValue(method = "getCostA", at = @At("RETURN"), require = 1)
    private ItemStack createdelightcore$afterDiscount(ItemStack actual) {
        if (createdelightcore$coins == null) {
            return actual;
        }
        TradeCoins.Price price = createdelightcore$coins.payment(actual, costB);
        createdelightcore$change = price.second();
        return price.first();
    }

    @ModifyReturnValue(method = "getCostB", at = @At("RETURN"), require = 1)
    private ItemStack createdelightcore$secondPrice(ItemStack original) {
        if (createdelightcore$coins != null && original.isEmpty()) {
            // Re-evaluate the first price even when the wallet requests slot B before slot A.
            getCostA();
            return createdelightcore$change;
        }
        return createdelightcore$second == null ? original : createdelightcore$second;
    }

    // Vanilla checks the field directly but take() and LC's wallet use the getter.
    @Redirect(method = "satisfiedBy", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/item/trading/MerchantOffer;costB:Lnet/minecraft/world/item/ItemStack;"),
            require = 2, allow = 2)
    private ItemStack createdelightcore$checkSecond(MerchantOffer offer) {
        return offer.getCostB();
    }

    @ModifyReturnValue(method = "getResult", at = @At("RETURN"), require = 1)
    private ItemStack createdelightcore$showPayout(ItemStack original) {
        return createdelightcore$payout == null ? original : createdelightcore$payout;
    }

    @ModifyReturnValue(method = "assemble", at = @At("RETURN"), require = 1)
    private ItemStack createdelightcore$payCoins(ItemStack original) {
        return createdelightcore$payout == null
                ? original : createdelightcore$payout.copy();
    }
}
