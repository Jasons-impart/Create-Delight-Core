package io.github.jasonsimpart.createdelightcore.mixin.northeastchinadelight;

import com.gunmu.northeast_china_delight.item.SeasoningBottleFluidHandler;
import com.gunmu.northeast_china_delight.item.SeasoningBottleItem;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.item.Items;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;

@Pseudo
@Mixin(value = SeasoningBottleFluidHandler.class, remap = false)
public abstract class SeasoningBottleFluidMixin {
    @Shadow private ItemStack stack;

    @Unique
    private static ItemFluidContainers.Rule createdelightcore$seasoningRule(Item item) {
        var rule = ItemFluidContainers.findForItem(item);
        return rule != null && rule.amount() == SeasoningBottleItem.CAPACITY_MB && rule.emptyContainer() == Items.GLASS_BOTTLE
                ? rule : null;
    }

    @ModifyReturnValue(method = "fluidOf", at = @At("RETURN"))
    private static Fluid createdelightcore$useRegisteredFluid(Fluid nativeFluid, Item item) {
        var rule = createdelightcore$seasoningRule(item);
        return nativeFluid != null && rule != null ? rule.fluid() : nativeFluid;
    }

    @ModifyReturnValue(method = "getFluidInTank", at = @At("RETURN"))
    private FluidStack createdelightcore$showQuality(FluidStack fluid) {
        var rule = createdelightcore$seasoningRule(stack.getItem());
        return rule != null && !fluid.isEmpty() && fluid.getFluid().isSame(rule.fluid())
                ? QualityFoodFluidsApi.copyItemQualityToFluid(stack, fluid) : fluid;
    }

    @WrapMethod(method = "drain(ILnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/minecraftforge/fluids/FluidStack;")
    private FluidStack createdelightcore$keepDrainedQuality(int amount, FluidAction action, Operation<FluidStack> original) {
        var rule = createdelightcore$seasoningRule(stack.getItem());
        if (rule == null) return original.call(amount, action);
        if (stack.getCount() != 1) return FluidStack.EMPTY;

        Quality quality = QualityUtils.getQuality(stack);
        FluidStack drained = original.call(amount, action);
        return !drained.isEmpty() && drained.getFluid().isSame(rule.fluid())
                ? QualityFoodFluidsApi.withQuality(drained, quality) : drained;
    }

    @Inject(method = "drain(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/minecraftforge/fluids/FluidStack;",
            at = @At("HEAD"), cancellable = true)
    private void createdelightcore$requireMatchingQuality(FluidStack request, FluidAction action,
                                                           CallbackInfoReturnable<FluidStack> cir) {
        var rule = createdelightcore$seasoningRule(stack.getItem());
        if (rule == null) return;
        if (stack.getCount() != 1) {
            cir.setReturnValue(FluidStack.EMPTY);
            return;
        }
        if (request != null && !request.isEmpty() && request.getFluid().isSame(rule.fluid())) {
            var expected = QualityFoodFluidsApi.copyItemQualityToFluid(stack, new FluidStack(rule.fluid(), 1));
            if (!Objects.equals(request.getTag(), expected.getTag())) {
                cir.setReturnValue(FluidStack.EMPTY);
            }
        }
    }

    @WrapMethod(method = "fill")
    private int createdelightcore$keepFilledQuality(FluidStack resource, FluidAction action, Operation<Integer> original) {
        var rule = createdelightcore$seasoningRule(stack.getItem());
        if (rule == null || resource == null || resource.isEmpty() || !resource.getFluid().isSame(rule.fluid())) {
            return original.call(resource, action);
        }
        if (stack.getCount() != 1) return 0;
        Quality incoming = QualityFoodFluidsApi.getQuality(resource);
        boolean empty = SeasoningBottleItem.remainingMb(stack) <= 0;
        if (!empty && incoming != QualityUtils.getQuality(stack)) return 0;
        int filled = original.call(resource, action);
        if (empty && filled > 0 && action.execute()) {
            stack.removeTagKey(QualityUtils.QUALITY_TAG);
            if (incoming.level() > 0) {
                QualityUtils.applyQuality(stack, incoming);
            } else if (stack.getTag() != null && stack.getTag().isEmpty()) {
                stack.setTag(null);
            }
        }
        return filled;
    }
}
