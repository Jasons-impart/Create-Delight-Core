package io.github.jasonsimpart.createdelightcore.mixin;

import io.github.jasonsimpart.createdelightcore.util.VillagerTradeOffers;
import io.github.lightman314.lightmanscurrency.LCConfig;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.VillagerTradeManager;
import io.github.lightman314.lightmanscurrency.common.villager_merchant.listings.mods.VillagerTradeMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Entity.class)
public abstract class AbstractVillagerMixin {
    // Villager restores its profession and offers after AbstractVillager.readAdditionalSaveData returns.
    @Inject(method = "load", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/entity/Entity;readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"),
            require = 1)
    private void createdelightcore$replaceEmeraldOffers(CompoundTag tag, CallbackInfo ci) {
        if (!((Object) this instanceof AbstractVillager self) || self.offers == null || self.offers.isEmpty()) {
            return;
        }
        VillagerTradeMod mod = createdelightcore$getTradeMod(self);
        if (mod == null) {
            return;
        }

        var iterator = self.offers.listIterator();
        while (iterator.hasNext()) {
            MerchantOffer offer = iterator.next();
            ItemStack newA = mod.modifyCost(self, offer.getBaseCostA());
            ItemStack newB = mod.modifyCost(self, offer.getCostB());
            ItemStack newResult = mod.modifyResult(self, offer.getResult());
            MerchantOffer updated = VillagerTradeOffers.withItems(offer, newA, newB, newResult);
            if (updated != offer) {
                iterator.set(updated);
            }
        }
    }

    @Unique
    @Nullable
    private static VillagerTradeMod createdelightcore$getTradeMod(AbstractVillager villager) {
        if (villager instanceof WanderingTrader) {
            return LCConfig.COMMON.changeWanderingTrades.get()
                    ? LCConfig.COMMON.getVillagerMod(VillagerTradeManager.WANDERING_TRADER_ID).get() : null;
        }
        if (villager instanceof Villager resident) {
            ResourceLocation professionId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(resident.getVillagerData().getProfession());
            boolean enabled = ResourceLocation.DEFAULT_NAMESPACE.equals(professionId.getNamespace())
                    ? LCConfig.COMMON.changeVanillaTrades.get() : LCConfig.COMMON.changeModdedTrades.get();
            return enabled ? LCConfig.COMMON.getVillagerMod(professionId.toString()).get() : null;
        }
        return LCConfig.COMMON.changeModdedTrades.get() ? LCConfig.COMMON.defaultEmeraldReplacementMod.get() : null;
    }
}
