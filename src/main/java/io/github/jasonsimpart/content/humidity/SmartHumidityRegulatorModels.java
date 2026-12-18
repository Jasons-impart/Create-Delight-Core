package io.github.jasonsimpart.content.humidity;

import net.neoforged.fml.common.EventBusSubscriber;
import io.github.jasonsimpart.CreateDelightCore;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid = CreateDelightCore.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SmartHumidityRegulatorModels {
    private SmartHumidityRegulatorModels() { }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        // Ensure the independent rotating model is baked even though no blockstate references it.
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(CreateDelightCore.MODID,
                        "block/smart_humidity_regulator/cog")));
    }
}
