package io.github.jasonsimpart.registry;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.quality.harvest.LifeMatterInjectorBlockEntity;
import io.github.jasonsimpart.content.quality.harvest.QualityHarvestControllerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateDelightCore.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QualityHarvestControllerBlockEntity>> QUALITY_HARVEST_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("quality_harvest_controller", () -> BlockEntityType.Builder
                    .of(QualityHarvestControllerBlockEntity::new, ModBlocks.QUALITY_HARVEST_CONTROLLER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LifeMatterInjectorBlockEntity>> LIFE_MATTER_INJECTOR =
            BLOCK_ENTITY_TYPES.register("life_matter_injector", () -> BlockEntityType.Builder
                    .of(LifeMatterInjectorBlockEntity::new, ModBlocks.LIFE_MATTER_INJECTOR.get())
                    .build(null));

    // ===== 1.20.1 移植：湿控与冷藏 =====

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.humidity.HumidityMachineBlockEntity>> HUMIDITY_MACHINE =
            BLOCK_ENTITY_TYPES.register("humidity_machine", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.humidity.HumidityMachineBlockEntity::new,
                            ModBlocks.SPRINKLER.get(), ModBlocks.DRYER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.humidity.SmartHumidityRegulatorBlockEntity>> SMART_HUMIDITY_REGULATOR =
            BLOCK_ENTITY_TYPES.register("smart_humidity_regulator", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.humidity.SmartHumidityRegulatorBlockEntity::new,
                            ModBlocks.SMART_HUMIDITY_REGULATOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.cooler.SnowmanCoolerBlockEntity>> SNOWMAN_COOLER =
            BLOCK_ENTITY_TYPES.register("snowman_cooler", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.cooler.SnowmanCoolerBlockEntity::new,
                            ModBlocks.SNOWMAN_COOLER.get(), ModBlocks.EMPTY_SNOWMAN_COOLER.get())
                    .build(null));

    // ===== 1.20.1 移植：订单系统 =====

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.order.board.OrderBoardBlockEntity>> ORDER_BOARD =
            BLOCK_ENTITY_TYPES.register("order_board", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.order.board.OrderBoardBlockEntity::new,
                            ModBlocks.ORDER_BOARD.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.order.machine.OrderRequesterBlockEntity>> ORDER_REQUESTER =
            BLOCK_ENTITY_TYPES.register("order_requester", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.order.machine.OrderRequesterBlockEntity::new,
                            ModBlocks.ORDER_REQUESTER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.jasonsimpart.content.order.supply.SupplyCommissionBlockEntity>> SUPPLY_COMMISSION_TABLE =
            BLOCK_ENTITY_TYPES.register("supply_commission_table", () -> BlockEntityType.Builder
                    .of(io.github.jasonsimpart.content.order.supply.SupplyCommissionBlockEntity::new,
                            ModBlocks.SUPPLY_COMMISSION_TABLE.get())
                    .build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
