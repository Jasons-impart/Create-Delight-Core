package io.github.jasonsimpart.compat.createaddition;

import com.mrh0.createaddition.blocks.connector.base.ConnectorRenderer;
import com.tterrag.registrate.builders.BlockEntityBuilder;

/**
 * Holds the connector BER supplier. This class is not a {@code @Mixin}, so Mixin never
 * inspects {@code BlockEntityRendererProvider$Context} on the dedicated server.
 * Registrate only invokes the outer {@code NonNullSupplier} on {@code Dist.CLIENT}.
 */
public final class SuperconductingClientCompat {
    private SuperconductingClientCompat() {
    }

    public static void attachConnectorRenderer(
            BlockEntityBuilder<SuperconductingConnectorBlockEntity, ?> builder
    ) {
        builder.renderer(() -> ConnectorRenderer::new);
    }
}
