package io.github.jasonsimpart.createdelightcore.content.bracer;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Bridge for Nature's Compass and Explorer's Compass without changing either inventory slot. */
public final class SearchCompass {
    private record Use(Player player, ItemStack tool) {}
    private static final ThreadLocal<Use> CURRENT = new ThreadLocal<>();

    private static ItemStack resolve(Player player, ItemStack charm, Item expected) {
        if (charm.isEmpty() || player.isSpectator() || BracerEvents.isPaused(player)) return ItemStack.EMPTY;
        String id = Bracer.selected(charm);
        var definition = Bracer.available(player.level(), charm).stream()
                .filter(t -> t.gui() && t.selectable() && t.ability().equals(id)).findFirst().orElse(null);
        if (definition == null) return ItemStack.EMPTY;
        String key = String.valueOf(ForgeRegistries.ITEMS.getKey(definition.icon()));
        var stored = Bracer.data(charm).getCompound("AbilityData").getCompound(id);
        if (!key.equals(stored.getString("id"))) return ItemStack.EMPTY;
        ItemStack tool = ItemStack.of(stored);
        if (tool.isEmpty() || (expected != null && !tool.is(expected))
                || !key.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(tool.getItem())))) return ItemStack.EMPTY;
        // Both mods retain this stack across worker ticks. Share only its nested tag on
        // the server so progress, PrevPos and the final coordinates reach Curios sync.
        if (!player.level().isClientSide) {
            // Both ItemUtils.verifyNBT implementations replace an empty tag.
            // Start at INACTIVE before sharing it, so subsequent worker writes stay attached.
            var tag = stored.getCompound("tag");
            if (tag.isEmpty()) tag.putInt("State", 0);
            stored.put("tag", tag);
            tool.setTag(tag);
        }
        return tool;
    }

    public static ItemStack lookup(Player player, Item item) {
        if (player == null) return ItemStack.EMPTY;
        Use use = CURRENT.get();
        if (use != null && use.player == player && use.tool.is(item)) return use.tool;
        // Outside use(), client lookups belong to the original held-item overlays.
        // Leave those to real hands. Bracer compasses have their own compact HUD.
        if (player.level().isClientSide) return ItemStack.EMPTY;
        return resolve(player, BracerEvents.equipped(player), item);
    }

    public static ItemStack hand(Player player, InteractionHand hand) {
        Use use = CURRENT.get();
        return use != null && use.player == player && hand == InteractionHand.MAIN_HAND
                ? use.tool : player.getItemInHand(hand);
    }

    static boolean use(Player player, ItemStack charm) {
        ItemStack tool = resolve(player, charm, null);
        if (tool.isEmpty() || CURRENT.get() != null) return false;
        if (!player.isCrouching()) {
            try {
                if ((boolean) tool.getItem().getClass().getMethod("isBroken", ItemStack.class).invoke(tool.getItem(), tool))
                    return false;
            } catch (ReflectiveOperationException e) {
                io.github.jasonsimpart.createdelightcore.CreateDelightCore.LOGGER.error("Cannot check compass durability", e);
                return false;
            }
        }
        CURRENT.set(new Use(player, tool));
        try {
            tool.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            return true;
        } finally {
            CURRENT.remove();
        }
    }
}
