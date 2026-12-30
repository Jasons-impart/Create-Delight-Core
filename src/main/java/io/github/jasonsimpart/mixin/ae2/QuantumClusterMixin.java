package io.github.jasonsimpart.mixin.ae2;

import appeng.api.networking.IGridNode;
import appeng.blockentity.qnb.QuantumBridgeBlockEntity;
import appeng.me.cluster.implementations.QuantumCluster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Destroyed quantum clusters null out {@code center}. ae2wtlib then queries
 * {@code getActionableNode()} through {@code WTMenuHost}/{@code WCTMenu.getGridNode()}
 * and NPEs. Return null instead of dereferencing a missing center or main node.
 */
@Mixin(value = QuantumCluster.class, remap = false)
public abstract class QuantumClusterMixin {
    @Shadow(remap = false)
    private QuantumBridgeBlockEntity center;

    @Inject(method = "getActionableNode", at = @At("HEAD"), cancellable = true, remap = false)
    private void createdelightcore$guardDestroyedCluster(CallbackInfoReturnable<IGridNode> cir) {
        QuantumBridgeBlockEntity center = this.center;
        if (center == null || center.getMainNode() == null) {
            cir.setReturnValue(null);
        }
    }
}
