package io.github.jasonsimpart.content.humidity;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

public class HumidityMachineBlockEntity extends KineticBlockEntity {
    private final FluidTank tank = new FluidTank(1000, fluid -> fluid.getFluid() == Fluids.WATER) {
        @Override
        protected void onContentsChanged() {
            notifyUpdate();
        }
    };
    private int remainingTicks;
    private BlockPos humidityCenter;
    private Object humidityProvider;

    public HumidityMachineBlockEntity(BlockPos pos, BlockState state) {
        this(io.github.jasonsimpart.registry.ModBlockEntities.HUMIDITY_MACHINE.get(), pos, state);
    }

    public HumidityMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean isDryer() {
        return ((HumidityMachineBlock) getBlockState().getBlock()).isDryer();
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = isDryer() ? 1 : 0;
        return lastStressApplied;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel) || !OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            return;
        }
        BlockPos center = isDryer() ? worldPosition : findHumidityCenter();
        if (center == null) {
            stopHumidity();
            return;
        }
        boolean active;
        if (isDryer()) {
            active = Math.abs(getSpeed()) > 8;
        } else {
            if (remainingTicks == 0 && tank.getFluidAmount() >= 500) {
                tank.drain(500, IFluidHandler.FluidAction.EXECUTE);
                remainingTicks = 100;
            }
            active = remainingTicks > 0;
            if (active) {
                remainingTicks--;
                setChanged();
            }
        }
        if (!active) {
            stopHumidity();
            return;
        }
        if (!center.equals(humidityCenter)) {
            stopHumidity();
            humidityCenter = center;
        }
        if (humidityProvider == null || serverLevel.getGameTime() % 20 == 0) {
            humidityProvider = HumiditySeasonCompat.refresh(serverLevel, humidityCenter,
                    isDryer() ? -1 : 1, humidityProvider);
        }
        if (serverLevel.getGameTime() % (isDryer() ? 60 : 40) == 0) {
            serverLevel.sendParticles(isDryer() ? ParticleTypes.POOF : ParticleTypes.FALLING_WATER,
                    worldPosition.getX() + 0.5, worldPosition.getY() - 0.1,
                    worldPosition.getZ() + 0.5, isDryer() ? 3 : 20, 0.4, 0.2, 0.4, 0.02);
        }
    }

    @Nullable
    private BlockPos findHumidityCenter() {
        for (int distance = 1; distance <= 10; distance++) {
            BlockPos candidate = worldPosition.below(distance);
            if (candidate.getY() < level.getMinBuildHeight()) {
                break;
            }
            if (!level.getBlockState(candidate).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    private void stopHumidity() {
        if (humidityCenter != null && level instanceof ServerLevel serverLevel
                && OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            HumiditySeasonCompat.remove(serverLevel, humidityCenter, humidityProvider);
        }
        humidityCenter = null;
        humidityProvider = null;
    }

    @Override
    public void remove() {
        stopHumidity();
        super.remove();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Water", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("RemainingTicks", remainingTicks);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.readFromNBT(registries, tag.getCompound("Water"));
        remainingTicks = Math.max(0, Math.min(100, tag.getInt("RemainingTicks")));
    }

    /** 供 RegisterCapabilitiesEvent 取用：干燥机不对外暴露流体。 */
    @Nullable
    public IFluidHandler getFluidHandler() {
        return isDryer() ? null : tank;
    }
}
