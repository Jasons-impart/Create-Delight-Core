package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.yanny.aci.manager.ManagedRegistry;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.manager.AliServerRegistry;
import io.github.jasonsimpart.createdelightcore.compat.ali.AliTradeFallback;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.Item;
import org.apache.commons.lang3.function.TriFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import oshi.util.tuples.Pair;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

@Mixin(value = AliServerRegistry.class, remap = false)
public abstract class AliServerRegistryMixin {
    @Redirect(method = "getItemListing(Lcom/yanny/ali/api/IServerUtils;Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;Lcom/yanny/aci/tooltip/TooltipNode;)Lcom/yanny/ali/api/IDataNode;",
            at = @At(value = "INVOKE", target = "Lcom/yanny/aci/manager/ManagedRegistry;get(Ljava/lang/Object;)Ljava/util/Optional;"),
            require = 1)
    private Optional<TriFunction<IServerUtils, ItemListing, TooltipNode, IDataNode>> createdelightcore$findListing(
            ManagedRegistry<Class<?>, TriFunction<IServerUtils, ItemListing, TooltipNode, IDataNode>> registry, Object type) {
        return createdelightcore$findHandler(registry, (Class<?>) type).or(() -> Optional.of(AliTradeFallback::getItemListing));
    }

    @Redirect(method = "collectItems(Lcom/yanny/ali/api/IServerUtils;Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;)Loshi/util/tuples/Pair;",
            at = @At(value = "INVOKE", target = "Lcom/yanny/aci/manager/ManagedRegistry;get(Ljava/lang/Object;)Ljava/util/Optional;"),
            require = 1)
    private Optional<BiFunction<IServerUtils, ItemListing, Pair<List<Item>, List<Item>>>> createdelightcore$findCollector(
            ManagedRegistry<Class<?>, BiFunction<IServerUtils, ItemListing, Pair<List<Item>, List<Item>>>> registry,
            Object type) {
        return createdelightcore$findHandler(registry, (Class<?>) type).or(() -> Optional.of(AliTradeFallback::collectItems));
    }

    @Unique
    private static <T> Optional<T> createdelightcore$findHandler(ManagedRegistry<Class<?>, T> registry, Class<?> type) {
        for (Class<?> candidate = type; candidate != Object.class; candidate = candidate.getSuperclass()) {
            Optional<T> handler = registry.get(candidate);
            if (handler.isPresent()) {
                return handler;
            }
        }
        return Optional.empty();
    }
}
