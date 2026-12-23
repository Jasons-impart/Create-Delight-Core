package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopetavern;

import com.github.ysbbbbbb.kaleidoscopetavern.datamap.data.DrinkEffectData;
import com.github.ysbbbbbb.kaleidoscopetavern.datamap.resources.DrinkEffectDataReloadListener;
import com.github.ysbbbbbb.kaleidoscopetavern.util.CocktailEffectHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.util.Pair;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.jasonsimpart.createdelightcore.compat.alcohol.AlcoholDrinks;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernQuality;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Pseudo
@Mixin(value = CocktailEffectHelper.class, remap = false)
public abstract class CocktailEffectHelperMixin {
    @Unique private static final ResourceLocation CREATEDELIGHTCORE$TIPSY = new ResourceLocation("brewinandchewin", "tipsy");
    @Unique private static final ResourceLocation CREATEDELIGHTCORE$INTOXICATION = new ResourceLocation("brewinandchewin", "intoxication");
    @Unique private static final ResourceLocation CREATEDELIGHTCORE$SLIGHTLY_TIPSY = new ResourceLocation("kaleidoscope_tavern", "slightly_tipsy");

    @WrapOperation(method = "collectFromStorage", at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/item/BottleBlockItem;getBrewLevel(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int createdelightcore$qualityWineEffectLevel(ItemStack stack, Operation<Integer> original) {
        // Create filling and old bottles may lack BrewLevel. Use the same effect tier as direct drinking.
        return TavernQuality.isQualityWine(stack) ? TavernQuality.NORMAL_BREW_LEVEL : original.call(stack);
    }

    @ModifyReturnValue(method = "collectFromStorage", at = @At("RETURN"))
    private static CocktailEffectHelper.CollectedData createdelightcore$collectExternalAlcoholEffects(
            CocktailEffectHelper.CollectedData data, ItemStackHandler storage) {
        List<DrinkEffectData.Entry> additions = new ArrayList<>();
        MobEffect slightlyTipsy = ForgeRegistries.MOB_EFFECTS.getValue(CREATEDELIGHTCORE$SLIGHTLY_TIPSY);

        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack stack = storage.getStackInSlot(slot);
            if (stack.isEmpty() || stack.getItem() instanceof PotionItem) continue;
            if (DrinkEffectDataReloadListener.INSTANCE.containsKey(stack.getItem())) continue;

            Set<MobEffect> seenInSlot = new LinkedHashSet<>();
            ItemStack plain = QualityFoodFluidsApi.clearItemQuality(stack);
            FoodProperties food = plain.getItem().getFoodProperties(plain, null);
            if (food != null) {
                for (Pair<MobEffectInstance, Float> pair : food.getEffects()) {
                    MobEffectInstance instance = pair.getFirst();
                    if (instance == null) continue;
                    MobEffect effect = instance.getEffect();
                    if (effect == null || createdelightcore$isAlcoholStateEffect(effect) || !seenInSlot.add(effect)) continue;
                    int durationSeconds = createdelightcore$durationSeconds(effect, instance.getDuration());
                    additions.add(new DrinkEffectData.Entry(effect, durationSeconds, instance.getAmplifier(), pair.getSecond()));
                }
            }

            for (MobEffectInstance instance : AlcoholDrinks.baseCompanionEffects(stack)) {
                MobEffect effect = instance.getEffect();
                if (effect == null || createdelightcore$isAlcoholStateEffect(effect) || !seenInSlot.add(effect)) continue;
                int durationSeconds = createdelightcore$durationSeconds(effect, instance.getDuration());
                additions.add(new DrinkEffectData.Entry(effect, durationSeconds, instance.getAmplifier(), 1.0F));
            }

            if (AlcoholDrinks.hasProfile(stack) && slightlyTipsy != null) {
                additions.add(new DrinkEffectData.Entry(slightlyTipsy, 30, 0, 1.0F));
            }
        }

        if (additions.isEmpty()) return data;
        List<DrinkEffectData.Entry> merged = new ArrayList<>(data.effects());
        merged.addAll(additions);
        return new CocktailEffectHelper.CollectedData(merged, data.colors());
    }

    @Unique
    private static int createdelightcore$durationSeconds(MobEffect effect, int ticks) {
        return effect.isInstantenous() ? 0 : Math.max(1, ticks / 20);
    }

    @Unique
    private static boolean createdelightcore$isAlcoholStateEffect(MobEffect effect) {
        if (AlcoholDrinks.isDrunkEffect(effect)) return true;
        ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        return CREATEDELIGHTCORE$TIPSY.equals(key)
                || CREATEDELIGHTCORE$INTOXICATION.equals(key)
                || CREATEDELIGHTCORE$SLIGHTLY_TIPSY.equals(key);
    }
}
