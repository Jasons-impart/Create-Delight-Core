package io.github.jasonsimpart.compat.createaddition;

import com.mrh0.createaddition.blocks.connector.ConnectorType;
import com.mrh0.createaddition.blocks.connector.base.AbstractConnectorBlock;
import com.mrh0.createaddition.blocks.connector.base.AbstractConnectorBlockEntity;
import com.mrh0.createaddition.energy.network.EnergyNetwork;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.List;

public class SuperconductingConnectorBlockEntity extends AbstractConnectorBlockEntity {
    private static final float OFFSET_HEIGHT = 1.0f;
    public static final Vec3 OFFSET_DOWN = new Vec3(0.0d, -OFFSET_HEIGHT / 16.0d, 0.0d);
    public static final Vec3 OFFSET_UP = new Vec3(0.0d, OFFSET_HEIGHT / 16.0d, 0.0d);
    public static final Vec3 OFFSET_NORTH = new Vec3(0.0d, 0.0d, -OFFSET_HEIGHT / 16.0d);
    public static final Vec3 OFFSET_WEST = new Vec3(-OFFSET_HEIGHT / 16.0d, 0.0d, 0.0d);
    public static final Vec3 OFFSET_SOUTH = new Vec3(0.0d, 0.0d, OFFSET_HEIGHT / 16.0d);
    public static final Vec3 OFFSET_EAST = new Vec3(OFFSET_HEIGHT / 16.0d, 0.0d, 0.0d);

    public SuperconductingConnectorBlockEntity(BlockEntityType<?> blockEntityTypeIn, BlockPos pos, BlockState state) {
        super(blockEntityTypeIn, pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                SuperconductingCompat.SUPERCONDUCTING_CONNECTOR_BE.get(),
                (be, context) -> be.internal
        );
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> list) {
    }

    @Override
    public int getMaxIn() {
        return SuperconductingCompat.MAX_TRANSFER;
    }

    @Override
    public int getMaxOut() {
        return SuperconductingCompat.MAX_TRANSFER;
    }

    @Override
    public int getCapacity() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getNodeCount() {
        return SuperconductingCompat.NODE_COUNT;
    }

    @Override
    public Vec3 getNodeOffset(int node) {
        return switch (getBlockState().getValue(AbstractConnectorBlock.FACING)) {
            case DOWN -> OFFSET_DOWN;
            case UP -> OFFSET_UP;
            case NORTH -> OFFSET_NORTH;
            case WEST -> OFFSET_WEST;
            case SOUTH -> OFFSET_SOUTH;
            case EAST -> OFFSET_EAST;
        };
    }

    @Override
    public ConnectorType getConnectorType() {
        return SuperconductingCompat.superconductingConnectorType();
    }

    @Override
    public void setNetwork(int node, EnergyNetwork network) {
        super.setNetwork(node, network);
        if (network instanceof SuperconductingEnergyNetwork sc) {
            sc.createdelightcore$markSuperconducting();
        }
    }

    @Override
    public int getMaxWireLength() {
        return SuperconductingCompat.MAX_WIRE_LENGTH;
    }
}
