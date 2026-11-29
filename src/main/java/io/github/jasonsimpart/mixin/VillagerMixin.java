package io.github.jasonsimpart.mixin;

import io.github.jasonsimpart.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 把村民交易里的绿宝石换成整合包的铜币。
 * <p>
 * 1.21.1 的 {@link MerchantOffer} 把 A/B 两侧价格换成了 {@link ItemCost}（带组件谓词），
 * 不能再直接塞 ItemStack；这里按原有数量重建 ItemCost，B 侧为空时传 {@link Optional#empty()}。
 */
@Mixin(value = Villager.class)
public abstract class VillagerMixin {

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    public void readAdditionalSaveData(CompoundTag pCompound, CallbackInfo ci) {
        MerchantOffers current = ((AbstractVillager) (Object) this).getOffers();
        if (current == null) {
            return;
        }
        List<MerchantOffer> converted = new ArrayList<>(current.size());
        for (MerchantOffer offer : current) {
            ItemCost costA = replaceEmerald(offer.getCostA(), ModItems.COPPER_COIN.get());
            ItemStack rawB = offer.getCostB();
            Optional<ItemCost> costB = rawB.isEmpty() ? Optional.empty() : Optional.of(replaceEmerald(rawB, ModItems.COPPER_COIN.get()));
            ItemStack result = offer.getResult().is(Items.EMERALD)
                    ? new ItemStack(ModItems.COPPER_COIN.get(), offer.getResult().getCount())
                    : offer.getResult();
            converted.add(new MerchantOffer(costA, costB, result, offer.getUses(), offer.getMaxUses(),
                    offer.getXp(), offer.getPriceMultiplier(), offer.getDemand()));
        }
        current.clear();
        current.addAll(converted);
    }

    private static ItemCost replaceEmerald(ItemStack cost, Item replacement) {
        if (cost.is(Items.EMERALD)) {
            return new ItemCost(replacement, cost.getCount());
        }
        return new ItemCost(cost.getItemHolder(), cost.getCount(),
                net.minecraft.core.component.DataComponentPredicate.EMPTY);
    }
}
