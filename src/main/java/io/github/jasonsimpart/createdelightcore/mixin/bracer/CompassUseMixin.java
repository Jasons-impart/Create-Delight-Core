package io.github.jasonsimpart.createdelightcore.mixin.bracer;

import io.github.jasonsimpart.createdelightcore.content.bracer.SearchCompass;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Group;

@Pseudo
@Mixin(targets = {"com.chaosthedude.naturescompass.items.NaturesCompassItem",
        "com.chaosthedude.explorerscompass.items.ExplorersCompassItem"}, remap = false)
public abstract class CompassUseMixin {
    // Optional targets are not on the compiler classpath. Match Forge runtime and official dev names.
    @Group(name = "cdc$hand", min = 1)
    @Redirect(method = "m_7203_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;m_21120_(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc$handRuntime(Player player, InteractionHand hand) {
        return SearchCompass.hand(player, hand);
    }

    @Group(name = "cdc$hand", min = 1)
    @Redirect(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack cdc$handDev(Player player, InteractionHand hand) {
        return SearchCompass.hand(player, hand);
    }
}
