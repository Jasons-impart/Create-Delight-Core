package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.blocks.connector.ConnectorType;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.WireConnectResult;
import com.mrh0.createaddition.energy.WireType;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IWireNode.class, remap = false)
public interface IWireNodeMixin {
    @Inject(
            method = "connect",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mrh0/createaddition/energy/IWireNode;setNode(IILnet/minecraft/core/BlockPos;Lcom/mrh0/createaddition/energy/WireType;)V",
                    ordinal = 0
            ),
            cancellable = true
    )
    private static void createdelightcore$requireSuperconductingPair(
            Level level,
            BlockPos pos1,
            int nodeIndex1,
            BlockPos pos2,
            int nodeIndex2,
            WireType type,
            CallbackInfoReturnable<WireConnectResult> cir
    ) {
        IWireNode node1 = IWireNode.getWireNode(level, pos1);
        IWireNode node2 = IWireNode.getWireNode(level, pos2);
        if (node1 == null || node2 == null) {
            return;
        }
        ConnectorType scConn = SuperconductingCompat.superconductingConnectorType();
        WireType scWire = SuperconductingCompat.superconductingWireType();
        if (scConn == null || scWire == null) {
            cir.setReturnValue(SuperconductingCompat.requiresSuperconductingResult());
            return;
        }
        boolean involved = node1.getConnectorType() == scConn
                || node2.getConnectorType() == scConn
                || type == scWire;
        boolean valid = node1.getConnectorType() == scConn
                && node2.getConnectorType() == scConn
                && type == scWire;
        if (involved && !valid) {
            cir.setReturnValue(SuperconductingCompat.requiresSuperconductingResult());
        }
    }
}
