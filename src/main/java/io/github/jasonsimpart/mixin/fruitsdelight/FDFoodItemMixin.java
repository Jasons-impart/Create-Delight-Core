package io.github.jasonsimpart.mixin.fruitsdelight;

import dev.xkmc.fruitsdelight.content.item.FDFoodItem;
import dev.xkmc.fruitsdelight.init.food.FruitType;
import io.github.jasonsimpart.compat.fruitsdelight.CustomFDFruits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import io.github.jasonsimpart.content.util.ItemNbt;

@Mixin(value = FDFoodItem.class, remap = false)
public class FDFoodItemMixin {
    /** 上游改成组件存水果后，自定义水果继续走自己的 NBT 侧表，避免未注册的枚举常量进组件序列化。 */
    private static final String CUSTOM_FRUITS_KEY = "createdelightcore:custom_fruits";

    @Inject(method = "getFruits(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;", at = @At("RETURN"), require = 0)
    private static void createdelightcore$readCustomFruits(ItemStack stack, CallbackInfoReturnable<List<FruitType>> cir) {
        CompoundTag tag = ItemNbt.get(stack);
        if (tag == null || !tag.contains(CUSTOM_FRUITS_KEY)) {
            return;
        }

        ListTag fruits = tag.getList(CUSTOM_FRUITS_KEY, Tag.TAG_STRING);
        for (int i = 0; i < fruits.size(); i++) {
            CustomFDFruits.getFruit(fruits.getString(i)).ifPresent(cir.getReturnValue()::add);
        }
    }
}
