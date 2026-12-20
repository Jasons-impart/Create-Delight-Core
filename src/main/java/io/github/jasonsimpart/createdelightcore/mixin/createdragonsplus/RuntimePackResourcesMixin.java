package io.github.jasonsimpart.createdelightcore.mixin.createdragonsplus;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.foundation.pack.DynamicPack;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import plus.dragons.createdragonsplus.data.runtime.RuntimePackResources;

@Mixin(value = RuntimePackResources.class, remap = false)
public abstract class RuntimePackResourcesMixin {
    // CachedOutput 的开发名和 Forge 1.20.1 运行时名。CDP 自身的 put 调用不参与映射。
    @WrapOperation(
            method = {"writeIfNeeded", "m_213871_"},
            at = @At(value = "INVOKE", target = "Lplus/dragons/createdragonsplus/data/runtime/RuntimePackResources;put(Lnet/minecraft/resources/ResourceLocation;[B)Lcom/simibubi/create/foundation/pack/DynamicPack;"),
            remap = false, require = 1, allow = 1)
    private static DynamicPack createdelightcore$serializePackWrite(RuntimePackResources pack,
            ResourceLocation location, byte[] data, Operation<DynamicPack> original) {
        // 多个异步配方任务共用 DynamicPack 的 HashMap。只锁当前包的写入，避免锁住等待任务完成的 join()。
        synchronized (pack) {
            return original.call(pack, location, data);
        }
    }
}
