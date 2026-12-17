package io.github.jasonsimpart.createdelightcore.mixin.lightmanscurrency;

import io.github.jasonsimpart.createdelightcore.util.CoinTradeOffer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MerchantOffers.class)
public abstract class MerchantOffersMixin {
    // The packet already carries the raw first price, demand and discount. Sending change too would charge it twice.
    @Redirect(method = {"lambda$writeToStream$0", "m_220324_"}, remap = false, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/trading/MerchantOffer;getCostB()Lnet/minecraft/world/item/ItemStack;"),
            require = 1)
    private static ItemStack createdelightcore$writeOriginalSecond(MerchantOffer offer) {
        return ((CoinTradeOffer) offer).createdelightcore$originalSecond();
    }

    @Redirect(method = {"lambda$writeToStream$0", "m_220324_"}, remap = false, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/trading/MerchantOffer;getResult()Lnet/minecraft/world/item/ItemStack;"),
            require = 1)
    private static ItemStack createdelightcore$writeOriginalResult(MerchantOffer offer) {
        return ((CoinTradeOffer) offer).createdelightcore$originalResult();
    }
}
