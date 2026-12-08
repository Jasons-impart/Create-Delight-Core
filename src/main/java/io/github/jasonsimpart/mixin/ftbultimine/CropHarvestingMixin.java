package io.github.jasonsimpart.mixin.ftbultimine;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ftb.mods.ftbultimine.api.shape.ShapeContext;
import dev.ftb.mods.ftbultimine.rightclick.CropHarvesting;
import io.github.jasonsimpart.content.util.QualityFoodHarvestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 1.21.1 的 ftbultimine 把右键处理器拆成了 {@code api.rightclick.RightClickHandler} 的实现枚举，
 * 原来的 {@code RightClickHandlers#lambda$cropHarvesting$2} 已不存在。
 * 这里改为包住 {@code CropHarvesting#handleRightClickBlock}：
 * 进入时按待收割坐标逐个压入品质上下文，返回时按相反顺序弹出。
 */
@Mixin(CropHarvesting.class)
public class CropHarvestingMixin {

    @Inject(method = "handleRightClickBlock", at = @At("HEAD"), remap = false)
    private void createdelightcore$pushCropHarvestContext(ShapeContext context,
                                                          InteractionHand hand,
                                                          Collection<BlockPos> positions,
                                                          CallbackInfoReturnable<Integer> cir,
                                                          @Share("createdelightcore$previousHarvest")
                                                          LocalRef<List<QualityFoodHarvestContext.HarvestData>> previous) {
        List<QualityFoodHarvestContext.HarvestData> pushed = new ArrayList<>();
        for (BlockPos pos : positions) {
            pushed.add(QualityFoodHarvestContext.push(context.player(), pos, context.getBlockState(pos)));
        }
        previous.set(pushed);
    }

    @Inject(method = "handleRightClickBlock", at = @At("RETURN"), remap = false)
    private void createdelightcore$popCropHarvestContext(ShapeContext context,
                                                         InteractionHand hand,
                                                         Collection<BlockPos> positions,
                                                         CallbackInfoReturnable<Integer> cir,
                                                         @Share("createdelightcore$previousHarvest")
                                                         LocalRef<List<QualityFoodHarvestContext.HarvestData>> previous) {
        List<QualityFoodHarvestContext.HarvestData> pushed = previous.get();
        if (pushed == null) {
            return;
        }
        for (int i = pushed.size() - 1; i >= 0; i--) {
            QualityFoodHarvestContext.pop(pushed.get(i));
        }
    }
}
