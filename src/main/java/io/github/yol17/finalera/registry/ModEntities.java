package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.AncientAnimal;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Gasparinisaura;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, FinalEra.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Gasparinisaura>> GASPARINISAURA = ENTITIES.register("gasparinisaura",
            () -> EntityType.Builder.of(Gasparinisaura::new, MobCategory.CREATURE).sized(0.55F, 0.75F).eyeHeight(0.68F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":gasparinisaura"));

    public static final DeferredHolder<EntityType<?>, EntityType<Amargasaurus>> AMARGASAURUS = ENTITIES.register("amargasaurus",
            () -> EntityType.Builder.of(Amargasaurus::new, MobCategory.CREATURE).sized(2.3F, 3.0F).eyeHeight(2.9F)
                    .passengerAttachments(2.45F).clientTrackingRange(10).build(FinalEra.MOD_ID + ":amargasaurus"));

    public static final DeferredHolder<EntityType<?>, EntityType<Carnotaurus>> CARNOTAURUS = ENTITIES.register("carnotaurus",
            () -> EntityType.Builder.of(Carnotaurus::new, MobCategory.CREATURE).sized(2.1F, 3.6F).eyeHeight(3.4F)
                    .passengerAttachments(2.95F).clientTrackingRange(10).build(FinalEra.MOD_ID + ":carnotaurus"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> VINCELESTES = ENTITIES.register("vincelestes",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(0.45F, 0.4F).eyeHeight(0.3F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":vincelestes"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> PATAGONIAEMYS = ENTITIES.register("patagoniaemys",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(1.1F, 0.75F).eyeHeight(0.5F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":patagoniaemys"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> YAMINUECHELYS = ENTITIES.register("yaminuechelys",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(0.7F, 0.4F).eyeHeight(0.3F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":yaminuechelys"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GASPARINISAURA.get(), Gasparinisaura.createAttributes().build());
        event.put(AMARGASAURUS.get(), Amargasaurus.createAttributes().build());
        event.put(CARNOTAURUS.get(), Carnotaurus.createAttributes().build());
        event.put(VINCELESTES.get(), AncientAnimal.mammal().build());
        event.put(PATAGONIAEMYS.get(), AncientAnimal.turtle().build());
        event.put(YAMINUECHELYS.get(), AncientAnimal.turtle().build());
    }

    public static void registerSpawns(RegisterSpawnPlacementsEvent event) {
        event.register(GASPARINISAURA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AMARGASAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CARNOTAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        for (EntityType<AncientAnimal> type : List.of(VINCELESTES.get(), PATAGONIAEMYS.get(), YAMINUECHELYS.get())) {
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    AncientAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private ModEntities() {
    }
}
