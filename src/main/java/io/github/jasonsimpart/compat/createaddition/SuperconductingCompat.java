package io.github.jasonsimpart.compat.createaddition;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.blocks.connector.ConnectorType;
import com.mrh0.createaddition.energy.NodeMovementBehaviour;
import com.mrh0.createaddition.energy.WireConnectResult;
import com.mrh0.createaddition.energy.WireType;
import com.mrh0.createaddition.item.WireSpool;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.builders.BlockEntityBuilder;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.item.Item;

import java.util.Arrays;

public final class SuperconductingCompat {
    public static final int MAX_TRANSFER = Integer.MAX_VALUE;
    public static final int NODE_COUNT = 16;
    public static final int MAX_WIRE_LENGTH = 128;
    public static final int RGB_RED = 134;
    public static final int RGB_GREEN = 146;
    public static final int RGB_BLUE = 252;

    public static ConnectorType CONNECTOR_TYPE_SUPERCONDUCTING;
    public static WireType WIRE_TYPE_SUPERCONDUCTING;
    public static WireConnectResult WIRE_CONNECT_RESULT_REQUIRES_SUPERCONDUCTING;
    public static BlockEntry<SuperconductingConnectorBlock> SUPERCONDUCTING_CONNECTOR;
    public static BlockEntityEntry<SuperconductingConnectorBlockEntity> SUPERCONDUCTING_CONNECTOR_BE;
    public static ItemEntry<Item> SUPERCONDUCTING_WIRE;
    public static ItemEntry<WireSpool> SUPERCONDUCTING_SPOOL;

    private SuperconductingCompat() {
    }

    public static void registerBlocks() {
        CreateAddition.REGISTRATE.setCreativeTab(CreateAddition.MAIN_TAB);
        SUPERCONDUCTING_CONNECTOR = CreateAddition.REGISTRATE
                .block("superconducting_connector", SuperconductingConnectorBlock::new)
                .initialProperties(SharedProperties::stone)
                .properties(p -> p.noOcclusion())
                .onRegister(MovementBehaviour.movementBehaviour(new NodeMovementBehaviour()))
                .item()
                .build()
                .register();
    }

    public static void registerItems() {
        CreateAddition.REGISTRATE.setCreativeTab(CreateAddition.MAIN_TAB);
        SUPERCONDUCTING_WIRE = CreateAddition.REGISTRATE
                .item("superconducting_wire", Item::new)
                .register();
        SUPERCONDUCTING_SPOOL = CreateAddition.REGISTRATE
                .item("superconducting_spool", WireSpool::new)
                .properties(properties -> properties.stacksTo(16))
                .register();
    }

    public static void registerBlockEntities() {
        BlockEntityBuilder<SuperconductingConnectorBlockEntity, ?> builder = CreateAddition.REGISTRATE
                .blockEntity("superconducting_connector", SuperconductingConnectorBlockEntity::new)
                .validBlocks(SUPERCONDUCTING_CONNECTOR);
        SuperconductingClientCompat.attachConnectorRenderer(builder);
        SUPERCONDUCTING_CONNECTOR_BE = builder.register();
    }

    public static ConnectorType superconductingConnectorType() {
        if (CONNECTOR_TYPE_SUPERCONDUCTING == null) {
            ConnectorType.values();
        }
        return CONNECTOR_TYPE_SUPERCONDUCTING;
    }

    public static WireType superconductingWireType() {
        if (WIRE_TYPE_SUPERCONDUCTING == null) {
            WireType.values();
        }
        return WIRE_TYPE_SUPERCONDUCTING;
    }

    public static WireConnectResult requiresSuperconductingResult() {
        if (WIRE_CONNECT_RESULT_REQUIRES_SUPERCONDUCTING == null) {
            WireConnectResult.values();
        }
        return WIRE_CONNECT_RESULT_REQUIRES_SUPERCONDUCTING;
    }

    public static int saturatedAdd(int a, int b) {
        return saturateToInt((long) a + (long) b);
    }

    public static int saturateToInt(long value) {
        if (value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (value < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return (int) value;
    }

    public static int clampToNonNegativeInt(long value) {
        if (value <= 0L) {
            return 0;
        }
        if (value >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) value;
    }

    public static <E extends Enum<E>> E[] appendValue(E[] values, E extra) {
        E[] expanded = Arrays.copyOf(values, values.length + 1);
        expanded[values.length] = extra;
        return expanded;
    }
}
