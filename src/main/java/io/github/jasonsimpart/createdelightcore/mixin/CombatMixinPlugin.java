package io.github.jasonsimpart.createdelightcore.mixin;

import io.github.jasonsimpart.createdelightcore.util.ExtendedAePackageInitialization;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.FMLLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class CombatMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogManager.getLogger("CreateDelightCore/CombatMixinPlugin");
    private static final String APOTHIC_ATTRIBUTES_MIXIN = ".combat.apothicattributes.";
    private static final String BETTER_COMBAT_MIXIN = ".combat.bettercombat.";
    private static final String IRONS_SPELLBOOKS_MIXIN = ".combat.ironsspellbooks.";
    private static final String TRAVELOPTICS_MIXIN = ".combat.traveloptics.";
    private static final String JEI_TETRA_MIXIN = ".jeitetra.";
    private static final String MMT_MIXIN = ".mmt.";
    private static final String TETRA_MIXIN = ".tetra.";
    private static final String SOPHISTICATED_BACKPACKS_MIXIN = ".sophisticatedbackpacks.";
    private static final String CREATE_INTEGRATED_FARMING_MIXIN = ".createintegratedfarming.";
    private static final String BUTCHERCRAFT_MIXIN = ".butchercraft.";
    private static final String MBD2_MIXIN = ".mbd2.";
    private static final String FLUIDLOGISTICS_MIXIN = ".fluidlogistics.";
    private static final String EXTENDED_AE_MIXIN = ".extendedae.";
    private static final String IAF_DRAGON_FIX_MIXIN = ".iafdragonfix.";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".mixin.bracer.compat.")) return isLoaded("curios");
        if (mixinClassName.contains(".mixin.bracer.")) {
            if (targetClassName.startsWith("com.mrcrayfish.")) return isLoaded("curios") && isLoaded("refurbished_furniture");
            if (targetClassName.startsWith("appeng.")) return isLoaded("curios") && isLoaded("ae2");
            if (targetClassName.startsWith("com.simibubi.")) return isLoaded("curios") && isLoaded("create");
            return isLoaded("curios") && (targetClassName.startsWith("com.chaosthedude.naturescompass.")
                    ? isLoaded("naturescompass") : isLoaded("explorerscompass"));
        }
        if (mixinClassName.endsWith(".bakeries.DoughCraftingRecipeQualityMixin")) {
            return decide(mixinClassName, "bakeries") && decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.endsWith(".refurbished_furniture.FreezerQualityMixin")) {
            return decide(mixinClassName, "refurbished_furniture") && decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.endsWith(".AbstractVillagerMixin") || mixinClassName.contains(".mixin.lightmanscurrency.")) {
            return decide(mixinClassName, "lightmanscurrency");
        }
        if (mixinClassName.endsWith(".jei.ArcaneRecipeMixin")) {
            return decide(mixinClassName, "jei") && decide(mixinClassName, "irons_spellbooks");
        }
        if (mixinClassName.contains(".mixin.jei.")) {
            return decide(mixinClassName, "jei");
        }
        if (mixinClassName.contains(".mixin.ali.")) {
            return decide(mixinClassName, "ali")
                    && (!mixinClassName.contains(".ali.AliJei") || decide(mixinClassName, "jei"));
        }
        if (mixinClassName.contains(".mixin.creategearsandtavern.")) {
            return decide(mixinClassName, "creategearsandtavern") && decide(mixinClassName, "jei")
                    && (!mixinClassName.endsWith("CgtJeiSubtypeRegistrationMixin") || decide(mixinClassName, "quality_food_fluids"));
        }
        if (mixinClassName.endsWith(".quality_food.FoodEffectQualityMixin")) {
            return decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.contains(".mixin.northeastchinadelight.")) {
            return decide(mixinClassName, "northeast_china_delight")
                    && decide(mixinClassName, "quality_food_fluids");
        }
        if (mixinClassName.contains(".mixin.kaleidoscopeworldliquor.")) {
            return decide(mixinClassName, "kaleidoscope_world_liquor");
        }
        if (mixinClassName.contains(".mixin.kaleidoscopetavern.")) {
            if (!decide(mixinClassName, "kaleidoscope_tavern")) return false;
            if (mixinClassName.endsWith(".UpsideDownEffectMixin") || mixinClassName.endsWith(".ZenithEffectMixin")
                    || mixinClassName.endsWith(".ShriekAttackEffectMixin")) {
                return true;
            }
            if (mixinClassName.endsWith("BarrelFluidJeiMixin")) return decide(mixinClassName, "jei");
            if (mixinClassName.endsWith("BarrelPourInteractionMixin") || mixinClassName.endsWith("BarrelPourTransferMixin")) {
                return decide(mixinClassName, "create");
            }
            return decide(mixinClassName, "quality_food")
                    && decide(mixinClassName, "quality_food_fluids")
                    && (!mixinClassName.endsWith("BarrelJadeMixin") || decide(mixinClassName, "jade"))
                    && (!mixinClassName.endsWith("FixedBarrelJeiMixin") || decide(mixinClassName, "jei"))
                    && ((!mixinClassName.endsWith("DrinkFluidNameMixin")
                            && !mixinClassName.endsWith("DrinkFluidConversionsMixin")
                            && !mixinClassName.contains(".CgtBarrel")
                            && !mixinClassName.contains(".CgtShaker"))
                        || decide(mixinClassName, "creategearsandtavern"));
        }
        if (mixinClassName.contains(".mixin.youkaishomecoming.")) {
            return decide(mixinClassName, "youkaishomecoming") && decide(mixinClassName, "quality_food_fluids");
        }
        if (mixinClassName.contains(".mixin.dungeonsdelight.")) {
            return decide(mixinClassName, "dungeonsdelight") && decide(mixinClassName, "quality_food_fluids")
                    && (!mixinClassName.endsWith("MonsterPotWortJeiMixin") || decide(mixinClassName, "jei"));
        }
        if (mixinClassName.contains(".mixin.farmersspell.")) {
            return decide(mixinClassName, "farmers_spell") && decide(mixinClassName, "quality_food_fluids");
        }
        if (mixinClassName.endsWith(".ironsspellbooks.FireAleContainerMixin")) {
            return decide(mixinClassName, "irons_spellbooks") && decide(mixinClassName, "brewinandchewin");
        }
        if (mixinClassName.endsWith(".ironsspellbooks.FireAleEffectMixin")) {
            return decide(mixinClassName, "irons_spellbooks") && decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.contains(".mixin.ironsspellbooks.")) {
            return decide(mixinClassName, "irons_spellbooks") && decide(mixinClassName, "quality_food_fluids");
        }
        if (mixinClassName.contains(".quark.")) {
            return decide(mixinClassName, "quark") && decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.contains(".vintageimprovements.")) {
            return decide(mixinClassName, "vintageimprovements") && decide(mixinClassName, "quality_food");
        }
        if (mixinClassName.contains(".farmersrespite.")) {
            return decide(mixinClassName, "farmersrespite") && decide(mixinClassName, "youkaishomecoming");
        }
        if (mixinClassName.contains(EXTENDED_AE_MIXIN)) {
            return decideExtendedAe(mixinClassName);
        }
        if (mixinClassName.contains(".eclipticseason.SmartHumidity")) {
            return decide(mixinClassName, "eclipticseasons");
        }
        if (mixinClassName.contains(".alexsmobs.")) {
            return decide(mixinClassName, "alexsmobs");
        }
        if (mixinClassName.contains(APOTHIC_ATTRIBUTES_MIXIN)) {
            return decide(mixinClassName, "attributeslib");
        }
        if (mixinClassName.contains(BETTER_COMBAT_MIXIN)) {
            return decide(mixinClassName, "bettercombat");
        }
        if (mixinClassName.contains(IRONS_SPELLBOOKS_MIXIN)) {
            return decide(mixinClassName, "irons_spellbooks");
        }
        if (mixinClassName.contains(TRAVELOPTICS_MIXIN)) {
            return decide(mixinClassName, "traveloptics");
        }
        if (mixinClassName.contains(JEI_TETRA_MIXIN)) {
            return decide(mixinClassName, "jeitetra");
        }
        if (mixinClassName.contains(MMT_MIXIN)) {
            return decide(mixinClassName, "more_mod_tetra");
        }
        if (mixinClassName.contains(TETRA_MIXIN)) {
            return decide(mixinClassName, "tetra");
        }
        if (mixinClassName.contains(SOPHISTICATED_BACKPACKS_MIXIN)) {
            return decide(mixinClassName, "sophisticatedbackpacks");
        }
        if (mixinClassName.contains(CREATE_INTEGRATED_FARMING_MIXIN)) {
            return decide(mixinClassName, "create_integrated_farming");
        }
        if (mixinClassName.contains(BUTCHERCRAFT_MIXIN)) {
            return decide(mixinClassName, "butchercraft");
        }
        if (mixinClassName.contains(MBD2_MIXIN)) {
            return decide(mixinClassName, "mbd2");
        }
        if (mixinClassName.contains(FLUIDLOGISTICS_MIXIN)) {
            boolean applied = decide(mixinClassName, "fluidlogistics");
            // 铜工作盆品质补丁直接调用 Quality Food Fluids 的 BasinRecipeQualityContext，
            // 缺少该模组时不能应用，否则会 NoClassDefFoundError。
            if (applied && mixinClassName.contains("CopperBasinQualityMixin")) {
                applied = decide(mixinClassName, "quality_food_fluids");
            }
            return applied;
        }
        if (mixinClassName.contains(IAF_DRAGON_FIX_MIXIN)) {
            return decide(mixinClassName, "iafdragonfix");
        }
        if (mixinClassName.contains(".IAF.")) {
            return decide(mixinClassName, "iceandfire");
        }
        if (mixinClassName.contains(".ldlib.")) {
            return decide(mixinClassName, "ldlib");
        }
        return true;
    }

    private static boolean decide(String mixinClassName, String modId) {
        boolean loaded = isLoaded(modId);
        LOGGER.info("{} combat mixin {} because mod {} is {}", loaded ? "Applying" : "Skipping", mixinClassName, modId, loaded ? "loaded" : "absent");
        return loaded;
    }

    private static boolean decideExtendedAe(String mixinClassName) {
        LoadingModList modList = loadingModList();
        String version = modList == null ? null : modList.getMods().stream()
                .filter(mod -> "expatternprovider".equals(mod.getModId()))
                .map(mod -> mod.getVersion().toString())
                .findFirst().orElse(null);
        boolean enabled = ExtendedAePackageInitialization.SUPPORTED_VERSION.equals(version);
        LOGGER.info("{} ExtendedAE mixin {} (installed version {}, supported version {})",
                enabled ? "Applying" : "Skipping", mixinClassName, version == null ? "absent" : version,
                ExtendedAePackageInitialization.SUPPORTED_VERSION);
        return enabled;
    }

    private static boolean isLoaded(String modId) {
        LoadingModList modList = loadingModList();
        return modList != null && modList.getModFileById(modId) != null;
    }

    private static LoadingModList loadingModList() {
        LoadingModList modList = FMLLoader.getLoadingModList();
        if (modList == null) {
            modList = LoadingModList.get();
        }
        return modList;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".bracer.compat.UltimineGateMixin")) {
            // Only the second hand read guards the wrench. Preserve manual application recipes.
            for (var method : targetClass.methods) {
                if (!method.name.contains("injectBlockRightClick")) continue;
                var reads = new java.util.ArrayList<org.objectweb.asm.tree.MethodInsnNode>();
                boolean batch = false;
                for (var insn : method.instructions) {
                    if (!(insn instanceof org.objectweb.asm.tree.MethodInsnNode call)) continue;
                    if (call.owner.equals("io/github/chaosunity/createultimine/RightClickHandlers")
                            && call.name.equals("onWrenchUse")) batch = true;
                    if (call.owner.equals("net/minecraft/server/level/ServerPlayer")
                            && (call.name.equals("m_21120_") || call.name.equals("getItemInHand"))
                            && call.desc.equals("(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
                        reads.add(call);
                }
                if (batch && reads.size() == 2) {
                    var call = reads.get(1);
                    method.instructions.set(call, new org.objectweb.asm.tree.MethodInsnNode(
                            org.objectweb.asm.Opcodes.INVOKESTATIC,
                            "io/github/jasonsimpart/createdelightcore/content/bracer/BracerWrenches",
                            "batchHand", "(Lnet/minecraft/world/entity/player/Player;" + call.desc.substring(1), false));
                } else if (batch) LOGGER.warn("Unrecognized Create Ultimine wrench handler, leaving it unchanged");
            }
        }
        if (mixinClassName.contains(EXTENDED_AE_MIXIN)) {
            LOGGER.info("[CDCore][ExtendedAE] Applied {} to {}", mixinClassName, targetClassName);
        }
        if (mixinClassName.endsWith(".alexsmobs.WarpedToadPredationDamageMixin")) {
            LOGGER.info("[CDCore][PredationDamage] Applied crimson-mosquito predation damage 10000 in {}", targetClassName);
        }
        if (mixinClassName.endsWith(".alexsmobs.BaldEagleChunkTicketMixin")) {
            LOGGER.info("[CDCore][BaldEagleTickets] Replaced persistent setChunkForced with temporary region tickets in {}", targetClassName);
        }
    }
}
