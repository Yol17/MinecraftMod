package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.entity.ThrownBolas;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.AncientAnimal;
import io.github.yol17.finalera.entity.Buitreraptor;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Gasparinisaura;
import io.github.yol17.finalera.entity.Patagopelta;
import io.github.yol17.finalera.entity.Patagotitan;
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
            () -> EntityType.Builder.of(Carnotaurus::new, MobCategory.CREATURE).sized(1.4F, 2.9F).eyeHeight(2.7F)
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

    public static final DeferredHolder<EntityType<?>, EntityType<Patagotitan>> PATAGOTITAN = ENTITIES.register("patagotitan",
            () -> EntityType.Builder.of(Patagotitan::new, MobCategory.CREATURE).sized(4.2F, 6.0F).eyeHeight(5.6F).passengerAttachments(5.75F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":patagotitan"));

    public static final DeferredHolder<EntityType<?>, EntityType<Buitreraptor>> BUITRERAPTOR = ENTITIES.register("buitreraptor",
            () -> EntityType.Builder.of(Buitreraptor::new, MobCategory.CREATURE).sized(0.4F, 0.7F).eyeHeight(0.62F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":buitreraptor"));

    public static final DeferredHolder<EntityType<?>, EntityType<Patagopelta>> PATAGOPELTA = ENTITIES.register("patagopelta",
            () -> EntityType.Builder.of(Patagopelta::new, MobCategory.CREATURE).sized(0.95F, 0.85F).eyeHeight(0.55F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":patagopelta"));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownBolas>> BOLAS = ENTITIES.register("bolas",
            () -> EntityType.Builder.<ThrownBolas>of(ThrownBolas::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(10).build(FinalEra.MOD_ID + ":bolas"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GASPARINISAURA.get(), Gasparinisaura.createAttributes().build());
        event.put(AMARGASAURUS.get(), Amargasaurus.createAttributes().build());
        event.put(CARNOTAURUS.get(), Carnotaurus.createAttributes().build());
        event.put(PATAGOTITAN.get(), Patagotitan.createAttributes().build());
        event.put(BUITRERAPTOR.get(), Buitreraptor.createAttributes().build());
        event.put(PATAGOPELTA.get(), Patagopelta.createAttributes().build());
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
        event.register(PATAGOTITAN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BUITRERAPTOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PATAGOPELTA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        for (EntityType<AncientAnimal> type : List.of(VINCELESTES.get(), PATAGONIAEMYS.get(), YAMINUECHELYS.get())) {
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    AncientAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private ModEntities() {
    }
}
