package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.mixology.ShakerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.item.IHasContainer;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = ShakerBlockEntity.class, remap = false)
public abstract class ShakerQualityMixin {
    @ModifyArg(method = "addIngredient", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;",
            remap = true))
    private String createdelightcore$explainIronRequirement(String message, @Local(argsOnly = true) ItemStack stack) {
        return TavernQuality.isShakerBase(stack)
                ? "tooltip.createdelightcore.tavern.shaker_requires_iron"
                : message;
    }

    @Inject(method = "addIngredient", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", remap = true))
    private void createdelightcore$returnExternalContainer(ItemStack stack, LivingEntity entity,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (entity == null || entity.level().isClientSide) return;
        if (!TavernQuality.isShakerBase(stack) && !TavernQuality.isShakerMixer(stack)) return;
        if (stack.getItem() instanceof IHasContainer || stack.getItem() instanceof PotionItem) return;

        // The shaker has accepted one serving, and the original stack has not been shrunk yet.
        var container = stack.copyWithCount(1).getCraftingRemainingItem();
        if (container.isEmpty()) {
            var rule = ItemFluidContainers.find(stack);
            if (rule == null) return;
            container = new ItemStack(rule.emptyContainer());
        }
        if (entity instanceof Player player) {
            ItemHandlerHelper.giveItemToPlayer(player, container);
        } else {
            entity.spawnAtLocation(container);
        }
    }
}
