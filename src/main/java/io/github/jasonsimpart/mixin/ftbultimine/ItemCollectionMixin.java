package io.github.jasonsimpart.mixin.ftbultimine;

import dev.ftb.mods.ftbultimine.api.util.ItemCollector;
import io.github.jasonsimpart.content.util.QualityFoodHarvestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ItemCollector.class)
public class ItemCollectionMixin {

    @Shadow
    @Final
    private List<ItemStack> items;

    @Inject(method = "add", at = @At("HEAD"), remap = false)
    private void createdelightcore$applyQualityBeforeCollect(ItemStack stack, CallbackInfo ci) {
        QualityFoodHarvestContext.applyQuality(stack);
    }

    /**
     * 1.21.1 的 ftbultimine 把原来的 {@code ItemCollection} 换成了
     * {@code api.util.ItemCollector}，内部字段仍是 {@code items}。
     * drop 依旧直接用实体生成掉落物代替 popResource，避免二次随机偏移。
     */
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true, remap = false)
    private void createdelightcore$dropDirectly(Level world, BlockPos pos, CallbackInfo ci) {
        for (ItemStack itemStack : items) {
            double d0 = (double) EntityType.ITEM.getHeight() / 2.0;
            double d1 = (double) pos.getX() + 0.5 + Mth.nextDouble(world.random, -0.25, 0.25);
            double d2 = (double) pos.getY() + 0.5 + Mth.nextDouble(world.random, -0.25, 0.25) - d0;
            double d3 = (double) pos.getZ() + 0.5 + Mth.nextDouble(world.random, -0.25, 0.25);
            ItemEntity itemEntity = new ItemEntity(world, d1, d2, d3, itemStack);
            itemEntity.setDefaultPickUpDelay();
            world.addFreshEntity(itemEntity);
        }
        ci.cancel();
    }
}
