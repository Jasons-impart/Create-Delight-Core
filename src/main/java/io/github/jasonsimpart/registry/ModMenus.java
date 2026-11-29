package io.github.jasonsimpart.registry;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.order.board.OrderBoardMenu;
import io.github.jasonsimpart.content.order.machine.OrderRequesterMenu;
import io.github.jasonsimpart.content.order.supply.SupplyCommissionMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CreateDelightCore.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<OrderRequesterMenu>> ORDER_REQUESTER =
            MENUS.register("order_requester", () -> IMenuTypeExtension.create(OrderRequesterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<OrderBoardMenu>> ORDER_BOARD =
            MENUS.register("order_board", () -> IMenuTypeExtension.create(OrderBoardMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SupplyCommissionMenu>> SUPPLY_COMMISSION_TABLE =
            MENUS.register("supply_commission_table", () -> IMenuTypeExtension.create(SupplyCommissionMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
