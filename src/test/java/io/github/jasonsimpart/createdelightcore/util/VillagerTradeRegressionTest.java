package io.github.jasonsimpart.createdelightcore.util;

import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeFallbackRegressionTest;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.Set;

public final class VillagerTradeRegressionTest {
    public static void main(String[] args) {
        professionTranslationKeys();
        bootstrapItems();
        offerKeepsIdentityWhenStacksMatch();
        offerPreservesMetadataWhenStacksChange();
        AliTradeFallbackRegressionTest.run();
        System.out.println("Villager trade regression tests passed");
    }

    private static void bootstrapItems() {
        SharedConstants.tryDetectVersion();
        try {
            Bootstrap.bootStrap();
        } catch (ExceptionInInitializerError error) {
            // Forge initializes networking after the registries. This JVM lacks EventBus's launch-time transformation.
            Throwable cause = error.getCause();
            if (cause == null || !(cause.getCause() instanceof NoSuchMethodException missingConstructor)
                    || !"net.minecraftforge.network.NetworkEvent.<init>()".equals(missingConstructor.getMessage())) {
                throw error;
            }
        }
    }

    private static void professionTranslationKeys() {
        String namespaced = "entity.minecraft.villager.northeast_china_delight.side_dish_merchant";
        String unqualified = "entity.minecraft.villager.side_dish_merchant";
        String id = "northeast_china_delight.side_dish_merchant";
        equal(new VillagerTradeTitle(namespaced, "side_dish_merchant"),
                VillagerTradeTitle.resolve(id, Set.of(namespaced, unqualified)::contains),
                "The namespaced translation takes precedence");
        equal(new VillagerTradeTitle(unqualified, "side_dish_merchant"),
                VillagerTradeTitle.resolve(id, Set.of(unqualified)::contains),
                "An unqualified translation is accepted");
        equal("side_dish_merchant", VillagerTradeTitle.resolve(id, key -> false).professionPath(),
                "The untranslated title uses only the profession path");
    }

    private static void offerKeepsIdentityWhenStacksMatch() {
        MerchantOffer original = exampleOffer();
        CompoundTag before = original.createTag();
        MerchantOffer unchanged = VillagerTradeOffers.withItems(original, original.getBaseCostA().copy(),
                original.getCostB().copy(), original.getResult().copy());
        if (original != unchanged) {
            throw new AssertionError("An unchanged offer must keep its original instance");
        }
        equal(before, original.createTag(), "An unchanged offer must keep its original data");
    }

    private static void offerPreservesMetadataWhenStacksChange() {
        MerchantOffer original = exampleOffer();
        CompoundTag before = original.createTag();
        ItemStack costA = new ItemStack(Items.COPPER_INGOT, 7);
        ItemStack costB = original.getCostB().copyWithCount(2);
        ItemStack result = original.getResult().copy();
        result.getOrCreateTag().putString("test", "updated");
        MerchantOffer updated = VillagerTradeOffers.withItems(original, costA, costB, result);

        CompoundTag expected = before.copy();
        expected.put("buy", costA.save(new CompoundTag()));
        expected.put("buyB", costB.save(new CompoundTag()));
        expected.put("sell", result.save(new CompoundTag()));
        equal(expected, updated.createTag(), "Replacement must preserve all other serialized fields");
        equal(before, original.createTag(), "Replacement must preserve the source offer");
    }

    private static MerchantOffer exampleOffer() {
        MerchantOffer offer = new MerchantOffer(new ItemStack(Items.EMERALD, 7), new ItemStack(Items.COMPASS),
                new ItemStack(Items.MAP), 8, 12, 3, 0.2F, 9);
        CompoundTag tag = offer.createTag();
        tag.putBoolean("rewardExp", false);
        tag.putInt("specialPrice", -4);
        return new MerchantOffer(tag);
    }

    private static void equal(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }
}
