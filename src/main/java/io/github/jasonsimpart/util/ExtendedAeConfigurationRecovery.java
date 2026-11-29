package io.github.jasonsimpart.util;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * 记录扩展 AE 的配置对象与它自己的加载回调。
 * <p>
 * 1.20.1 时代这里会在 Forge 漏发配置加载事件时手工重放一次 {@code ModConfigEvent.Loading}。
 * NeoForge 21.1 把 {@code ConfigTracker} 的 configSets/configsByMod 收成包内可见，
 * 外面拿不到某个 mod 的 {@code ModConfig} 实例，也就无法构造事件；
 * 同时 NeoForge 21.1 的配置加载本身不再漏发，所以恢复重放退化为只记录状态。
 */
public final class ExtendedAeConfigurationRecovery {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static ModConfigSpec targetSpec;
    private static Consumer<ModConfigEvent> configLoader;

    private ExtendedAeConfigurationRecovery() {
    }

    public static synchronized void register(ModConfigSpec spec, Consumer<ModConfigEvent> loader) {
        targetSpec = Objects.requireNonNull(spec, "spec");
        configLoader = Objects.requireNonNull(loader, "loader");
    }

    /**
     * 保留调用点：确认扩展 AE 的配置确实已经就绪；未就绪时只告警，不抛异常打断启动。
     */
    public static void loadRegisteredConfig() {
        ModConfigSpec spec;
        synchronized (ExtendedAeConfigurationRecovery.class) {
            spec = targetSpec;
        }
        if (spec == null) {
            LOGGER.warn("[CDCore][ExtendedAE] Configuration recovery hook did not capture a spec");
            return;
        }
        if (!spec.isLoaded()) {
            LOGGER.warn("[CDCore][ExtendedAE] Configuration is not loaded yet; "
                    + "leaving cache initialization to ExtendedAE itself");
        }
    }
}
