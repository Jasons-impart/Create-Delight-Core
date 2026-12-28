package io.github.jasonsimpart.compat.tetra;

import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.ArrayList;
import java.util.List;

/** Charge-only Forge Energy capability for Tetra modular items. */
public final class TetraChargeCapability {
    public static final ItemEffect CHARGE = ItemEffect.get(CreateDelightCore.MODID + ":charge");
    private static final List<String> MODULAR_ITEM_PATHS = List.of(
            "modular_sword",
            "modular_double",
            "modular_bow",
            "modular_shield",
            "modular_crossbow",
            "modular_single"
    );

    private TetraChargeCapability() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        List<Item> items = new ArrayList<>();
        for (String path : MODULAR_ITEM_PATHS) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("tetra", path)).ifPresent(items::add);
        }
        if (!items.isEmpty()) {
            event.registerItem(Capabilities.EnergyStorage.ITEM, TetraChargeCapability::createStorage, items.toArray(Item[]::new));
        }
    }

    public static IEnergyStorage createStorage(ItemStack stack, Void context) {
        if (!(stack.getItem() instanceof IModularItem item)) {
            return null;
        }
        if (item.getEffectLevel(stack, CHARGE) <= 0) {
            return null;
        }
        return new ChargeOnlyEnergyStorage(stack, item);
    }

    private static final class ChargeOnlyEnergyStorage implements IEnergyStorage {
        private final ItemStack stack;
        private final IModularItem item;

        private ChargeOnlyEnergyStorage(ItemStack stack, IModularItem item) {
            this.stack = stack;
            this.item = item;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (item.getEffectLevel(stack, CHARGE) <= 0) {
                return 0;
            }
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if (simulate) {
                CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
                return TetraChargeMath.receive(tag, maxReceive, true);
            }
            int[] received = {0};
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> received[0] = TetraChargeMath.receive(tag, maxReceive, false));
            return received[0];
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            return data == null ? 0 : TetraChargeMath.getEnergy(data.getUnsafe());
        }

        @Override
        public int getMaxEnergyStored() {
            return TetraChargeMath.CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
