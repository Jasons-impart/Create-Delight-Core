package io.github.jasonsimpart.registry;

import io.github.jasonsimpart.CreateDelightCore;
import io.github.jasonsimpart.content.entity.PhantomArrowEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CreateDelightCore.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<PhantomArrowEntity>> PHANTOM_ARROW =
            ENTITIES.register("phantom_arrow", () -> EntityType.Builder.<PhantomArrowEntity>of(PhantomArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .build("phantom_arrow"));

    private ModEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
    }
}
