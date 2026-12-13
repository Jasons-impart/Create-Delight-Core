package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.yanny.ali.jei.compatibility.jei.JeiBaseLoot;
import com.yanny.ali.jei.compatibility.jei.JeiTradeLoot;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradePage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = JeiBaseLoot.class, remap = false)
public abstract class AliJeiBaseLootMixin {
    @ModifyConstant(method = {"getHeight", "createRecipeExtras"}, constant = @Constant(intValue = 126),
            require = 2, allow = 2)
    private int createdelightcore$tradeHeight(int original) {
        return (Object) this instanceof JeiTradeLoot ? AliTradePage.height(original) : original;
    }
}
