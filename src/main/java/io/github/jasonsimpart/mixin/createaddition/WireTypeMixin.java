package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.energy.WireType;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WireType.class, remap = false)
public abstract class WireTypeMixin {
    @Shadow
    @Final
    @Mutable
    private static WireType[] $VALUES;

    @Invoker("<init>")
    private static WireType createdelightcore$invokeInit(
            String enumName,
            int ordinal,
            int id,
            int transfer,
            int r,
            int g,
            int b,
            ItemStack drop,
            ItemStack sourceDrop
    ) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$addSuperconducting(CallbackInfo ci) {
        WireType superconducting = createdelightcore$invokeInit(
                "SUPERCONDUCTING",
                $VALUES.length,
                4,
                Integer.MAX_VALUE,
                SuperconductingCompat.RGB_RED,
                SuperconductingCompat.RGB_GREEN,
                SuperconductingCompat.RGB_BLUE,
                ItemStack.EMPTY,
                ItemStack.EMPTY
        );
        $VALUES = SuperconductingCompat.appendValue($VALUES, superconducting);
        SuperconductingCompat.WIRE_TYPE_SUPERCONDUCTING = superconducting;
    }

    @Inject(method = "fromIndex", at = @At("HEAD"), cancellable = true)
    private static void createdelightcore$fromIndex(int index, CallbackInfoReturnable<WireType> cir) {
        if (index == 4) {
            cir.setReturnValue(SuperconductingCompat.superconductingWireType());
        }
    }

    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void createdelightcore$of(Item item, CallbackInfoReturnable<WireType> cir) {
        if (SuperconductingCompat.SUPERCONDUCTING_SPOOL != null && SuperconductingCompat.SUPERCONDUCTING_SPOOL.is(item)) {
            cir.setReturnValue(SuperconductingCompat.superconductingWireType());
        }
    }

    @Inject(method = "getDrop", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$getDrop(CallbackInfoReturnable<ItemStack> cir) {
        if ((Object) this == SuperconductingCompat.superconductingWireType()
                && SuperconductingCompat.SUPERCONDUCTING_WIRE != null) {
            cir.setReturnValue(SuperconductingCompat.SUPERCONDUCTING_WIRE.asStack(4));
        }
    }

    @Inject(method = "getSourceDrop", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$getSourceDrop(CallbackInfoReturnable<ItemStack> cir) {
        if ((Object) this == SuperconductingCompat.superconductingWireType()
                && SuperconductingCompat.SUPERCONDUCTING_SPOOL != null) {
            cir.setReturnValue(SuperconductingCompat.SUPERCONDUCTING_SPOOL.asStack());
        }
    }
}
