package io.github.jasonsimpart.content.humidity;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;
import java.util.List;

public class SmartHumidityRegulatorBlockEntity extends KineticBlockEntity {
    public static final int WATER_PER_TICK = 5;
    public static final int LEVEL_COUNT = 5;
    public static final int GUI_LEVEL_SPACING = 16;
    private final FluidTank tank = new FluidTank(1000, fluid -> fluid.getFluid() == Fluids.WATER) {
        @Override protected void onContentsChanged() { notifyUpdate(); }
    };
    private final IFluidHandler waterInlet = new IFluidHandler() {
        @Override public int getTanks() { return tank.getTanks(); }
        @Override public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int index) { return tank.getFluidInTank(index); }
        @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
        @Override public boolean isFluidValid(int index, net.neoforged.neoforge.fluids.FluidStack fluid) { return tank.isFluidValid(index, fluid); }
        @Override public int fill(net.neoforged.neoforge.fluids.FluidStack fluid, FluidAction action) { return tank.fill(fluid, action); }
        @Override public net.neoforged.neoforge.fluids.FluidStack drain(net.neoforged.neoforge.fluids.FluidStack fluid, FluidAction action) {
            return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        }
        @Override public net.neoforged.neoforge.fluids.FluidStack drain(int amount, FluidAction action) {
            return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
        }
    };
    public ScrollValueBehaviour targetHumidity;
    // 0: stopped; 2: simultaneous water spray and dehumidification effects.
    private int operatingMode;
    public SmartHumidityRegulatorBlockEntity(BlockPos pos, BlockState state) {
        this(io.github.jasonsimpart.registry.ModBlockEntities.SMART_HUMIDITY_REGULATOR.get(), pos, state);
    }

    public SmartHumidityRegulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static Component humidityName(int value) {
        String[] names = {"arid", "dry", "average", "moist", "humid"};
        return Component.translatable("createdelightcore.humidity.level." + names[Mth.clamp(value, 0, LEVEL_COUNT - 1)]);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        targetHumidity = new ScrollValueBehaviour(Component.translatable("createdelightcore.humidity.regulator.target"),
                this, new HumidityValueBox()) {
            @Override public ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
                return new ValueSettingsBoard(label, (LEVEL_COUNT - 1) * GUI_LEVEL_SPACING, GUI_LEVEL_SPACING,
                        List.of(Component.translatable("createdelightcore.humidity.regulator.humidity")),
                        new ValueSettingsFormatter(settings -> humidityName(guiHumidity(settings.value())).copy()));
            }

            @Override public ValueSettings getValueSettings() {
                return new ValueSettings(0, getTargetHumidity() * GUI_LEVEL_SPACING);
            }

            @Override public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
                int selected = guiHumidity(settings.value());
                if (getValue() == selected) return;
                setValue(selected);
                playFeedbackSound(this);
            }

            @Override public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hit) {
                if (!new HumidityValueBox().fromSide(side).testHit(getWorld(), getPos(), getBlockState(),
                    hit.getLocation().subtract(Vec3.atLowerCornerOf(getPos())))) return;
                if (getWorld().isClientSide)
                    SmartHumidityRegulatorClient.open(this, hit, player);
            }
        };
        targetHumidity.between(0, LEVEL_COUNT - 1).withFormatter(value -> humidityName(value).getString());
        targetHumidity.value = 2;
        // Geometry does not change when a player selects a new target.
        targetHumidity.withCallback(value -> operatingMode = 0);
        behaviours.add(targetHumidity);
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = 16;
        return lastStressApplied;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server) || !OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) return;
        operatingMode = Math.abs(getSpeed()) >= 16 && !isOverStressed() && hasWater() ? 2 : 0;
        if (operatingMode != 0) tank.drain(WATER_PER_TICK, IFluidHandler.FluidAction.EXECUTE);
        SmartHumidityRegulatorSeasonCompat.update(server, this, operatingMode != 0);
        if (operatingMode != 0) {
            // Match the existing sprinkler and dryer, including their particle cadence.
            if (server.getGameTime() % 40 == 0)
                server.sendParticles(ParticleTypes.FALLING_WATER, worldPosition.getX() + .5,
                    worldPosition.getY() - .1, worldPosition.getZ() + .5, 20, .4, .2, .4, .02);
            if (server.getGameTime() % 60 == 0)
                server.sendParticles(ParticleTypes.POOF, worldPosition.getX() + .5,
                    worldPosition.getY() - .1, worldPosition.getZ() + .5, 3, .4, .2, .4, .02);
        }
    }

    public int getTargetHumidity() { return Mth.clamp(targetHumidity.getValue(), 0, LEVEL_COUNT - 1); }
    public boolean hasWater() { return tank.getFluidAmount() >= WATER_PER_TICK; }
    public int getOperatingMode() { return operatingMode; }

    private void stopRegulating() {
        if (level instanceof ServerLevel server && OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS))
            SmartHumidityRegulatorSeasonCompat.remove(server, this);
        operatingMode = 0;
    }

    @Override public void remove() { stopRegulating(); super.remove(); }
    @Override public void onChunkUnloaded() { stopRegulating(); super.onChunkUnloaded(); }

    @Override protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Water", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.readFromNBT(registries, tag.getCompound("Water"));
        if (targetHumidity != null) targetHumidity.value = Mth.clamp(targetHumidity.value, 0, LEVEL_COUNT - 1);
    }

    /** 供 RegisterCapabilitiesEvent 取用：仅从上表面（或未指定面）暴露进水口。 */
    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        return (side == Direction.UP || side == null) ? waterInlet : null;
    }

    public static int guiHumidity(int value) {
        return Mth.clamp(Math.round(value / (float) GUI_LEVEL_SPACING), 0, LEVEL_COUNT - 1);
    }

    private static class HumidityValueBox extends ValueBoxTransform.Sided {
        @Override protected Vec3 getSouthLocation() { return new Vec3(.5, .5, 1); }
        @Override protected boolean isSideActive(BlockState state, Direction side) { return side == Direction.DOWN; }

        @Override
        public void rotate(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state,
                           com.mojang.blaze3d.vertex.PoseStack poseStack) {
            if (getSide() == Direction.DOWN)
                SmartHumidityRegulatorClient.rotateBottomLabel(poseStack);
            super.rotate(level, pos, state, poseStack);
            // Create's TextValueBox leaves its fitted text centered at (1.5, 2.25)
            // in font coordinates. Compensate in the rotated plane before scaling.
            if (getSide() == Direction.DOWN) {
                double fontScale = getScale() * getFontScale();
                poseStack.translate(1.5 * fontScale, 2.25 * fontScale, 0);
            }
        }

    }
}
