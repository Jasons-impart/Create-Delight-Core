package io.github.jasonsimpart.createdelightcore.mixin.quality_food;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.DropData;
import de.cadentem.quality_food.util.Utils;
import io.github.jasonsimpart.createdelightcore.content.util.QualityFoodHarvestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Block.class)
public abstract class BlockDropContextMixin {
    @Inject(method = "playerDestroy", at = @At("HEAD"))
    private void create_Delight_Core$pushPlayerDestroyDropData(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity,
            ItemStack tool,
            CallbackInfo ci,
            @Share("create_Delight_Core$pushedDropData") LocalBooleanRef pushedRef
    ) {
        if (level.isClientSide || player == null || player instanceof FakePlayer) return;
        if (!Utils.isValidBlock(state)) return;
        if (DropData.CURRENT.get() != null) return;

        Quality quality = LevelData.get(level, pos, true);
        DropData.CURRENT.set(new DropData(quality, pos, state, player, level.getBlockState(pos.below())));
        pushedRef.set(true);
    }

    @Inject(method = "playerDestroy", at = @At("RETURN"))
    private void create_Delight_Core$popPlayerDestroyDropData(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity,
            ItemStack tool,
            CallbackInfo ci,
            @Share("create_Delight_Core$pushedDropData") LocalBooleanRef pushedRef
    ) {
        if (pushedRef.get()) {
            DropData.CURRENT.remove();
        }
    }

    @Inject(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private static void create_Delight_Core$setHarvestPos(Level level, BlockPos pos, ItemStack stack, CallbackInfo ci, @Share("create_Delight_Core$prevPos") LocalRef<BlockPos> prevPosRef) {
        prevPosRef.set(QualityFoodHarvestContext.push(pos));
    }

    @Inject(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private static void create_Delight_Core$clearHarvestPos(Level level, BlockPos pos, ItemStack stack, CallbackInfo ci, @Share("create_Delight_Core$prevPos") LocalRef<BlockPos> prevPosRef) {
        QualityFoodHarvestContext.pop(prevPosRef.get());
    }

    @Inject(method = "popResourceFromFace", at = @At("HEAD"))
    private static void create_Delight_Core$setHarvestPosFromFace(Level level, BlockPos pos, Direction direction, ItemStack stack, CallbackInfo ci, @Share("create_Delight_Core$prevPosFromFace") LocalRef<BlockPos> prevPosRef) {
        prevPosRef.set(QualityFoodHarvestContext.push(pos));
    }

    @Inject(method = "popResourceFromFace", at = @At("TAIL"))
    private static void create_Delight_Core$clearHarvestPosFromFace(Level level, BlockPos pos, Direction direction, ItemStack stack, CallbackInfo ci, @Share("create_Delight_Core$prevPosFromFace") LocalRef<BlockPos> prevPosRef) {
        QualityFoodHarvestContext.pop(prevPosRef.get());
    }
}
