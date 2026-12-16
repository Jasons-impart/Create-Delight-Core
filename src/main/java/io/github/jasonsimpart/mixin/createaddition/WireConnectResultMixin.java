package io.github.jasonsimpart.mixin.createaddition;

import com.mrh0.createaddition.energy.WireConnectResult;
import io.github.jasonsimpart.compat.createaddition.SuperconductingCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WireConnectResult.class, remap = false)
public abstract class WireConnectResultMixin {
    @Shadow
    @Final
    @Mutable
    private static WireConnectResult[] $VALUES;

    @Invoker("<init>")
    private static WireConnectResult createdelightcore$invokeInit(String enumName, int ordinal, Component message) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$addRequiresSuperconducting(CallbackInfo ci) {
        WireConnectResult result = createdelightcore$invokeInit(
                "REQUIRES_SUPERCONDUCTING",
                $VALUES.length,
                Component.translatable("statusbar.createaddition.wire.requires_superconducting")
                        .withStyle(ChatFormatting.RED)
        );
        $VALUES = SuperconductingCompat.appendValue($VALUES, result);
        SuperconductingCompat.WIRE_CONNECT_RESULT_REQUIRES_SUPERCONDUCTING = result;
    }
}
