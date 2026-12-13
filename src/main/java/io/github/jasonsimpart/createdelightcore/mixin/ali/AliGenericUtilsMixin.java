package io.github.jasonsimpart.createdelightcore.mixin.ali;

import com.yanny.aci.api.Rect;
import com.yanny.ali.compatibility.common.GenericUtils;
import io.github.jasonsimpart.createdelightcore.util.VillagerTradeTitle;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import oshi.util.tuples.Triplet;

import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Mixin(value = GenericUtils.class, remap = false)
public abstract class AliGenericUtilsMixin {
    @Shadow
    private static String getFallbackText(String path) {
        throw new AssertionError();
    }

    @Inject(method = "prepareTraderTitle", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createdelightcore$prepareNamespacedTitle(String id, int width,
            CallbackInfoReturnable<Triplet<Component, Component, Rect>> ci) {
        if (!id.contains(".")) {
            return;
        }
        VillagerTradeTitle title = VillagerTradeTitle.resolve(id, Language.getInstance()::has);
        Component label = GenericUtils.ellipsis(title.translationKey(), title.professionPath(), width);
        Component fullTitle = Component.translatableWithFallback(title.translationKey(), getFallbackText(title.professionPath()));
        Rect bounds = new Rect(0, 0, Minecraft.getInstance().font.width(label), 8);
        ci.setReturnValue(new Triplet<>(label, fullTitle, bounds));
    }

    @Inject(method = "getJobSites", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createdelightcore$getJobSites(VillagerProfession profession, CallbackInfoReturnable<Set<Block>> ci) {
        if (profession == null) {
            ci.setReturnValue(Set.of());
            return;
        }
        Set<Block> sites = BuiltInRegistries.POINT_OF_INTEREST_TYPE.holders()
                .filter(holder -> createdelightcore$matchesJobSite(profession.heldJobSite(), holder)
                        || createdelightcore$matchesJobSite(profession.acquirableJobSite(), holder))
                .flatMap(holder -> holder.value().matchingStates().stream())
                .map(BlockState::getBlock)
                .filter(block -> block != Blocks.AIR)
                .collect(Collectors.toUnmodifiableSet());
        ci.setReturnValue(sites.isEmpty() ? Set.of() : sites);
    }

    @Unique
    private static boolean createdelightcore$matchesJobSite(Predicate<Holder<PoiType>> predicate, Holder<PoiType> holder) {
        try {
            return predicate.test(holder);
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
