package io.github.jasonsimpart;

import com.mojang.logging.LogUtils;
import io.github.jasonsimpart.compat.cmr.CmrCompat;
import io.github.jasonsimpart.compat.createliquidfuel.CreateLiquidFuelCompat;
import io.github.jasonsimpart.compat.mbd2.MbdCompat;
import io.github.jasonsimpart.network.ModNetwork;
import io.github.jasonsimpart.registry.ModBlocks;
import io.github.jasonsimpart.registry.ModCreativeTabs;
import io.github.jasonsimpart.registry.ModFluids;
import io.github.jasonsimpart.registry.ModItems;
import io.github.jasonsimpart.registry.ModMobEffects;
import io.github.jasonsimpart.registry.ModRecipeTypes;
import io.github.jasonsimpart.registry.ModSoundEvents;
import io.github.jasonsimpart.content.recipe.CDFanProcessingTypes;
import io.github.jasonsimpart.content.worldgen.ShallowCaveDensityFunction;
import io.github.jasonsimpart.util.ModIds;
import io.github.jasonsimpart.util.OptionalMods;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(CreateDelightCore.MODID)
public class CreateDelightCore {
    public static final String MODID = "createdelightcore";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** 1.20.1 里各内容类大量使用 {@code CreateDelightCore.id(path)}，移植时统一保留该入口。 */
    public static net.minecraft.resources.ResourceLocation id(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static final net.neoforged.neoforge.registries.DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.DensityFunction>> DENSITY_FUNCTION_TYPES =
            net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.DENSITY_FUNCTION_TYPE, MODID);

    static {
        DENSITY_FUNCTION_TYPES.register("shallow_cave_suppression", () -> ShallowCaveDensityFunction.CODEC.codec());
    }

    public CreateDelightCore(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("Create Delight Core: constructor entered, common config registered.");

        ModFluids.register(modEventBus);
        ModBlocks.register(modEventBus);
        // 动力臂交互点类型注册（1.20.1 由 CDArmInteractionPointTypes.init 完成）。
        io.github.jasonsimpart.registry.ModArmInteractionPointTypes.init(modEventBus);
        io.github.jasonsimpart.registry.ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        io.github.jasonsimpart.compat.dreadsteel.DreadsteelFallback.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModSoundEvents.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        io.github.jasonsimpart.registry.ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        modEventBus.addListener(EventPriority.HIGHEST, CDFanProcessingTypes::register);
        ModCommonEvents.register(modEventBus);
        DENSITY_FUNCTION_TYPES.register(modEventBus);
        ModSpoutBehaviours.register(modEventBus);
        // 1.20.1 由 ModEventHandler 的 commonSetup 触发；1.21.1 需要在模组总线上自己挂。
        modEventBus.addListener(CreateDelightCore::commonSetup);
        // KubeJS 在 startup 阶段登记固定容量容器，必须等所有 mod 的 load complete 再冻结规则表。
        modEventBus.addListener(io.github.jasonsimpart.compat.alcohol.ItemFluidContainers::onLoadComplete);
        CmrCompat.register(modEventBus);
        CreateLiquidFuelCompat.register(modEventBus);
        ModNetwork.register(modEventBus);
        // 流体品质组件的数据类型就是 quality_food 的 Quality，缺失时整个类不能链接。
        if (OptionalMods.isLoaded(ModIds.QUALITY_FOOD)) {
            io.github.jasonsimpart.compat.qualityfluids.QualityFluidComponents.register(modEventBus);
        }
        io.github.jasonsimpart.content.order.OrderEvents.register(modEventBus);
        // FTB Ranks 的 API 类不能在不装该 mod 时被链接，统一走反射加载。
        if (OptionalMods.isLoaded(ModIds.FTB_RANKS)) {
            OptionalMods.invokeRegisterSoft("io.github.jasonsimpart.compat.ftbranks.FTBRanksCompat");
        }
        // 赞助者名单与勋章发放只依赖原版，1.20.1 也是无条件注册。
        io.github.jasonsimpart.compat.ftbranks.SponsorRewardHandler.register();
        // 卷轴打印机行为注册进 Create: Enchantment Industry 自己的注册表，两个 mod 都在才有意义。
        if (OptionalMods.allLoaded(ModIds.CREATE_ENCHANTMENT_INDUSTRY, ModIds.TETRA)) {
            OptionalMods.invoke(
                    "io.github.jasonsimpart.compat.createenchantmentindustry.TetraScrollPrinterCompat",
                    "register", new Class<?>[]{IEventBus.class}, modEventBus);
        }
        if (OptionalMods.isLoaded(ModIds.MBD2)) {
            MbdCompat.register(modEventBus);
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            OptionalMods.invoke(
                    "io.github.jasonsimpart.client.ClientModEvents",
                    "register", new Class<?>[]{IEventBus.class}, modEventBus);
            // 装了 FancyMenu 时把内置标题图与幻灯片图释放到 config/fancymenu 下，供开屏菜单直接引用。
            if (OptionalMods.isLoaded("fancymenu")) {
                io.github.jasonsimpart.util.FancyMenuAssetExporter.export();
            }
        }
    }

    private static void commonSetup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(io.github.jasonsimpart.content.configuration.ConfigurationModulePlacementHelper::register);
    }
}
