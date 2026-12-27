package io.github.jasonsimpart.createdelightcore;

import com.mojang.logging.LogUtils;
import io.github.jasonsimpart.createdelightcore.content.fluid.ItemFluidContainers;
import io.github.jasonsimpart.createdelightcore.compat.createdieselgenerators.BulkFermenterPartialModels;
import io.github.jasonsimpart.createdelightcore.compat.createenchantmentindustry.TetraScrollPrinterCompat;
import io.github.jasonsimpart.createdelightcore.compat.ftbranks.FTBRanksCompat;
import io.github.jasonsimpart.createdelightcore.compat.ftbranks.SponsorRewardHandler;
import io.github.jasonsimpart.createdelightcore.content.event.TeleportHandler;
import io.github.jasonsimpart.createdelightcore.data.CDCoreDatagen;
import io.github.jasonsimpart.createdelightcore.eventhandlers.ForgeEventsHandler;
import io.github.jasonsimpart.createdelightcore.eventhandlers.ModEventHandler;
import io.github.jasonsimpart.createdelightcore.network.CDNetwork;
import io.github.jasonsimpart.createdelightcore.registry.*;
import io.github.jasonsimpart.createdelightcore.server.ItemEntityEvent;
import io.github.jasonsimpart.createdelightcore.util.FancyMenuAssetExporter;
import io.github.jasonsimpart.createdelightcore.util.ExtendedAePackageInitialization;
import io.github.jasonsimpart.createdelightcore.util.ExtendedAeConfigurationRecovery;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.slf4j.Logger;
import plus.dragons.createcentralkitchen.dragonLibLegacy.init.SafeRegistrate;

@Mod(CreateDelightCore.MODID)
public class CreateDelightCore {
    public static final String MODID = "createdelightcore";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final SafeRegistrate REGISTRATE = new SafeRegistrate(MODID);

    public CreateDelightCore() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> io.github.jasonsimpart.createdelightcore.content.cooler.SnowmanCoolerModels::init);
        modEventBus.addListener(this::verifyExtendedAeInitialization);
        modEventBus.addListener(ItemFluidContainers::onLoadComplete);
        if (ModList.get().isLoaded("kaleidoscope_tavern")) {
            modEventBus.addListener((FMLLoadCompleteEvent e) ->
                    io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelFluidOutput.onLoadComplete(e));
        }
        if (ModList.get().isLoaded("createdieselgenerators")) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> BulkFermenterPartialModels::init);
        }
        CDNetwork.register();
        MinecraftForge.EVENT_BUS.register(ItemEntityEvent.class);
        MinecraftForge.EVENT_BUS.register(ForgeEventsHandler.class);
        modEventBus.register(ModEventHandler.class);
        MinecraftForge.EVENT_BUS.register(new TeleportHandler());
        SponsorRewardHandler.register();
        if (ModList.get().isLoaded("create_enchantment_industry") && ModList.get().isLoaded("tetra")) {
            TetraScrollPrinterCompat.register(modEventBus);
        }
        if (ModList.get().isLoaded("ftbranks")) {
            FTBRanksCompat.register();
        }
        if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("fancymenu")) {
            FancyMenuAssetExporter.export();
        }
        CDItems.init();
        if (ModList.get().isLoaded("curios")) {
            io.github.jasonsimpart.createdelightcore.content.bracer.BracerEvents.register(modEventBus);
        }
        CDFluids.init();
        CDBlocks.init();
        CDBlockEntities.init();
        CDArmInteractionPointTypes.init();
        CDCreativeTabs.register(modEventBus);
        CDMenus.register(modEventBus);
        CDRecipeTypes.register(modEventBus);

        REGISTRATE.registerEventListeners(modEventBus);

        CDTags.init();
        CDCoreDatagen.init();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CDConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CDConfig.SERVER_SPEC);
    }

    private void verifyExtendedAeInitialization(FMLLoadCompleteEvent event) {
        ModList.get().getModContainerById("expatternprovider")
                .filter(mod -> ExtendedAePackageInitialization.SUPPORTED_VERSION
                        .equals(mod.getModInfo().getVersion().toString()))
                .ifPresent(mod -> {
                    event.enqueueWork(() -> {
                        ExtendedAePackageInitialization.STARTUP.recoverConfigurationIfMissing(
                                ExtendedAeConfigurationRecovery::loadRegisteredConfig);
                        ExtendedAePackageInitialization.STARTUP.verifyComplete();
                        LOGGER.info("[CDCore][ExtendedAE] Packing tape whitelist initialized after config load");
                    });
                });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
