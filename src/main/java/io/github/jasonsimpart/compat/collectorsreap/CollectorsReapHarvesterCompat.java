package io.github.jasonsimpart.compat.collectorsreap;

import io.github.jasonsimpart.compat.create.FruitBushHarvesterBehaviour;
import net.brdle.collectorsreap.common.block.CRBlocks;

/**
 * 把 Collectors' Reap 的果丛接给动力收割机。单独成类，避免未装该 mod 时被链接。
 */
public final class CollectorsReapHarvesterCompat {
    private CollectorsReapHarvesterCompat() {
    }

    public static void register() {
        FruitBushHarvesterBehaviour behaviour = new FruitBushHarvesterBehaviour();
        com.simibubi.create.api.behaviour.movement.MovementBehaviour.REGISTRY.register(
                CRBlocks.LIME_BUSH.get(), behaviour);
        com.simibubi.create.api.behaviour.movement.MovementBehaviour.REGISTRY.register(
                CRBlocks.POMEGRANATE_BUSH.get(), behaviour);
    }
}
