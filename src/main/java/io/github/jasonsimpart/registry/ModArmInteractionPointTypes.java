// Adapted from Create More Recipes by iglee42 (MIT). See META-INF/licenses/create-more-recipes.txt.
package io.github.jasonsimpart.registry;

import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.cooler.SnowmanCoolerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus.Internal;

/**
 * 动力臂交互点：允许动力臂把燃料放进冷藏桶。
 */
public class ModArmInteractionPointTypes {
    @Internal
    public static void init(net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class,
                ModArmInteractionPointTypes::onRegister);
    }

    /**
     * Create 的自定义注册表挂在 BuiltInRegistries 根下，NeoForge 会在 RegisterEvent 结束时统一 freeze，
     * 所以在模组构造器里直接 Registry.register 已经太晚（Registry is already frozen）。
     */
    private static void onRegister(net.neoforged.neoforge.registries.RegisterEvent event) {
        if (!event.getRegistryKey().equals(com.simibubi.create.api.registry.CreateRegistries.ARM_INTERACTION_POINT_TYPE)) {
            return;
        }
        event.register(com.simibubi.create.api.registry.CreateRegistries.ARM_INTERACTION_POINT_TYPE,
                helper -> helper.register(CreateDelightCore.id("snowman_cooler"), new SnowmanCoolerType()));
    }

    public static class SnowmanCoolerType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(ModBlocks.SNOWMAN_COOLER.get());
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new SnowmanCoolerPoint(this, level, pos, state);
        }
    }

    public static class SnowmanCoolerPoint extends AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint {
        public SnowmanCoolerPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        public ItemStack insert(com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity arm, ItemStack stack, boolean simulate) {
            ItemStack input = stack.copy();
            InteractionResultHolder<ItemStack> res =
                    SnowmanCoolerBlock.tryInsert(cachedState, level, pos, input, false, false, simulate);
            ItemStack remainder = res.getObject();
            if (input.isEmpty()) {
                return remainder;
            } else {
                if (!simulate) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder);
                }
                return input;
            }
        }
    }
}
