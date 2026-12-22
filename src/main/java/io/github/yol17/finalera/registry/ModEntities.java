package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Gasparinisaura;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, FinalEra.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Gasparinisaura>> GASPARINISAURA = ENTITIES.register("gasparinisaura",
            () -> EntityType.Builder.of(Gasparinisaura::new, MobCategory.CREATURE).sized(0.7F, 0.95F).eyeHeight(0.85F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":gasparinisaura"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GASPARINISAURA.get(), Gasparinisaura.createAttributes().build());
    }

    private ModEntities() {
    }
}
