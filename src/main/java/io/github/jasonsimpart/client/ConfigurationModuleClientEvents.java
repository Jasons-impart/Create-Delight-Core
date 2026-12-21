package io.github.jasonsimpart.client;

import io.github.jasonsimpart.content.configuration.ConfigurationModeSnapshot;
import io.github.jasonsimpart.content.configuration.ConfigurationModuleClientInput;
import io.github.jasonsimpart.content.configuration.ConfigurationModuleItem;
import io.github.jasonsimpart.content.configuration.ConfigurationModuleManager;
import io.github.jasonsimpart.content.configuration.RadialConfigurationMenu;
import net.createmod.catnip.gui.ScreenOpener;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;

/**
 * 1.20.1 {@code eventhandlers.ClientForgeEventHandler} 的 1.21.1 版：
 * 手持配置模块时按开关键打开径向选型菜单。
 */
public final class ConfigurationModuleClientEvents {
    private ConfigurationModuleClientEvents() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ConfigurationModuleClientInput.tick(minecraft);
        Player player = minecraft.player;
        if (player == null || player.isSpectator() || minecraft.screen != null) {
            return;
        }

        InteractionHand hand;
        if (player.getMainHandItem().getItem() instanceof ConfigurationModuleItem) {
            hand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem().getItem() instanceof ConfigurationModuleItem) {
            hand = InteractionHand.OFF_HAND;
        } else {
            return;
        }

        ItemStack stack = player.getItemInHand(hand);
        List<ConfigurationModeSnapshot> modes = ConfigurationModuleManager.getSnapshotAvailableModes(stack);
        if (modes.size() < 2) {
            return;
        }
        if (!ConfigurationModuleClientInput.consumeOpenClick(minecraft)) {
            return;
        }
        ScreenOpener.open(new RadialConfigurationMenu(hand, stack, modes,
                ConfigurationModuleManager.getSnapshotModeId(stack).orElse(null)));
    }
}
