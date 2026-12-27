package io.github.jasonsimpart.createdelightcore.content.bracer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;
import java.util.UUID;
import java.util.function.Supplier;

public record BracerAction(Type type, UUID identity, String id) {
    public enum Type { SELECT, PAUSE, RESUME, USE_AIR, OFF, USE_COMPASS }

    public static void encode(BracerAction message, FriendlyByteBuf buffer) {
        buffer.writeEnum(message.type);
        buffer.writeUUID(message.identity);
        buffer.writeUtf(message.id, 128);
    }

    public static BracerAction decode(FriendlyByteBuf buffer) {
        return new BracerAction(buffer.readEnum(Type.class), buffer.readUUID(), buffer.readUtf(128));
    }

    public static void handle(BracerAction message, Supplier<NetworkEvent.Context> context) {
        var ctx = context.get();
        var player = ctx.getSender();
        if (player != null && ModList.get().isLoaded("curios")) ctx.enqueueWork(() -> {
            if (message.type == Type.RESUME) {
                BracerEvents.pause(player, false);
                return;
            }
            var stack = BracerEvents.equipped(player);
            var data = Bracer.data(stack);
            if (!data.hasUUID("Identity") || !data.getUUID("Identity").equals(message.identity)) return;
            switch (message.type) {
                case PAUSE -> BracerEvents.pause(player, true);
                case USE_AIR -> BracerEvents.useAir(player, stack);
                case USE_COMPASS -> {
                    if (message.id.equals(Bracer.selected(stack))) SearchCompass.use(player, stack);
                }
                case OFF -> Bracer.disable(stack);
                case SELECT -> {
                    Bracer.available(player.level(), stack).stream()
                            .filter(t -> t.mode() && t.ability().equals(message.id))
                            .findFirst().ifPresent(t -> Bracer.select(stack, t));
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
