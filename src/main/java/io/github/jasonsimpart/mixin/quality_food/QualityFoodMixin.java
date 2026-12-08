package io.github.jasonsimpart.mixin.quality_food;

import com.teamabnormals.neapolitan.common.block.MintBlock;
import com.teamabnormals.neapolitan.common.block.StrawberryBushBlock;
import de.cadentem.quality_food.core.Modification;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import dev.xkmc.fruitsdelight.content.block.DoubleFruitBushBlock;
import dev.xkmc.fruitsdelight.content.block.FruitBushBlock;
import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import io.github.jasonsimpart.content.util.EclipticSeasonsUtil;
import io.github.jasonsimpart.content.quality.harvest.QualityHarvestAutomationContext;
import io.github.jasonsimpart.content.util.QualityFoodHarvestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.block.TomatoVineBlock;

import java.util.Collection;

import static de.cadentem.quality_food.util.QualityUtils.applyQuality;
import static de.cadentem.quality_food.util.QualityUtils.getQuality;
import static de.cadentem.quality_food.util.QualityUtils.isValidQuality;
import de.cadentem.quality_food.core.attachments.LevelData;
import io.github.jasonsimpart.compat.qualityfood.QualityBridge;
import de.cadentem.quality_food.core.codecs.Quality;
import io.github.jasonsimpart.content.util.ItemNbt;

@Mixin(QualityUtils.class)
public abstract class QualityFoodMixin {
    @Unique
    private static final RandomSource create_Delight_Core$RANDOM = RandomSource.create();
    @Unique
    private static final ResourceLocation create_Delight_Core$POWDERY_CANE = ResourceLocation.fromNamespaceAndPath("mynethersdelight", "powdery_cane");
    @Unique
    private static final ResourceLocation create_Delight_Core$POWDERY_CANNON = ResourceLocation.fromNamespaceAndPath("mynethersdelight", "powdery_cannon");
    @Unique
    private static final ResourceLocation create_Delight_Core$CULTURAL_CORN = ResourceLocation.fromNamespaceAndPath("culturaldelights", "corn");
    @Unique
    private static final ResourceLocation create_Delight_Core$CULTURAL_CORN_UPPER = ResourceLocation.fromNamespaceAndPath("culturaldelights", "corn_upper");

    @Inject(method = "applyQuality(Lnet/minecraft/world/item/ItemStack;Ljava/util/Collection;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/RegistryAccess;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void applyQualityFromIngredientsMixin(ItemStack stack, Collection<ItemStack> ingredients, Player player,
            RegistryAccess registryAccess, CallbackInfo ci) {
        boolean hasValidIngredient = false;
        for (ItemStack ingredient : ingredients) {
            if (!Utils.isValidItem(ingredient)) {
                continue;
            }
            hasValidIngredient = true;
            if (!isValidQuality(getQuality(ingredient))) {
                create_Delight_Core$clearQuality(stack);
                ci.cancel();
                return;
            }
        }

        if (!hasValidIngredient) {
            create_Delight_Core$clearQuality(stack);
            ci.cancel();
        }
    }

    @Unique
    private static void create_Delight_Core$clearQuality(ItemStack stack) {
        QualityBridge.clear(stack);
    }

    @Inject(method = "applyQuality(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lde/cadentem/quality_food/core/codecs/Quality;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/RegistryAccess;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void applyQualityMixin(ItemStack stack, BlockState state, Quality blockQuality, Player player,
            BlockState farmland, RegistryAccess registryAccess, CallbackInfo ci) {
        // 1.21.1 removed Quality Food's separate applyHarvestQuality; harvest drops now come
        // through this overload, so the automation / non-player gate lives here.
        QualityHarvestAutomationContext.HarvestData harvestAutomation = QualityHarvestAutomationContext.get();
        if (harvestAutomation != null) {
            ci.cancel();
            QualityHarvestAutomationContext.applyQuality(stack);
            return;
        }
        if (player == null || player instanceof FakePlayer) {
            ci.cancel();
            return;
        }
        TagKey<Block> crop = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID, "quality_crops"));
        if (QualityBridge.isRelevantCrop(state) || state.is(crop)) {
            Quality selected = Quality.NONE;
            Quality effectiveBlockQuality = create_Delight_Core$getEffectiveBlockQuality(player, state, blockQuality);
            Quality chanceQuality = create_Delight_Core$getChanceQuality(state, effectiveBlockQuality);
            float growChance = create_Delight_Core$getGrowChance(player, state, chanceQuality);
            BlockState effectiveFarmland = create_Delight_Core$getEffectiveFarmland(player, state, farmland);
            QualityHarvestAutomationContext.HarvestData automation = QualityHarvestAutomationContext.get();
            for (Quality quality : QualityBridge.all()) {
                if (quality.level() == 0) {
                    continue;
                }
                if (automation != null && automation.isActive() && quality.level() > automation.settings().maxQuality()) {
                    continue;
                }

                double chance;
                if (chanceQuality.level() == 0) {
                    chance = QualityBridge.chance(quality);
                } else {
                    chance = Mth.clamp(
                            QualityBridge.chance(quality) * QualityBridge.calculateChance(quality, QualityBridge.weight(chanceQuality)) * QualityBridge.weight(QualityBridge.ofLevel(3)),
                            0.0,
                            1.0
                    );
                }
                chance = Modification.harvestOrSeedMultiplier(QualityBridge.typeOf(quality), stack).apply(chance);
                chance = Modification.luck(player).apply(chance);
                chance = Modification.farmland(state, effectiveFarmland).apply(chance);
                chance = Modification.multiplicative(growChance).apply(chance);
                if (automation != null && automation.isActive()) {
                    chance = Modification.multiplicative(automation.settings().multiplier()).apply(chance);
                }
                if (chance > 0 && chance >= create_Delight_Core$RANDOM.nextDouble()) {
                    selected = quality;
                }
            }

            applyQuality(stack, selected);
        } else if (isValidQuality(blockQuality)) {
            applyQuality(stack, blockQuality);
        } else if (blockQuality != Quality.PLAYER_PLACED) {
            QualityBridge.apply(stack, player);
        }
        ci.cancel();
    }

    @Unique
    private static Quality create_Delight_Core$getChanceQuality(BlockState state, Quality blockQuality) {
        if (state.is(Blocks.SUGAR_CANE)) {
            return Quality.NONE;
        }

        return blockQuality;
    }

    @Unique
    private static Quality create_Delight_Core$getEffectiveBlockQuality(
            Player player,
            BlockState state,
            Quality blockQuality) {
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!create_Delight_Core$CULTURAL_CORN.equals(blockId)
                && !create_Delight_Core$CULTURAL_CORN_UPPER.equals(blockId)) {
            return blockQuality;
        }

        Level level = player == null ? null : player.level();
        BlockPos cropPos = QualityFoodHarvestContext.getCropPos();
        QualityHarvestAutomationContext.HarvestData automation = QualityHarvestAutomationContext.get();
        if (level == null && automation != null) {
            level = automation.level();
        }
        if (cropPos == null && automation != null) {
            cropPos = automation.pos();
        }
        if (level == null || cropPos == null) {
            return blockQuality;
        }

        BlockPos effectivePos = create_Delight_Core$getEffectiveCropPos(level, state, cropPos);
        return LevelData.get(level, effectivePos);
    }

    @Unique
    private static BlockState create_Delight_Core$getEffectiveFarmland(Player player, BlockState state, BlockState farmland) {
        Level level = player == null ? null : player.level();
        BlockPos cropPos = QualityFoodHarvestContext.getCropPos();
        QualityHarvestAutomationContext.HarvestData automation = QualityHarvestAutomationContext.get();
        if (level == null && automation != null) {
            level = automation.level();
        }
        if (cropPos == null && automation != null) {
            cropPos = automation.pos();
        }
        if (level == null || cropPos == null) {
            return farmland;
        }

        BlockPos basePos = create_Delight_Core$getEffectiveCropPos(level, state, cropPos);
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (create_Delight_Core$CULTURAL_CORN.equals(blockId)
                || create_Delight_Core$CULTURAL_CORN_UPPER.equals(blockId)) {
            return level.getBlockState(basePos.below());
        }
        if (basePos.equals(cropPos)) {
            return farmland;
        }

        return level.getBlockState(basePos.below());
    }

    @Unique
    private static BlockPos create_Delight_Core$getEffectiveCropPos(Level level, BlockState state, BlockPos cropPos) {
        if (state.is(Blocks.SUGAR_CANE)) {
            return create_Delight_Core$getBaseCropPos(level, cropPos, Blocks.SUGAR_CANE);
        }

        if (state.getBlock() instanceof TomatoVineBlock) {
            return create_Delight_Core$getBaseCropPos(level, cropPos, state.getBlock());
        }

        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (create_Delight_Core$CULTURAL_CORN_UPPER.equals(blockId)
                && level.getBlockState(cropPos.below()).is(
                BuiltInRegistries.BLOCK.get(create_Delight_Core$CULTURAL_CORN))) {
            return cropPos.below();
        }

        return cropPos;
    }

    @Unique
    private static BlockPos create_Delight_Core$getBaseCropPos(Player player, BlockPos cropPos, Block cropBlock) {
        return create_Delight_Core$getBaseCropPos(player.level(), cropPos, cropBlock);
    }

    @Unique
    private static BlockPos create_Delight_Core$getBaseCropPos(Level level, BlockPos cropPos, Block cropBlock) {
        BlockPos basePos = cropPos;
        while (level.getBlockState(basePos.below()).is(cropBlock)) {
            basePos = basePos.below();
        }

        return basePos;
    }

    @Unique
    private static float create_Delight_Core$getGrowChance(Player player, BlockState state, Quality blockQuality) {
        QualityHarvestAutomationContext.HarvestData automation = QualityHarvestAutomationContext.get();
        if ((player == null || player instanceof FakePlayer) && automation != null && automation.isActive()) {
            return create_Delight_Core$getAutomatedGrowChance(automation, state, blockQuality);
        }

        if (player == null || player instanceof FakePlayer) {
            return 0.0F;
        }

        if (!OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            return 1.0F;
        }

        BlockPos growPos = QualityFoodHarvestContext.getCropPos();
        if (growPos == null) {
            growPos = player.getOnPos();
        }

        BlockPos effectiveGrowPos = create_Delight_Core$getEffectiveCropPos(player.level(), state, growPos);
        BlockState effectiveGrowState = player.level().getBlockState(effectiveGrowPos);
        int sourceRank = state.is(Blocks.SUGAR_CANE) ? 0 : LevelData.get(player.level(), effectiveGrowPos).level();
        int targetRank = blockQuality.level();
        float growChance = EclipticSeasonsUtil.getGrowChance(player.level(), effectiveGrowPos, effectiveGrowState);
        float baseGrowChance = create_Delight_Core$removeRankBoost(growChance, sourceRank);
        float correctedGrowChance = create_Delight_Core$applyRankBoost(baseGrowChance, targetRank);
        return Mth.clamp(correctedGrowChance * 1.25F, 0.0F, 1.0F);
    }

    @Unique
    private static float create_Delight_Core$getAutomatedGrowChance(QualityHarvestAutomationContext.HarvestData automation, BlockState state, Quality blockQuality) {
        if (!OptionalMods.isLoaded(ModIds.ECLIPTIC_SEASONS)) {
            return 1.0F;
        }

        Level level = automation.level();
        BlockPos effectiveGrowPos = create_Delight_Core$getEffectiveCropPos(level, state, automation.pos());
        BlockState effectiveGrowState = level.getBlockState(effectiveGrowPos);
        int sourceRank = state.is(Blocks.SUGAR_CANE) ? 0 : LevelData.get(level, effectiveGrowPos).level();
        int targetRank = blockQuality.level();
        float growChance = EclipticSeasonsUtil.getGrowChance(level, effectiveGrowPos, effectiveGrowState);
        float baseGrowChance = create_Delight_Core$removeRankBoost(growChance, sourceRank);
        float correctedGrowChance = create_Delight_Core$applyRankBoost(baseGrowChance, targetRank);
        return Mth.clamp(correctedGrowChance, 0.0F, 1.0F);
    }

    @Unique
    private static float create_Delight_Core$applyRankBoost(float chance, int rank) {
        float clamped = Mth.clamp(chance, 0.0F, 1.0F);
        if (rank <= 0) {
            return clamped;
        }

        float boost = create_Delight_Core$getRankBoost(rank);
        return Mth.clamp(boost + (1.0F - boost) * clamped, 0.0F, 1.0F);
    }

    @Unique
    private static float create_Delight_Core$removeRankBoost(float chance, int rank) {
        float clamped = Mth.clamp(chance, 0.0F, 1.0F);
        if (rank <= 0) {
            return clamped;
        }

        float boost = create_Delight_Core$getRankBoost(rank);
        float denominator = 1.0F - boost;
        if (denominator <= 0.0F) {
            return 1.0F;
        }
        return Mth.clamp((clamped - boost) / denominator, 0.0F, 1.0F);
    }

    @Unique
    private static float create_Delight_Core$getRankBoost(int rank) {
        return (float) (Math.pow(2, rank - 1) / 4);
    }

    @Inject(method = "isRelevantCrop", at = @At("HEAD"), cancellable = true, remap = false)
    private static void isRelevantCropMixin(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        // 上游 isRelevantCrop 开头有 state == null 防护；重写 HEAD 时必须保留。
        // QF 的 SweetBerryBushBlockMixin 构建的 HarvestContext 不带 position/state，
        // state 可能为 null，缺失防护会在右键/机械手收获甜浆果时抛 NPE（Create-Delight-Remake#2363）。
        if (state == null) {
            cir.setReturnValue(false);
            return;
        }
        Block block = state.getBlock();
        if (block instanceof CropBlock cropBlock) {
            if (cropBlock.isMaxAge(state)) {
                cir.setReturnValue(true);
            }
        }
        if (block instanceof StrawberryBushBlock strawberryBushBlock) {
            cir.setReturnValue(strawberryBushBlock.isMaxAge(state));
        } else if (block instanceof MintBlock mintBlock) {
            cir.setReturnValue(mintBlock.isMaxAge(state));
        } else if (block instanceof FruitBushBlock || block instanceof DoubleFruitBushBlock) {
            cir.setReturnValue(state.getValue(BlockStateProperties.AGE_4) == 4);
        } else if (block instanceof SweetBerryBushBlock) {
            cir.setReturnValue(state.getValue(BlockStateProperties.AGE_3) == 3);
        } else {
            Boolean myNethersDelightCropLit = create_Delight_Core$getMyNethersDelightCropLit(state, block);
            if (myNethersDelightCropLit != null) {
                cir.setReturnValue(myNethersDelightCropLit);
            }
        }
    }

    @Unique
    private static Boolean create_Delight_Core$getMyNethersDelightCropLit(BlockState state, Block block) {
        if (!OptionalMods.isLoaded(ModIds.MYNETHERSDELIGHT)) {
            return null;
        }

        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
        if (!create_Delight_Core$POWDERY_CANE.equals(blockId)
                && !create_Delight_Core$POWDERY_CANNON.equals(blockId)) {
            return null;
        }

        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty litProperty && "lit".equals(litProperty.getName())) {
                return state.getValue(litProperty);
            }
        }
        return null;
    }
}
