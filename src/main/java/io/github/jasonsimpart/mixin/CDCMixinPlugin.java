package io.github.jasonsimpart.mixin;

import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * mixin 门控：一个兼容包只在它需要的 mod 全部存在时才会应用。
 * <p>
 * 表里除目标 mod 外还带上本包代码自身引用到的依赖（主要是 {@code quality_food}、{@code jei}），
 * 它们在 mods.toml 里是 optional，缺失时直接应用会 NoClassDefFoundError。
 * 顺序即优先级：越窄的前缀越靠前。
 */
public class CDCMixinPlugin implements IMixinConfigPlugin {
    private static final String MIXIN_ROOT = "io.github.jasonsimpart.mixin.";
    private static final String CREATE_PACKAGE = MIXIN_ROOT + "create.";

    /** {包前缀, 需要的 modId...}；modId 必须与实例里 mods.toml 的 modId 完全一致。 */
    private static final String[][] GATES = {
            {"eclipticseasons.Quality", "eclipticseasons", "quality_food"},
            {"eclipticseasons.", "eclipticseasons"},
            {"eclipticseason.", "eclipticseasons", "quality_food"},
            {"createmetallurgy.CreateMetallurgyJEIMixin", "createmetallurgy", "jei"},
            {"create.BasinRecipeMixin", "create", "quality_food"},
            {"create.BeltDeployerCallbacksMixin", "create", "create_central_kitchen"},
            {"farmersdelight.TomatoVineBlockMixin", "farmersdelight", "quality_food", "fruitsdelight"},
            {"jeitetra.", "tetra"},
            {"kaleidoscopetavern.BarrelJadeMixin", "kaleidoscope_tavern", "quality_food", "jade"},
            {"quality_food.QualityFoodMixin", "quality_food", "fruitsdelight", "neapolitan"},
            {"xaero.PatreonMixin", "xaerolib"},
            {"xaero.MinimapInternetMixin", "xaerominimap"},
            {"xaero.WorldMapInternetMixin", "xaeroworldmap"},
            {"minecraft.PlayerMixin", "curios", "iceandfire", "alexscavesup"},
            {"ae2.", "ae2", "quality_food"},
            {"alexscaves.", "alexscavesup"},
            {"alexsmobs.", "alexsmobsup"},
            {"bakeries.", "bakeries"},
            {"butchercraft.", "butchercraft", "quality_food"},
            {"cmr.", "cmr"},
            {"collectorsreap.", "collectorsreap", "quality_food"},
            {"combat.apothicattributes.", "apothic_attributes"},
            {"combat.bettercombat.", "bettercombat"},
            {"combat.ironsspellbooks.", "irons_spellbooks"},
            {"combat.traveloptics.", "traveloptics"},
            {"constructionwand.", "constructionwand", "quality_food"},
            {"cosmopolitan.", "cosmopolitan", "jei"},
            {"createbicbit.", "create_bic_bit", "quality_food"},
            {"createconnected.", "create_connected"},
            {"createdieselgenerators.", "createdieselgenerators"},
            {"createmetallurgy.", "createmetallurgy"},
            {"createutilities.", "createutilities"},
            {"culturaldelights.", "culturaldelights", "quality_food"},
            {"displaydelight.", "displaydelight", "quality_food"},
            {"dungeonsdelight.", "dungeonsdelight"},
            {"extendedae.", "extendedae"},
            {"farmersdelight.", "farmersdelight", "quality_food"},
            {"fluidlogistics.", "fluidlogistics", "quality_food"},
            {"fruitsdelight.", "fruitsdelight", "quality_food"},
            {"ftbultimine.", "ftbultimine"},
            {"functionalstorage.", "functionalstorage", "quality_food"},
            {"iceandfire.", "iceandfire", "curios"},
            {"ironsspellbooks.", "irons_spellbooks"},
            {"kaleidoscopetavern.", "kaleidoscope_tavern", "quality_food"},
            {"kubejs.", "kubejs"},
            {"lightmanscurrency.", "lightmanscurrency"},
            {"mbd2.", "mbd2"},
            {"mmt.", "more_mod_tetra"},
            {"moonlight.", "moonlight"},
            {"mynethersdelight.", "mynethersdelight", "quality_food"},
            {"neapolitan.", "neapolitan", "quality_food"},
            {"northeastchinadelight.", "northeast_china_delight", "quality_food"},
            {"northstar.", "northstar"},
            {"quality_food.", "quality_food"},
            {"quark.", "quark"},
            {"ratatouille.", "ratatouille", "quality_food"},
            {"refurbished_furniture.", "refurbished_furniture", "quality_food"},
            {"solcarrot.", "solcarrot"},
            {"sophisticatedbackpacks.", "sophisticatedbackpacks", "sophisticatedcore"},
            {"supplementaries.", "supplementaries", "moonlight"},
            {"tetra.", "tetra"},
            {"trader_fresh.", "traderefresh"},
            {"traderefresh.", "traderefresh"},
            {"trailandtalesdelight.", "trailandtales_delight", "quality_food"},
            {"trueuuid.", "trueuuid"},
            {"vintageimprovements.", "vintageimprovements"},
            {"waystones.", "waystones", "lightmanscurrency"},
            {"youkaishomecoming.", "youkaishomecoming", "quality_food"},
    };

    private static final List<Rule> RULES = buildRules();

    private static List<Rule> buildRules() {
        List<Rule> rules = new ArrayList<>();
        for (String[] gate : GATES) {
            rules.add(Rule.forPackage(MIXIN_ROOT + gate[0],
                    Arrays.copyOfRange(gate, 1, gate.length)));
        }
        // Create 的 JEI 分类额外要 JEI，燃烧室 tooltip 修正依赖 CCG，其余 Create mixin 只要 Create 本身。
        rules.add(Rule.custom(CREATE_PACKAGE,
                name -> name.endsWith("CategoryMixin") ? ModIds.JEI
                        : name.endsWith("BlazeBurnerGoggleTooltipMixin") ? "create_cyber_goggles"
                        : null,
                ModIds.CREATE));
        return List.copyOf(rules);
    }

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
