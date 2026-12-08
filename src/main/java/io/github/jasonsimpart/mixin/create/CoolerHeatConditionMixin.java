// Adapted from Create More Recipes by iglee42 (MIT). See META-INF/licenses/create-more-recipes.txt.
package io.github.jasonsimpart.mixin.create;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import io.github.jasonsimpart.content.cooler.CoolerHeat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Arrays;
import java.util.Locale;

@Mixin(value = HeatCondition.class, remap = false)
public abstract class CoolerHeatConditionMixin {
    @Shadow @Final @Mutable private static HeatCondition[] $VALUES;
    /**
     * Create 6 的 {@code CODEC = StringRepresentable.fromEnum(HeatCondition::values)} 在 {@code <clinit>}
     * 里就把当时那 3 个枚举快照进了 map，我们在 TAIL 追加的 COOLED/FROZEN 它认不出来，
     * 于是 {@code "heat_requirement": "cooled"} 会解析失败。这里重建一个按 {@code $VALUES} 实时查表的 codec。
     */
    @Shadow @Final @Mutable public static Codec<HeatCondition> CODEC;

    @Invoker("<init>")
    private static HeatCondition createdelightcore$newCondition(String name, int ordinal, int color) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void createdelightcore$addCooling(CallbackInfo ci) {
        createdelightcore$append("COOLED", 0x55FFFF);
        createdelightcore$append("FROZEN", 0x5555FF);
        createdelightcore$rebuildCodec();
    }

    @Unique
    private static void createdelightcore$rebuildCodec() {
        CODEC = Codec.STRING.comapFlatMap(name -> {
            String key = name.toLowerCase(Locale.ROOT);
            for (HeatCondition value : $VALUES) {
                if (value.getSerializedName().equals(key)) return DataResult.success(value);
            }
            return DataResult.error(() -> "Unknown heat condition: " + name);
        }, HeatCondition::getSerializedName);
    }

    @Unique
    private static void createdelightcore$append(String name, int color) {
        for (HeatCondition value : $VALUES) if (value.name().equals(name)) return;
        HeatCondition value = createdelightcore$newCondition(name, $VALUES.length, color);
        $VALUES = Arrays.copyOf($VALUES, $VALUES.length + 1);
        $VALUES[$VALUES.length - 1] = value;
    }

    @Inject(method = "testBlazeBurner", at = @At("HEAD"), cancellable = true)
    private void createdelightcore$testCooling(BlazeBurnerBlock.HeatLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (CoolerHeat.isCooling((HeatCondition) (Object) this)) cir.setReturnValue(level == BlazeBurnerBlock.HeatLevel.NONE);
    }
}
