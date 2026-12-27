package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import io.github.jasonsimpart.createdelightcore.content.bracer.BracerWrenches;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(remap = false, targets = {
        "dev.latvian.mods.kubejs.block.BlockRightClickedEventJS"
})
public abstract class CasingMixin {
    @Shadow @Final private BlockPos pos;

    @WrapOperation(method = "getItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack cdc$wrench(Player source, InteractionHand hand, Operation<ItemStack> call) {
        ItemStack original = call.call(source, hand);
        if (hand != InteractionHand.MAIN_HAND) return original;
        if (!source.isShiftKeyDown()) return original;
        var state = source.level().getBlockState(pos);
        if (!com.simibubi.create.AllBlocks.BRASS_ENCASED_SHAFT.has(state)
                && !com.simibubi.create.AllBlocks.ANDESITE_ENCASED_SHAFT.has(state)) return original;
        return BracerWrenches.substitute(source, BracerWrenches.CREATE, original);
    }
}
