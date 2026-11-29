package io.github.jasonsimpart.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.21.1 的物品/流体 NBT 读写都需要 {@link HolderLookup.Provider}。
 * <p>
 * 部分存档逻辑（例如酒馆木桶的批次数据）发生在没有 Level 引用的地方，
 * 这里统一从当前运行的服务端取注册表视图，避免为每个 save/load 方法加参数。
 */
public final class RegistryAccessHolder {

    private RegistryAccessHolder() {
    }

    public static net.minecraft.core.RegistryAccess getAccess() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new IllegalStateException("Registry access is not available before the server starts");
        }
        return server.registryAccess();
    }

    public static HolderLookup.Provider get() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new IllegalStateException("Registry access is not available before the server starts");
        }
        return server.registryAccess();
    }
}
