package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.yanny.ali.api.IWidgetUtils;
import com.yanny.ali.jei.compatibility.jei.JeiBaseLoot;
import com.yanny.ali.jei.compatibility.jei.JeiTradeLoot;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradePage;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeWidgets;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import java.util.Optional;

@Mixin(value = JeiBaseLoot.class, remap = false)
public abstract class AliJeiBaseLootMixin {
    @ModifyConstant(method = {"getHeight", "createRecipeExtras"}, constant = @Constant(intValue = 126),
            require = 2, allow = 2)
    private int createdelightcore$tradeHeight(int original) {
        return (Object) this instanceof JeiTradeLoot ? AliTradePage.height(original) : original;
    }

    @ModifyArg(method = "setRecipe", at = @At(value = "INVOKE",
            target = "Lcom/yanny/ali/jei/compatibility/jei/JeiBaseLoot;getRootWidget(Lcom/yanny/ali/api/IWidgetUtils;Lcom/yanny/ali/api/IDataNode;Lcom/yanny/aci/api/RelativeRect;I)Lcom/yanny/aci/api/IWidget;"),
            index = 0, require = 1, allow = 1)
    private IWidgetUtils createdelightcore$compactTradeRows(IWidgetUtils utils) {
        if (!((Object) this instanceof JeiTradeLoot)) {
            return utils;
        }
        return new AliTradeWidgets(utils);
    }

    @ModifyExpressionValue(method = "setRecipe", at = @At(value = "INVOKE",
            target = "Lcom/mojang/datafixers/util/Either;left()Ljava/util/Optional;"), require = 1, allow = 1)
    private Optional<ItemStack> createdelightcore$cycleTradeResults(Optional<ItemStack> original,
            @Local JeiBaseLoot.Holder holder, @Local IRecipeSlotBuilder builder, @Local(argsOnly = true) IFocusGroup focuses) {
        if (holder.entry() instanceof AliTradeWidgets.Choices choices) {
            choices.fill(builder, focuses);
            return Optional.empty();
        }
        return original;
    }
}
