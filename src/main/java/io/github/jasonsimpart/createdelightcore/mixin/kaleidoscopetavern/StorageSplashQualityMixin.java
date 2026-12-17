package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.block.AbstractStorageBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.item.DrinkBlockItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernSplash;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = AbstractStorageBlock.class, remap = false)
public abstract class StorageSplashQualityMixin {
    @WrapOperation(method = "popBottle", at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/DrinkBlockItem;makeThrownPotion(Lnet/minecraft/world/level/Level;DDDILnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)V"))
    private void createdelightcore$launchPoppedBottle(DrinkBlockItem item, Level level, double x, double y, double z,
                                                      int brewLevel, Entity owner, Vec3 velocity, Operation<Void> original,
                                                      @Local ItemStack bottle) {
        if (!TavernQuality.supportsDrinkEffects(bottle)) {
            original.call(item, level, x, y, z, brewLevel, owner, velocity);
            return;
        }
        TavernSplash.withSource(bottle, () -> original.call(item, level, x, y, z, brewLevel, owner, velocity));
    }
}
