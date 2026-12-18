package io.github.jasonsimpart.content.order.machine;

import io.github.jasonsimpart.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class OrderRequesterMenu extends OrderMachineMenu {
    public OrderRequesterMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        super(ModMenus.ORDER_REQUESTER.get(), containerId, playerInventory, data);
    }

    public OrderRequesterMenu(MenuType<OrderRequesterMenu> type, int containerId, Inventory playerInventory,
                              FriendlyByteBuf data) {
        super(type, containerId, playerInventory, data);
    }

    public OrderRequesterMenu(int containerId, Inventory playerInventory, OrderRequesterBlockEntity blockEntity) {
        super(ModMenus.ORDER_REQUESTER.get(), containerId, playerInventory, blockEntity);
    }
}
