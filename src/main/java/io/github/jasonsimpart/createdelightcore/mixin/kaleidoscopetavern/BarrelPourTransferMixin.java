package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.util.FluidUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelPour;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = BarrelBlockEntity.class, remap = false)
public abstract class BarrelPourTransferMixin {
    @WrapOperation(method = "addFluid",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/util/FluidUtils;emptyItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraftforge/fluids/capability/IFluidHandler;I)Z"))
    private boolean createdelightcore$pourRecipeFluid(LivingEntity entity, ItemStack held, IFluidHandler tank,
                                                      int maxAmount, Operation<Boolean> original) {
        if (original.call(entity, held, tank, maxAmount)) return true;
        if (!(entity instanceof ServerPlayer player) || FluidUtils.isFluidContainer(held)) return false;
        return TavernBarrelPour.pour(player, held, tank);
    }
}
