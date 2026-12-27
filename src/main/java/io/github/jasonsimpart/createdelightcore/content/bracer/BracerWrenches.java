package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class BracerWrenches {
    public static final String CREATE = "create";
    public static final String AE = "forge_wrench";
    public static final String CFMR = "refurbished_furniture";

    private static ItemStack installed(Player player, ItemStack charm, String id) {
        if (player.isSpectator() || BracerEvents.isPaused(player) || !Bracer.WRENCH.equals(Bracer.selected(charm)))
            return ItemStack.EMPTY;
        for (var t : Bracer.definitions(player.level())) {
            if (!t.group().auto() || !(id.equals(AE) ? t.forgeWrench() : t.adapter().equals(id))) continue;
            var tool = Bracer.tool(charm, t.ability());
            if (tool.is(t.icon()) && (!id.equals(AE) || com.simibubi.create.AllTags.AllItemTags.WRENCH.matches(tool)))
                return tool;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack substitute(Player player, String id, ItemStack original) {
        if (player == null) return original;
        var tool = installed(player, BracerEvents.equipped(player), id);
        return tool.isEmpty() ? original : tool;
    }

    public static ItemStack batchHand(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        return hand == InteractionHand.MAIN_HAND ? substitute(player, CREATE, held) : held;
    }

    static InteractionResult block(PlayerInteractEvent.RightClickBlock event, ItemStack charm) {
        var player = event.getEntity();
        for (var tool : Bracer.available(player.level(), charm).stream().filter(t -> t.group().auto())
                .sorted(java.util.Comparator.comparingInt(BracerRecipe.Tool::priority)).toList()) {
            var result = switch (tool.adapter()) {
                case CREATE -> createBlock(event, charm);
                case CFMR -> node(player, charm);
                default -> InteractionResult.PASS;
            };
            if (result != InteractionResult.PASS) return result;
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult createBlock(PlayerInteractEvent.RightClickBlock event, ItemStack charm) {
        var player = event.getEntity();
        var state = event.getLevel().getBlockState(event.getPos());
        var create = installed(player, charm, CREATE);
        // These blocks process the wrench in Block.use before WrenchItem.useOn.
        if (!create.isEmpty() && !player.isShiftKeyDown() && player.mayBuild()) {
            var block = state.getBlock();
            boolean bogey = block instanceof com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
            if (bogey || block instanceof com.simibubi.create.content.kinetics.belt.BeltBlock
                    || block instanceof com.simibubi.create.content.decoration.girder.GirderBlock
                    || switch (block.getClass().getName()) {
                        case "dev.hail.create_fantasizing.block.sturdy_girder.SturdyGirderBlock",
                             "com.kipti.bnb.content.weathered_girder.WeatheredGirderBlock",
                             "com.jesz.createdieselgenerators.content.andesite_girder.AndesiteGirderBlock" -> true;
                        default -> false;
                    }) {
                var result = state.use(event.getLevel(), player, event.getHand(), event.getHitVec());
                if (result != InteractionResult.PASS) return result;
                if (bogey && event.getLevel().isClientSide) return InteractionResult.SUCCESS;
            }
        }
        if (!create.isEmpty() && (state.getBlock() instanceof IWrenchable || player.isShiftKeyDown())) {
            var context = new UseOnContext(player, InteractionHand.MAIN_HAND, event.getHitVec()) {
                @Override public ItemStack getItemInHand() { return create; }
            };
            var result = create.getItem().useOn(context);
            if (result != InteractionResult.PASS) return result;
        }
        return InteractionResult.PASS;
    }

    static InteractionResult node(Player player, ItemStack charm) {
        var tool = installed(player, charm, CFMR);
        if (tool.isEmpty()) return InteractionResult.PASS;
        return Furniture.use(player, tool);
    }

    private static final class Furniture {
        static InteractionResult use(Player player, ItemStack tool) {
            var level = player.level();
            var hit = com.mrcrayfish.furniture.refurbished.item.WrenchItem.performNodeRaycast(
                    level, player, player.isCreative() ? 5f : 4.5f, 1f);
            if (hit.getType() == HitResult.Type.MISS || !level.mayInteract(player, hit.getNode().getNodePosition()))
                return InteractionResult.PASS;
            return tool.getItem().use(level, player, InteractionHand.MAIN_HAND).getResult();
        }
    }

    static ItemStack preview(Player player, ItemStack charm, HitResult hit) {
        String preferred = "";
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            var target = player.level().getBlockState(block.getBlockPos()).getBlock();
            var key = ForgeRegistries.BLOCKS.getKey(target);
            if (key != null) preferred = switch (key.getNamespace()) {
                case "ae2", "extendedae", "extendedae_plus", "megacells", "applied_create", "sequencedpatternprovider" -> CREATE;
                case "refurbished_furniture" -> CFMR;
                default -> target instanceof IWrenchable ? CREATE : "";
            };
        }
        String match = preferred;
        return Bracer.available(player.level(), charm).stream().filter(t -> t.group().auto() && t.projection())
                .min(java.util.Comparator.comparingInt(t -> t.adapter().equals(match) ? Integer.MIN_VALUE : t.priority()))
                .map(t -> Bracer.tool(charm, t.ability())).orElse(ItemStack.EMPTY);
    }
}
