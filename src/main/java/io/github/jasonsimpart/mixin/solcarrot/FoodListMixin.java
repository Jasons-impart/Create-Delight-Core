package io.github.jasonsimpart.mixin.solcarrot;

import com.cazsius.solcarrot.api.FoodCapability;
import com.cazsius.solcarrot.api.SOLCarrotAPI;
import com.cazsius.solcarrot.tracking.FoodList;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 {@code FoodList.get} 走 SOL Carrot 自己的能力解析入口。
 * <p>
 * 1.21.1 的 {@code SOLCarrotAPI.getFoodCapability} 已统一处理"玩家还没挂上能力"的情况，
 * 因此这里不再自行构造实例，拿不到就交回原方法处理。
 */
@Mixin(value = FoodList.class, remap = false)
public class FoodListMixin {
    @Inject(method = "get", at = @At(value = "HEAD"), cancellable = true, require = 0)
    private static void getMixin(Player player, CallbackInfoReturnable<FoodList> cir) {
        FoodCapability capability = SOLCarrotAPI.getFoodCapability(player);
        if (capability instanceof FoodList foodList) {
            cir.setReturnValue(foodList);
        }
    }
}
