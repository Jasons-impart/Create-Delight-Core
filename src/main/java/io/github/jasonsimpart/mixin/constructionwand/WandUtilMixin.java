package io.github.jasonsimpart.mixin.constructionwand;

import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import nadiendev.constructionwand.basics.WandUtil;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;

@Mixin(value = WandUtil.class, remap = false)
public class WandUtilMixin {
    @Inject(method = "placeBlock", at = @At(value = "RETURN"))
    private static void placeBlock$applyQuality(Level world, Player player, BlockState block, BlockPos pos, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && Utils.isValidBlock(block.getBlock()))
            LevelData.set(world, pos, Quality.PLAYER_PLACED);
    }
}
