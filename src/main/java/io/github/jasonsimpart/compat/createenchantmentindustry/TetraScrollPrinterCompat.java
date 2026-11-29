package io.github.jasonsimpart.compat.createenchantmentindustry;
import net.minecraft.core.component.DataComponents;

import com.mojang.serialization.DataResult;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;
import plus.dragons.createenchantmentindustry.api.registry.CEIRegistries;
import plus.dragons.createenchantmentindustry.common.fluids.printer.PrinterBlockEntity;
import plus.dragons.createenchantmentindustry.common.fluids.printer.behaviour.PrintingBehaviour;
import plus.dragons.createenchantmentindustry.common.fluids.printer.behaviour.PrintingBehaviourProvider;

import java.util.List;
import java.util.Optional;

/** Adds Tetra's data-bearing rolled scrolls to Create: Enchantment Industry's printer. */
public final class TetraScrollPrinterCompat {
    private static final DeferredRegister<PrintingBehaviourProvider> PRINTING_BEHAVIOURS =
            DeferredRegister.create(CEIRegistries.PRINTING_BEHAVIOUR_PROVIDER, "create_enchantment_industry");
    private static final ResourceLocation SCROLL_ID = ResourceLocation.fromNamespaceAndPath("tetra", "scroll_rolled");
    private static final String DYE_NAMESPACE = "create_dragons_plus";
    private static final String DYE_SUFFIX = "_dye";
    private static final int DYE_COST = 250;

    private TetraScrollPrinterCompat() {
    }

    public static void register(IEventBus modEventBus) {
        PRINTING_BEHAVIOURS.register("tetra_scroll", () -> new PrintingBehaviourProvider(
                PrintingBehaviourProvider.DEFAULT_PRIORITY,
                TetraScrollPrintingBehaviour::create));
        PRINTING_BEHAVIOURS.register(modEventBus);
    }

    private static final class TetraScrollPrintingBehaviour implements PrintingBehaviour {
        private final ItemStack template;

        private TetraScrollPrintingBehaviour(ItemStack template) {
            this.template = template.copy();
        }

        private static Optional<DataResult<PrintingBehaviour>> create(
                Level level, SmartFluidTankBehaviour tank, ItemStack template) {
            if (!isValidScroll(template)) {
                return Optional.empty();
            }
            return Optional.of(DataResult.success(new TetraScrollPrintingBehaviour(template)));
        }

        private static boolean isValidScroll(ItemStack stack) {
            Item scroll = BuiltInRegistries.ITEM.get(SCROLL_ID);
            if (scroll == null || !stack.is(scroll)) {
                return false;
            }

            CompoundTag blockEntityTag = stack.get(DataComponents.CUSTOM_DATA) == null ? null
                    : stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("BlockEntityTag");
            return blockEntityTag != null
                    && blockEntityTag.contains("data", Tag.TAG_LIST)
                    && !blockEntityTag.getList("data", Tag.TAG_COMPOUND).isEmpty();
        }
        /**判断输入流体是否为Create: Dragons Plus 的任意一种染料*/
        private static boolean isCdpDyeFluid(Fluid fluid) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
            if (id == null) {
                return false;
            }
            return DYE_NAMESPACE.equals(id.getNamespace()) && id.getPath().endsWith(DYE_SUFFIX);
        }

        @Override
        public int getRequiredItemCount(Level level, ItemStack stack) {
            return stack.is(Items.PAPER) ? 1 : 0;
        }

        @Override
        public int getRequiredFluidAmount(Level level, ItemStack stack, FluidStack fluidStack) {
            return stack.is(Items.PAPER) && isCdpDyeFluid(fluidStack.getFluid()) ? DYE_COST : 0;
        }

        @Override
        public ItemStack getResult(Level level, ItemStack stack, FluidStack fluidStack) {
            if (!stack.is(Items.PAPER)) {
                return ItemStack.EMPTY;
            }
            ItemStack result = template.copy();
            result.setCount(1);
            return result;
        }
        
        @Override
        public void onFinished(Level level, BlockPos pos, PrinterBlockEntity printer) {
            // Plays the printer completion sound through the normal CEI printer flow.
        }
        
        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            tooltip.add(Component.translatable("create_enchantment_industry.gui.goggles.printing")
                    .withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.translatable(
                            "create_enchantment_industry.gui.goggles.printing.cost",
                            Component.literal(DYE_COST + " mB"))
                    .withStyle(ChatFormatting.GREEN));
            return true;
        }
    }
}
