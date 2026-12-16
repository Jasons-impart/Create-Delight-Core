package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.blocks.connector.ConnectorType;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ConnectorType.class, remap = false)
public abstract class ConnectorTypeMixin {
    @Shadow
    @Final
    @Mutable
    private static ConnectorType[] $VALUES;

    @Invoker("<init>")
    private static ConnectorType createdelightcore$invokeInit(String enumName, int ordinal, String name) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$addSuperconducting(CallbackInfo ci) {
        ConnectorType superconducting = createdelightcore$invokeInit("Superconducting", $VALUES.length, "superconducting");
        $VALUES = SuperconductingCompat.appendValue($VALUES, superconducting);
        SuperconductingCompat.CONNECTOR_TYPE_SUPERCONDUCTING = superconducting;
    }
}
