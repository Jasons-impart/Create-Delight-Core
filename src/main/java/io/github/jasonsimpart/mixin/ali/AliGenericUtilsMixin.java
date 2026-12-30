package io.github.jasonsimpart.mixin.ali;

import io.github.jasonsimpart.util.VillagerTradeTitle;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Advanced Loot Info 2.2.0: preserve non-default profession namespaces in
 * trader titles and collect both held and acquirable job sites with per-holder
 * predicate failure isolation.
 */
@Pseudo
@Mixin(targets = "com.yanny.ali.compatibility.common.GenericUtils", remap = false)
public abstract class AliGenericUtilsMixin {
    @Redirect(
            method = "prepareTraderTitle(Lnet/minecraft/resources/ResourceLocation;I)Loshi/util/tuples/Triplet;",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/yanny/ali/compatibility/common/GenericUtils;getTraderTranslationKey(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/String;",
                    remap = false
            ),
            remap = false,
            require = 1,
            allow = 1
    )
    private static String createdelightcore$preserveProfessionNamespace(ResourceLocation professionId) {
        String id = professionId.getNamespace() + "." + professionId.getPath();
        return VillagerTradeTitle.resolve(id, Language.getInstance()::has).translationKey();
    }

    @Inject(
            method = "getJobSites(Lnet/minecraft/world/entity/npc/VillagerProfession;)Ljava/util/Set;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 1
    )
    private static void createdelightcore$collectJobSites(
            VillagerProfession profession,
            CallbackInfoReturnable<Set<Block>> cir
    ) {
        if (profession == null) {
            cir.setReturnValue(Set.of());
            return;
        }
        Set<Block> sites = BuiltInRegistries.POINT_OF_INTEREST_TYPE.holders()
                .filter(holder -> createdelightcore$matchesJobSite(profession.heldJobSite(), holder)
                        || createdelightcore$matchesJobSite(profession.acquirableJobSite(), holder))
                .flatMap(holder -> holder.value().matchingStates().stream())
                .map(BlockState::getBlock)
                .filter(block -> block != Blocks.AIR)
                .collect(Collectors.toUnmodifiableSet());
        cir.setReturnValue(sites.isEmpty() ? Set.of() : sites);
    }

    @Unique
    private static boolean createdelightcore$matchesJobSite(
            Predicate<Holder<PoiType>> predicate,
            Holder<PoiType> holder
    ) {
        try {
            return predicate.test(holder);
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
