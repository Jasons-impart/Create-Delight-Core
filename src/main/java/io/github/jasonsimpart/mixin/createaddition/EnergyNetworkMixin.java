package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.energy.network.EnergyNetwork;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import io.github.jasonsimpart.compat.createaddition.SuperconductingEnergyNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EnergyNetwork.class, remap = false)
public abstract class EnergyNetworkMixin implements SuperconductingEnergyNetwork {
    @Shadow
    private int inBuff;
    @Shadow
    private int inDemand;
    @Shadow
    private int outBuff;
    @Shadow
    private int outDemand;
    @Shadow
    private int pulled;
    @Shadow
    private int pushed;
    @Shadow
    private int nodeCount;

    @Unique
    private boolean createdelightcore$superconducting;

    @Override
    public void createdelightcore$markSuperconducting() {
        this.createdelightcore$superconducting = true;
    }

    @Override
    public boolean createdelightcore$isSuperconducting() {
        return this.createdelightcore$superconducting;
    }

    @Inject(method = "getMaxBuff", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$getMaxBuff(CallbackInfoReturnable<Integer> cir) {
        if (!this.createdelightcore$superconducting) {
            return;
        }
        long term = (long) this.outDemand + 2L * this.inDemand + 10L;
        long calculated;
        try {
            calculated = Math.multiplyExact((long) this.nodeCount, term);
        } catch (ArithmeticException overflow) {
            calculated = Long.MAX_VALUE;
        }
        cir.setReturnValue(SuperconductingCompat.clampToNonNegativeInt(calculated));
    }

    @Inject(method = "push(IZ)I", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$push(int energy, boolean simulate, CallbackInfoReturnable<Integer> cir) {
        if (!this.createdelightcore$superconducting) {
            return;
        }
        if (energy <= 0) {
            cir.setReturnValue(0);
            return;
        }
        long remaining = (long) ((EnergyNetwork) (Object) this).getMaxBuff() - this.inBuff;
        if (remaining <= 0L) {
            cir.setReturnValue(0);
            return;
        }
        int actual = (int) Math.min((long) energy, remaining);
        if (!simulate) {
            this.inBuff = SuperconductingCompat.saturatedAdd(this.inBuff, actual);
            this.pushed = SuperconductingCompat.saturatedAdd(this.pushed, actual);
        }
        cir.setReturnValue(actual);
    }

    @Inject(method = "demand", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$demand(int demand, CallbackInfoReturnable<Integer> cir) {
        if (!this.createdelightcore$superconducting) {
            return;
        }
        this.inDemand = SuperconductingCompat.saturatedAdd(this.inDemand, demand);
        cir.setReturnValue(demand);
    }

    @Inject(method = "pull(IZ)I", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$pull(int energy, boolean simulate, CallbackInfoReturnable<Integer> cir) {
        if (!this.createdelightcore$superconducting) {
            return;
        }
        if (energy <= 0 || this.outBuff <= 0) {
            cir.setReturnValue(0);
            return;
        }
        int actual = Math.min(energy, this.outBuff);
        if (!simulate) {
            this.outBuff = Math.max(this.outBuff - actual, 0);
            this.pulled = SuperconductingCompat.saturatedAdd(this.pulled, actual);
        }
        cir.setReturnValue(actual);
    }
}
