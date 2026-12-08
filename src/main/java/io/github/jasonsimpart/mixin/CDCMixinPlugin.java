package io.github.jasonsimpart.mixin;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * mixin 门控：一个兼容包只在它需要的 mod 全部存在时才会应用。
 * <p>
 * 规则里除目标 mod 外还带上本包代码自身引用到的依赖（主要是 {@code quality_food}、{@code jei}），
 * 它们在 mods.toml 里是 optional，缺失时直接应用会 NoClassDefFoundError。
 * 顺序即优先级：越窄的前缀越靠前。
 */
public class CDCMixinPlugin implements IMixinConfigPlugin {
    private static final String MIXIN_ROOT = "io.github.jasonsimpart.mixin.";
    private static final String ECLIPTICSEASONS_PACKAGE = MIXIN_ROOT + "eclipticseasons.";
    private static final String ECLIPTICSEASON_LEGACY_PACKAGE = MIXIN_ROOT + "eclipticseason.";
    private static final String CREATE_PACKAGE = MIXIN_ROOT + "create.";

    private static final List<Rule> RULES = List.of(
            Rule.forPackage(ECLIPTICSEASONS_PACKAGE + "Quality", ModIds.ECLIPTIC_SEASONS, ModIds.QUALITY_FOOD),
            Rule.forPackage(ECLIPTICSEASONS_PACKAGE, ModIds.ECLIPTIC_SEASONS),
            Rule.forPackage(ECLIPTICSEASON_LEGACY_PACKAGE, ModIds.ECLIPTIC_SEASONS, ModIds.QUALITY_FOOD),
            Rule.forClass(MIXIN_ROOT + "createmetallurgy.CreateMetallurgyJEIMixin", ModIds.CREATE_METALLURGY, ModIds.JEI),
            Rule.forClass(MIXIN_ROOT + "create.BasinRecipeMixin", ModIds.CREATE, ModIds.QUALITY_FOOD),
            Rule.forClass(MIXIN_ROOT + "create.BeltDeployerCallbacksMixin", ModIds.CREATE, ModIds.CREATE_CENTRAL_KITCHEN),
            Rule.forClass(MIXIN_ROOT + "farmersdelight.TomatoVineBlockMixin", ModIds.FARMERSDELIGHT, ModIds.QUALITY_FOOD, ModIds.FRUITS_DELIGHT),
            Rule.forPackage(MIXIN_ROOT + "jeitetra.", ModIds.TETRA),
            Rule.forClass(MIXIN_ROOT + "kaleidoscopetavern.BarrelJadeMixin", ModIds.KALEIDOSCOPE_TAVERN, ModIds.QUALITY_FOOD, ModIds.JADE),
            Rule.forClass(MIXIN_ROOT + "quality_food.QualityFoodMixin", ModIds.QUALITY_FOOD, ModIds.FRUITS_DELIGHT, ModIds.NEAPOLITAN),
            Rule.forClass(MIXIN_ROOT + "xaero.PatreonMixin", ModIds.XAEROLIB),
            Rule.forClass(MIXIN_ROOT + "xaero.MinimapInternetMixin", ModIds.XAERO_MINIMAP),
            Rule.forClass(MIXIN_ROOT + "xaero.WorldMapInternetMixin", ModIds.XAERO_WORLDMAP),
            Rule.forClass(MIXIN_ROOT + "minecraft.PlayerMixin", ModIds.CURIOS, ModIds.ICE_AND_FIRE, ModIds.ALEXSCAVES),
            Rule.forPackage(MIXIN_ROOT + "ae2.", ModIds.AE2, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "alexscaves.", ModIds.ALEXSCAVES),
            Rule.forPackage(MIXIN_ROOT + "alexsmobs.", ModIds.ALEXSMOBS),
            Rule.forPackage(MIXIN_ROOT + "bakeries.", ModIds.BAKERIES),
            Rule.forPackage(MIXIN_ROOT + "butchercraft.", ModIds.BUTCHERCRAFT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "cmr.", ModIds.CMR),
            Rule.forPackage(MIXIN_ROOT + "collectorsreap.", ModIds.COLLECTORS_REAP, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "combat.apothicattributes.", ModIds.APOTHIC_ATTRIBUTES),
            Rule.forPackage(MIXIN_ROOT + "combat.bettercombat.", ModIds.BETTERCOMBAT),
            Rule.forPackage(MIXIN_ROOT + "combat.ironsspellbooks.", ModIds.IRONS_SPELLBOOKS),
            Rule.forPackage(MIXIN_ROOT + "combat.traveloptics.", ModIds.TRAVELOPTICS),
            Rule.forPackage(MIXIN_ROOT + "constructionwand.", ModIds.CONSTRUCTION_WAND, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "cosmopolitan.", ModIds.COSMOPOLITAN, ModIds.JEI),
            Rule.forPackage(MIXIN_ROOT + "createbicbit.", ModIds.CREATE_BIC_BIT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "createconnected.", ModIds.CREATE_CONNECTED),
            Rule.forPackage(MIXIN_ROOT + "createdieselgenerators.", ModIds.CREATEDIESELGENERATORS),
            Rule.forPackage(MIXIN_ROOT + "createmetallurgy.", ModIds.CREATE_METALLURGY),
            Rule.forPackage(MIXIN_ROOT + "createutilities.", ModIds.CREATE_UTILITIES),
            Rule.forPackage(MIXIN_ROOT + "culturaldelights.", ModIds.CULTURAL_DELIGHTS, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "displaydelight.", ModIds.DISPLAY_DELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "dungeonsdelight.", ModIds.DUNGEONS_DELIGHT),
            Rule.forPackage(MIXIN_ROOT + "extendedae.", ModIds.EXTENDED_AE),
            Rule.forPackage(MIXIN_ROOT + "farmersdelight.", ModIds.FARMERSDELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "fluidlogistics.", ModIds.FLUID_LOGISTICS, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "fruitsdelight.", ModIds.FRUITS_DELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "ftbultimine.", ModIds.FTB_ULTIMINE),
            Rule.forPackage(MIXIN_ROOT + "functionalstorage.", ModIds.FUNCTIONAL_STORAGE, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "iceandfire.", ModIds.ICE_AND_FIRE, ModIds.CURIOS),
            Rule.forPackage(MIXIN_ROOT + "ironsspellbooks.", ModIds.IRONS_SPELLBOOKS),
            Rule.forPackage(MIXIN_ROOT + "kaleidoscopetavern.", ModIds.KALEIDOSCOPE_TAVERN, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "kubejs.", ModIds.KUBEJS),
            Rule.forPackage(MIXIN_ROOT + "lightmanscurrency.", ModIds.LIGHTMANS_CURRENCY),
            Rule.forPackage(MIXIN_ROOT + "mbd2.", ModIds.MBD2),
            Rule.forPackage(MIXIN_ROOT + "mmt.", ModIds.MORE_MOD_TETRA),
            Rule.forPackage(MIXIN_ROOT + "moonlight.", ModIds.MOONLIGHT),
            Rule.forPackage(MIXIN_ROOT + "mynethersdelight.", ModIds.MYNETHERSDELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "neapolitan.", ModIds.NEAPOLITAN, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "northeastchinadelight.", ModIds.NORTHEAST_CHINA_DELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "northstar.", ModIds.NORTHSTAR),
            Rule.forPackage(MIXIN_ROOT + "quality_food.", ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "quark.", ModIds.QUARK),
            Rule.forPackage(MIXIN_ROOT + "ratatouille.", ModIds.RATATOUILLE, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "refurbished_furniture.", ModIds.REFURBISHED_FURNITURE, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "solcarrot.", ModIds.SOLCARROT),
            Rule.forPackage(MIXIN_ROOT + "sophisticatedbackpacks.", ModIds.SOPHISTICATED_BACKPACKS, ModIds.SOPHISTICATED_CORE),
            Rule.forPackage(MIXIN_ROOT + "supplementaries.", ModIds.SUPPLEMENTARIES, ModIds.MOONLIGHT),
            Rule.forPackage(MIXIN_ROOT + "tetra.", ModIds.TETRA),
            Rule.forPackage(MIXIN_ROOT + "trader_fresh.", ModIds.TRADE_REFRESH),
            Rule.forPackage(MIXIN_ROOT + "traderefresh.", ModIds.TRADE_REFRESH),
            Rule.forPackage(MIXIN_ROOT + "trailandtalesdelight.", ModIds.TRAILANDTALES_DELIGHT, ModIds.QUALITY_FOOD),
            Rule.forPackage(MIXIN_ROOT + "trueuuid.", ModIds.TRUEUUID),
            Rule.forPackage(MIXIN_ROOT + "vintageimprovements.", ModIds.VINTAGE_IMPROVEMENTS),
            Rule.forPackage(MIXIN_ROOT + "waystones.", ModIds.WAYSTONES, ModIds.LIGHTMANS_CURRENCY),
            Rule.forPackage(MIXIN_ROOT + "youkaishomecoming.", ModIds.YOUKAISHOMECOMING, ModIds.QUALITY_FOOD),
            // Create 的 JEI 分类额外要 JEI，燃烧室 tooltip 修正依赖 CCG，其余 Create mixin 只要 Create 本身。
            Rule.custom(CREATE_PACKAGE,
                    name -> name.endsWith("CategoryMixin") ? ModIds.JEI
                            : name.endsWith("BlazeBurnerGoggleTooltipMixin") ? ModIds.CREATE_CYBER_GOGGLES
                            : null,
                    ModIds.CREATE)
    );

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        for (Rule rule : RULES) {
            Boolean decision = rule.decide(mixinClassName);
            if (decision != null) {
                return decision;
            }
        }
        return true;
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
    }

    private record Rule(Predicate<String> matches, Function<String, String[]> requiredMods) {
        Boolean decide(String mixinClassName) {
            if (!matches.test(mixinClassName)) {
                return null;
            }
            for (String modId : requiredMods.apply(mixinClassName)) {
                if (!OptionalMods.isLoaded(modId)) {
                    return false;
                }
            }
            return true;
        }

        static Rule forPackage(String prefix, String... modIds) {
            return new Rule(name -> name.startsWith(prefix), name -> modIds);
        }

        static Rule forClass(String className, String... modIds) {
            return new Rule(className::equals, name -> modIds);
        }

        /**
         * 包级规则 + 按类追加依赖：{@code extra} 返回该类额外需要的 modId，返回 null 表示不追加。
         */
        static Rule custom(String prefix, Function<String, String> extra, String... modIds) {
            return new Rule(name -> name.startsWith(prefix), name -> {
                String extraMod = extra.apply(name);
                if (extraMod == null) {
                    return modIds;
                }
                String[] all = Arrays.copyOf(modIds, modIds.length + 1);
                all[modIds.length] = extraMod;
                return all;
            });
        }
    }
}
