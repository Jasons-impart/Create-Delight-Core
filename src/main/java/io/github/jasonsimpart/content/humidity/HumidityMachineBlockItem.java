package io.github.jasonsimpart.content.humidity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * 1.20.1 的 Forge 在 Block 上提供了 appendHoverText 扩展点，NeoForge 1.21.1 已经移除了它，
 * 水汽机的两行说明因此改挂到 BlockItem 上。
 */
public class HumidityMachineBlockItem extends BlockItem {
    private final boolean dryer;

    public HumidityMachineBlockItem(Block block, Properties properties, boolean dryer) {
        super(block, properties);
        this.dryer = dryer;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("createdelightcore.humidity." + (dryer ? "dryer" : "sprinkler"))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("createdelightcore.humidity." + (dryer ? "dryer_range" : "sprinkler_range"))
                .withStyle(ChatFormatting.GRAY));
    }
}
