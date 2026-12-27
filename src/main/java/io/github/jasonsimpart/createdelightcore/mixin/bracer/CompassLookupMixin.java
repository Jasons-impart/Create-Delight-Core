package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.SearchCompass;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"com.chaosthedude.naturescompass.util.ItemUtils",
        "com.chaosthedude.explorerscompass.util.ItemUtils"}, remap = false)
public abstract class CompassLookupMixin {
    @Inject(method = "getHeldItem", at = @At("HEAD"), cancellable = true, require = 1)
    private static void cdc$compass(Player player, Item item, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack tool = SearchCompass.lookup(player, item);
        if (!tool.isEmpty()) cir.setReturnValue(tool);
    }
}
