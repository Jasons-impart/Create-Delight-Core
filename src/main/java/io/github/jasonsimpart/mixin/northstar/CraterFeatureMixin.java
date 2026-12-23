package io.github.jasonsimpart.mixin.northstar;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.jasonsimpart.compat.northstar.CraterFeatureGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.lightning.northstar.world.gen.feature.CraterFeature", remap = false)
public abstract class CraterFeatureMixin {
    @WrapOperation(
            method = "placeColumnBelow",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
            ),
            require = 1
    )
    private boolean createdelightcore$placeSupportedCraterFloor(
            WorldGenLevel level,
            BlockPos pos,
            BlockState state,
            int flags,
            Operation<Boolean> original
    ) {
        if (CraterFeatureGuard.shouldSkipUnsupportedFallingBlock(level, pos, state)) {
            return false;
        }

        return original.call(level, pos, state, flags);
    }
}
