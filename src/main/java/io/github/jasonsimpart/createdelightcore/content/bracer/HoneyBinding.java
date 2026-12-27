package io.github.jasonsimpart.createdelightcore.content.bracer;

import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import java.util.concurrent.CompletableFuture;

final class HoneyBinding {
    private static final String MOD = "the_bumblezone";
    private static final ResourceLocation ITEM = new ResourceLocation(MOD, "honey_compass");
    private static final ResourceLocation REALM = new ResourceLocation(MOD, MOD);
    private static final TagKey<Structure> TARGETS = TagKey.create(Registries.STRUCTURE,
            new ResourceLocation(MOD, "honey_compass/default_locating"));
    // Only touched on the server thread. A hive click supersedes a pending locate.
    private static final Map<ServerPlayer, UUID> pending = new WeakHashMap<>();

    static boolean inRealm(Level level) {
        return REALM.equals(level.dimension().location());
    }

    static boolean active(Player player, ItemStack stack) {
        if (!Bracer.active(player, stack, "bumblezone_honey")) return false;
        ItemStack tool = Bracer.tool(stack, Bracer.selected(stack));
        return ITEM.equals(ForgeRegistries.ITEMS.getKey(tool.getItem()))
                && !(tool.hasTag() && tool.getTag().getBoolean("Locked"));
    }

    // The Bumblezone is optional. Use its own hive filters, NBT writers and async locator
    // without invoking Item.use, which would read or replace the actual main-hand stack.
    static boolean use(Player player, ItemStack stack, BlockPos clicked) {
        Level level = player.level();
        try {
            Class<?> api = Class.forName("com.telepathicgrunt.the_bumblezone.items.HoneyCompass");
            BlockState state = clicked == null ? null : level.getBlockState(clicked);
            boolean hive = state != null && (boolean) api.getMethod("isValidBeeHive", BlockState.class).invoke(null, state);
            if (!hive && !inRealm(level)) return false;
            if (!(player instanceof ServerPlayer server)) return true;
            if (hive) {
                pending.remove(server);
                bind(api, server, stack, clicked, state.getBlock());
            } else if (!pending.containsKey(server)) {
                locate(api, server, stack);
            }
            return true;
        } catch (ReflectiveOperationException e) {
            CreateDelightCore.LOGGER.error("Honey compass integration failed", e);
            return false;
        }
    }

    private static void locate(Class<?> api, ServerPlayer player, ItemStack stack) throws ReflectiveOperationException {
        ServerLevel level = player.serverLevel();
        UUID identity = Bracer.data(stack).getUUID("Identity");
        Object task = Class.forName("com.telepathicgrunt.the_bumblezone.utils.ThreadExecutor")
                .getMethod("locate", ServerLevel.class, TagKey.class, BlockPos.class, int.class, boolean.class)
                .invoke(null, level, TARGETS, player.blockPosition(), 100, false);
        UUID token = UUID.randomUUID();
        pending.put(player, token);
        try {
            var future = (CompletableFuture<?>) task.getClass().getMethod("completableFuture").invoke(task);
            future.whenCompleteAsync((result, error) -> {
                if (!pending.remove(player, token) || player.isRemoved() || player.level() != level) return;
                ItemStack current = BracerEvents.equipped(player);
                var data = Bracer.data(current);
                if (!data.hasUUID("Identity") || !identity.equals(data.getUUID("Identity")) || !active(player, current)) return;
                if (!(result instanceof BlockPos pos)) {
                    if (error != null) CreateDelightCore.LOGGER.warn("Honey compass search failed", error);
                    player.displayClientMessage(Component.translatable("item.the_bumblezone.honey_compass_structure_failed"), true);
                    return;
                }
                try {
                    bind(api, player, current, pos, null);
                } catch (ReflectiveOperationException e) {
                    CreateDelightCore.LOGGER.error("Cannot save honey compass target", e);
                }
            }, level.getServer());
        } catch (ReflectiveOperationException e) {
            pending.remove(player, token);
            throw e;
        }
    }

    private static void bind(Class<?> api, ServerPlayer player, ItemStack stack, BlockPos pos, Block block)
            throws ReflectiveOperationException {
        ItemStack tool = Bracer.tool(stack, Bracer.selected(stack));
        CompoundTag tag = tool.getOrCreateTag();
        Level level = player.level();
        if (block == null) {
            api.getMethod("addFoundStructureLocation", ResourceKey.class, BlockPos.class, CompoundTag.class)
                    .invoke(null, level.dimension(), pos, tag);
        } else {
            api.getMethod("addBlockTags", ResourceKey.class, BlockPos.class, CompoundTag.class, Block.class)
                    .invoke(null, level.dimension(), pos, tag, block);
        }
        Bracer.install(stack, Bracer.selected(stack), tool);
        var sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(MOD,
                "item.the_bumblezone.honey_compass." + (block == null ? "structure_lock" : "block_lock")));
        if (sound != null) level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1, 1);
    }
}
