package io.github.jasonsimpart.createdelightcore.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

public final class VillagerTradeOffers {
    private VillagerTradeOffers() {
    }

    public static MerchantOffer withItems(MerchantOffer offer, ItemStack costA, ItemStack costB, ItemStack result) {
        boolean changedA = !ItemStack.matches(offer.getBaseCostA(), costA);
        boolean changedB = !ItemStack.matches(offer.getCostB(), costB);
        boolean changedResult = !ItemStack.matches(offer.getResult(), result);
        if (!changedA && !changedB && !changedResult) {
            return offer;
        }

        CompoundTag tag = offer.createTag();
        if (changedA) {
            tag.put("buy", costA.save(new CompoundTag()));
        }
        if (changedB) {
            tag.put("buyB", costB.save(new CompoundTag()));
        }
        if (changedResult) {
            tag.put("sell", result.save(new CompoundTag()));
        }
        return new MerchantOffer(tag);
    }
}
