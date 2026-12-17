package io.github.jasonsimpart.createdelightcore.mixin.lightmanscurrency;

import io.github.jasonsimpart.createdelightcore.util.CoinTradeOffer;
import io.github.jasonsimpart.createdelightcore.util.TradeCoins;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {
    // Enable only completed listings, after LC has replaced emeralds and any trade factories have run.
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/trading/Merchant;)V",
            at = @At("RETURN"), require = 1)
    private void createdelightcore$preparePrices(int id, Inventory inventory, Merchant merchant, CallbackInfo ci) {
        createdelightcore$enableCoins(merchant.getOffers());
    }

    @Inject(method = "setOffers", at = @At("HEAD"), require = 1)
    private void createdelightcore$receivedPrices(MerchantOffers offers, CallbackInfo ci) {
        createdelightcore$enableCoins(offers);
    }

    @Unique
    private static void createdelightcore$enableCoins(MerchantOffers offers) {
        for (var offer : offers) {
            ((CoinTradeOffer) offer).createdelightcore$enableCoins(TradeCoins.LIVE);
        }
    }
}
