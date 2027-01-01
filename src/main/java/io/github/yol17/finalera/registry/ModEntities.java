package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.entity.Stethacanthus;
import io.github.yol17.finalera.entity.Orthocone;
import io.github.yol17.finalera.entity.Trilobite;
import io.github.yol17.finalera.entity.Goniatite;
import io.github.yol17.finalera.entity.Amphicentrum;
import io.github.yol17.finalera.entity.Listracanthus;
import io.github.yol17.finalera.entity.Edestus;
import io.github.yol17.finalera.entity.Iniopteryx;
import io.github.yol17.finalera.entity.Dracopristis;
import io.github.yol17.finalera.entity.Megarachne;
import io.github.yol17.finalera.entity.Stenodictya;
import io.github.yol17.finalera.entity.Meganeura;
import io.github.yol17.finalera.entity.Petrolacosaurus;
import io.github.yol17.finalera.entity.Ianthodon;
import io.github.yol17.finalera.entity.Ianthasaurus;
import io.github.yol17.finalera.entity.Desmatodon;
import io.github.yol17.finalera.entity.Limnoscelis;
import io.github.yol17.finalera.entity.Ophiacodon;
import io.github.yol17.finalera.entity.Hibbertopterus;
import io.github.yol17.finalera.entity.Strepsodus;
import io.github.yol17.finalera.entity.Pholiderpeton;
import io.github.yol17.finalera.entity.WildAnimal;
import io.github.yol17.finalera.entity.WaterFauna;
import io.github.yol17.finalera.entity.Bandringa;
import io.github.yol17.finalera.entity.Tullimonstrum;
import io.github.yol17.finalera.entity.Orthacanthus;
import io.github.yol17.finalera.entity.Eophrynus;
import io.github.yol17.finalera.entity.Eoscorpius;
import io.github.yol17.finalera.entity.Arthrolycosa;
import io.github.yol17.finalera.entity.Mazothairos;
import io.github.yol17.finalera.entity.Arthropleura;
import io.github.yol17.finalera.entity.Phlegethontia;
import io.github.yol17.finalera.entity.Actiobates;
import io.github.yol17.finalera.entity.Amphibamus;
import io.github.yol17.finalera.entity.Diplocaulus;
import io.github.yol17.finalera.entity.Anthracodromeus;
import io.github.yol17.finalera.entity.Carbonodraco;
import io.github.yol17.finalera.entity.Melanedaphodon;
import io.github.yol17.finalera.entity.ThrownBolas;
import io.github.yol17.finalera.entity.ThrownDart;
import io.github.yol17.finalera.entity.ThrownTarBomb;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.entity.Acantherpestes;
import io.github.yol17.finalera.entity.Archaeothyris;
import io.github.yol17.finalera.entity.Elonichthys;
import io.github.yol17.finalera.entity.Rhabdoderma;
import io.github.yol17.finalera.entity.Megalichthys;
import io.github.yol17.finalera.entity.Gnathorhiza;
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
            () -> EntityType.Builder.of(Gasparinisaura::new, MobCategory.CREATURE).sized(0.55F, 0.85F).eyeHeight(0.78F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":gasparinisaura"));

    public static final DeferredHolder<EntityType<?>, EntityType<Amargasaurus>> AMARGASAURUS = ENTITIES.register("amargasaurus",
            () -> EntityType.Builder.of(Amargasaurus::new, MobCategory.CREATURE).sized(2.2F, 2.6F).eyeHeight(1.9F)
                    .passengerAttachments(2.1F).clientTrackingRange(10).build(FinalEra.MOD_ID + ":amargasaurus"));

    public static final DeferredHolder<EntityType<?>, EntityType<Carnotaurus>> CARNOTAURUS = ENTITIES.register("carnotaurus",
            () -> EntityType.Builder.of(Carnotaurus::new, MobCategory.CREATURE).sized(1.4F, 2.9F).eyeHeight(2.7F)
                    .passengerAttachments(2.6F).clientTrackingRange(10).build(FinalEra.MOD_ID + ":carnotaurus"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> VINCELESTES = ENTITIES.register("vincelestes",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(0.35F, 0.3F).eyeHeight(0.2F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":vincelestes"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> PATAGONIAEMYS = ENTITIES.register("patagoniaemys",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(0.9F, 0.55F).eyeHeight(0.35F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":patagoniaemys"));

    public static final DeferredHolder<EntityType<?>, EntityType<AncientAnimal>> YAMINUECHELYS = ENTITIES.register("yaminuechelys",
            () -> EntityType.Builder.of(AncientAnimal::new, MobCategory.CREATURE).sized(0.75F, 0.32F).eyeHeight(0.25F)
                    .clientTrackingRange(8).build(FinalEra.MOD_ID + ":yaminuechelys"));

    public static final DeferredHolder<EntityType<?>, EntityType<Patagotitan>> PATAGOTITAN = ENTITIES.register("patagotitan",
            () -> EntityType.Builder.of(Patagotitan::new, MobCategory.CREATURE).sized(4.2F, 6.0F).eyeHeight(5.6F).passengerAttachments(5.95F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":patagotitan"));

    public static final DeferredHolder<EntityType<?>, EntityType<Buitreraptor>> BUITRERAPTOR = ENTITIES.register("buitreraptor",
            () -> EntityType.Builder.of(Buitreraptor::new, MobCategory.CREATURE).sized(0.4F, 0.72F).eyeHeight(0.66F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":buitreraptor"));

    public static final DeferredHolder<EntityType<?>, EntityType<Patagopelta>> PATAGOPELTA = ENTITIES.register("patagopelta",
            () -> EntityType.Builder.of(Patagopelta::new, MobCategory.CREATURE).sized(0.95F, 0.75F).eyeHeight(0.45F)
                    .clientTrackingRange(10).build(FinalEra.MOD_ID + ":patagopelta"));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownBolas>> BOLAS = ENTITIES.register("bolas",
            () -> EntityType.Builder.<ThrownBolas>of(ThrownBolas::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(10).build(FinalEra.MOD_ID + ":bolas"));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownTarBomb>> TAR_BOMB = ENTITIES.register("tar_bomb",
            () -> EntityType.Builder.<ThrownTarBomb>of(ThrownTarBomb::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(4).updateInterval(5).build(FinalEra.MOD_ID + ":tar_bomb"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownDart>> DNA_DART = ENTITIES.register("dna_dart",
            () -> EntityType.Builder.<ThrownDart>of(ThrownDart::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(5).build(FinalEra.MOD_ID + ":dna_dart"));

    // Carbonífero
    public static final DeferredHolder<EntityType<?>, EntityType<Melanedaphodon>> MELANEDAPHODON = wild("melanedaphodon", Melanedaphodon::new, MobCategory.CREATURE, 0.8F, 0.75F, 0.55F);
    public static final DeferredHolder<EntityType<?>, EntityType<Carbonodraco>> CARBONODRACO = wild("carbonodraco", Carbonodraco::new, MobCategory.CREATURE, 0.36F, 0.27F, 0.17F);
    public static final DeferredHolder<EntityType<?>, EntityType<Anthracodromeus>> ANTHRACODROMEUS = wild("anthracodromeus", Anthracodromeus::new, MobCategory.CREATURE, 0.3F, 0.25F, 0.14F);
    public static final DeferredHolder<EntityType<?>, EntityType<Amphibamus>> AMPHIBAMUS = wild("amphibamus", Amphibamus::new, MobCategory.CREATURE, 0.3F, 0.25F, 0.15F);
    public static final DeferredHolder<EntityType<?>, EntityType<Phlegethontia>> PHLEGETHONTIA = wild("phlegethontia", Phlegethontia::new, MobCategory.CREATURE, 0.5F, 0.25F, 0.12F);
    public static final DeferredHolder<EntityType<?>, EntityType<Arthropleura>> ARTHROPLEURA = wild("arthropleura", Arthropleura::new, MobCategory.CREATURE, 1.1F, 0.45F, 0.3F);
    public static final DeferredHolder<EntityType<?>, EntityType<Mazothairos>> MAZOTHAIROS = wild("mazothairos", Mazothairos::new, MobCategory.AMBIENT, 0.7F, 0.42F, 0.25F);
    public static final DeferredHolder<EntityType<?>, EntityType<Acantherpestes>> ACANTHERPESTES = wild("acantherpestes", Acantherpestes::new, MobCategory.CREATURE, 0.5F, 0.27F, 0.17F);
    public static final DeferredHolder<EntityType<?>, EntityType<Archaeothyris>> ARCHAEOTHYRIS = wild("archaeothyris", Archaeothyris::new, MobCategory.CREATURE, 0.4F, 0.32F, 0.24F);
    public static final DeferredHolder<EntityType<?>, EntityType<Elonichthys>> ELONICHTHYS = wild("elonichthys", Elonichthys::new, MobCategory.WATER_AMBIENT, 0.32F, 0.28F, 0.17F);
    public static final DeferredHolder<EntityType<?>, EntityType<Rhabdoderma>> RHABDODERMA = wild("rhabdoderma", Rhabdoderma::new, MobCategory.WATER_AMBIENT, 0.38F, 0.32F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Megalichthys>> MEGALICHTHYS = wild("megalichthys", Megalichthys::new, MobCategory.WATER_CREATURE, 0.95F, 0.6F, 0.38F);
    public static final DeferredHolder<EntityType<?>, EntityType<Gnathorhiza>> GNATHORHIZA = wild("gnathorhiza", Gnathorhiza::new, MobCategory.WATER_CREATURE, 0.42F, 0.25F, 0.16F);
    public static final DeferredHolder<EntityType<?>, EntityType<Eoscorpius>> EOSCORPIUS = wild("eoscorpius", Eoscorpius::new, MobCategory.MONSTER, 0.55F, 0.3F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Arthrolycosa>> ARTHROLYCOSA = wild("arthrolycosa", Arthrolycosa::new, MobCategory.AMBIENT, 0.7F, 0.42F, 0.29F);
    public static final DeferredHolder<EntityType<?>, EntityType<Eophrynus>> EOPHRYNUS = wild("eophrynus", Eophrynus::new, MobCategory.AMBIENT, 0.55F, 0.33F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Pholiderpeton>> PHOLIDERPETON = wild("pholiderpeton", Pholiderpeton::new, MobCategory.WATER_CREATURE, 1.3F, 0.65F, 0.42F);
    public static final DeferredHolder<EntityType<?>, EntityType<Strepsodus>> STREPSODUS = wild("strepsodus", Strepsodus::new, MobCategory.WATER_CREATURE, 1.3F, 0.85F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<Hibbertopterus>> HIBBERTOPTERUS = wild("hibbertopterus", Hibbertopterus::new, MobCategory.CREATURE, 1.3F, 0.65F, 0.45F);
    public static final DeferredHolder<EntityType<?>, EntityType<Ophiacodon>> OPHIACODON = wild("ophiacodon", Ophiacodon::new, MobCategory.CREATURE, 1.0F, 1.0F, 0.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<Limnoscelis>> LIMNOSCELIS = wild("limnoscelis", Limnoscelis::new, MobCategory.CREATURE, 0.95F, 0.7F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<Desmatodon>> DESMATODON = wild("desmatodon", Desmatodon::new, MobCategory.CREATURE, 1.2F, 1.1F, 0.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<Ianthasaurus>> IANTHASAURUS = wild("ianthasaurus", Ianthasaurus::new, MobCategory.CREATURE, 0.42F, 0.45F, 0.22F);
    public static final DeferredHolder<EntityType<?>, EntityType<Ianthodon>> IANTHODON = wild("ianthodon", Ianthodon::new, MobCategory.CREATURE, 0.45F, 0.4F, 0.28F);
    public static final DeferredHolder<EntityType<?>, EntityType<Petrolacosaurus>> PETROLACOSAURUS = wild("petrolacosaurus", Petrolacosaurus::new, MobCategory.CREATURE, 0.3F, 0.27F, 0.18F);
    public static final DeferredHolder<EntityType<?>, EntityType<Meganeura>> MEGANEURA = wild("meganeura", Meganeura::new, MobCategory.AMBIENT, 0.7F, 0.42F, 0.25F);
    public static final DeferredHolder<EntityType<?>, EntityType<Stenodictya>> STENODICTYA = wild("stenodictya", Stenodictya::new, MobCategory.AMBIENT, 0.5F, 0.32F, 0.18F);
    public static final DeferredHolder<EntityType<?>, EntityType<Megarachne>> MEGARACHNE = wild("megarachne", Megarachne::new, MobCategory.CREATURE, 0.65F, 0.38F, 0.26F);
    public static final DeferredHolder<EntityType<?>, EntityType<Diplocaulus>> DIPLOCAULUS = wild("diplocaulus", Diplocaulus::new, MobCategory.WATER_CREATURE, 0.6F, 0.3F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Actiobates>> ACTIOBATES = wild("actiobates", Actiobates::new, MobCategory.CREATURE, 0.35F, 0.27F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Dracopristis>> DRACOPRISTIS = wild("dracopristis", Dracopristis::new, MobCategory.WATER_CREATURE, 0.95F, 0.5F, 0.28F);
    public static final DeferredHolder<EntityType<?>, EntityType<Iniopteryx>> INIOPTERYX = wild("iniopteryx", Iniopteryx::new, MobCategory.WATER_AMBIENT, 0.4F, 0.3F, 0.18F);
    public static final DeferredHolder<EntityType<?>, EntityType<Edestus>> EDESTUS = wild("edestus", Edestus::new, MobCategory.WATER_CREATURE, 2.2F, 1.5F, 0.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<Listracanthus>> LISTRACANTHUS = wild("listracanthus", Listracanthus::new, MobCategory.WATER_CREATURE, 0.7F, 0.5F, 0.28F);
    public static final DeferredHolder<EntityType<?>, EntityType<Amphicentrum>> AMPHICENTRUM = wild("amphicentrum", Amphicentrum::new, MobCategory.WATER_AMBIENT, 0.35F, 0.35F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Orthacanthus>> ORTHACANTHUS = wild("orthacanthus", Orthacanthus::new, MobCategory.WATER_CREATURE, 0.9F, 0.6F, 0.33F);
    public static final DeferredHolder<EntityType<?>, EntityType<Tullimonstrum>> TULLIMONSTRUM = wild("tullimonstrum", Tullimonstrum::new, MobCategory.WATER_AMBIENT, 0.35F, 0.27F, 0.15F);
    public static final DeferredHolder<EntityType<?>, EntityType<Bandringa>> BANDRINGA = wild("bandringa", Bandringa::new, MobCategory.WATER_AMBIENT, 0.4F, 0.27F, 0.15F);
    public static final DeferredHolder<EntityType<?>, EntityType<Goniatite>> GONIATITE = wild("goniatite", Goniatite::new, MobCategory.WATER_AMBIENT, 0.4F, 0.4F, 0.2F);
    public static final DeferredHolder<EntityType<?>, EntityType<Trilobite>> TRILOBITE = wild("trilobite", Trilobite::new, MobCategory.WATER_AMBIENT, 0.45F, 0.25F, 0.15F);
    public static final DeferredHolder<EntityType<?>, EntityType<Orthocone>> ORTHOCONE = wild("orthocone", Orthocone::new, MobCategory.WATER_CREATURE, 0.9F, 0.6F, 0.3F);
    public static final DeferredHolder<EntityType<?>, EntityType<Stethacanthus>> STETHACANTHUS = wild("stethacanthus", Stethacanthus::new, MobCategory.WATER_CREATURE, 1.2F, 0.8F, 0.45F);

    // Los titanes. La caja es la del medio del cuerpo: se les pega en los pedazos, ver TitanPart.
    public static final DeferredHolder<EntityType<?>, EntityType<TitanArthropleura>> TITAN_ARTHROPLEURA = ENTITIES.register("titan_arthropleura",
            () -> EntityType.Builder.of(TitanArthropleura::new, MobCategory.MISC).sized(3.4F, 2.4F).eyeHeight(1.8F).fireImmune().clientTrackingRange(12).updateInterval(1).build(FinalEra.MOD_ID + ":titan_arthropleura"));

    public static final DeferredHolder<EntityType<?>, EntityType<TitanPholiderpeton>> TITAN_PHOLIDERPETON = ENTITIES.register("titan_pholiderpeton",
            () -> EntityType.Builder.of(TitanPholiderpeton::new, MobCategory.MISC).sized(2.4F, 2.2F).eyeHeight(1.9F).fireImmune().clientTrackingRange(12).updateInterval(1).build(FinalEra.MOD_ID + ":titan_pholiderpeton"));
    public static final DeferredHolder<EntityType<?>, EntityType<TitanMeganeura>> TITAN_MEGANEURA = ENTITIES.register("titan_meganeura",
            () -> EntityType.Builder.of(TitanMeganeura::new, MobCategory.MISC).sized(2.0F, 3.2F).eyeHeight(2.6F).fireImmune().clientTrackingRange(12).updateInterval(1).build(FinalEra.MOD_ID + ":titan_meganeura"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownGasBottle>> GAS_BOTTLE = ENTITIES.register("gas_bottle",
            () -> EntityType.Builder.<ThrownGasBottle>of(ThrownGasBottle::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(4).updateInterval(5).build(FinalEra.MOD_ID + ":gas_bottle"));

    /** Lo que deja la marea y el árbol que se cae: se dibujan con lo de otros. */
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.yol17.finalera.entity.Stranded>> STRANDED = ENTITIES.register("stranded",
            () -> EntityType.Builder.of(io.github.yol17.finalera.entity.Stranded::new, MobCategory.MISC).sized(1.3F, 0.5F).clientTrackingRange(12).updateInterval(20).build(FinalEra.MOD_ID + ":stranded"));
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.yol17.finalera.entity.FallingTree>> FALLING_TREE = ENTITIES.register("falling_tree",
            () -> EntityType.Builder.of(io.github.yol17.finalera.entity.FallingTree::new, MobCategory.MISC).sized(0.5F, 0.5F).fireImmune().clientTrackingRange(10).updateInterval(20).build(FinalEra.MOD_ID + ":falling_tree"));

    private static <T extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<T>> wild(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, float eye) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, category).sized(width, height).eyeHeight(eye).clientTrackingRange(8).build(FinalEra.MOD_ID + ":" + name));
    }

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
        event.put(MELANEDAPHODON.get(), Melanedaphodon.createAttributes().build());
        event.put(CARBONODRACO.get(), Carbonodraco.createAttributes().build());
        event.put(ANTHRACODROMEUS.get(), Anthracodromeus.createAttributes().build());
        event.put(AMPHIBAMUS.get(), Amphibamus.createAttributes().build());
        event.put(PHLEGETHONTIA.get(), Phlegethontia.createAttributes().build());
        event.put(TITAN_PHOLIDERPETON.get(), Titan.createAttributes().build());
        event.put(TITAN_MEGANEURA.get(), Titan.createAttributes().build());
        event.put(TITAN_ARTHROPLEURA.get(), Titan.createAttributes().build());
        event.put(ARTHROPLEURA.get(), Arthropleura.createAttributes().build());
        event.put(MAZOTHAIROS.get(), Mazothairos.createAttributes().build());
        event.put(ACANTHERPESTES.get(), Acantherpestes.createAttributes().build());
        event.put(ARCHAEOTHYRIS.get(), Archaeothyris.createAttributes().build());
        event.put(ELONICHTHYS.get(), Elonichthys.createAttributes().build());
        event.put(RHABDODERMA.get(), Rhabdoderma.createAttributes().build());
        event.put(MEGALICHTHYS.get(), Megalichthys.createAttributes().build());
        event.put(GNATHORHIZA.get(), Gnathorhiza.createAttributes().build());
        event.put(EOSCORPIUS.get(), Eoscorpius.createAttributes().build());
        event.put(ARTHROLYCOSA.get(), Arthrolycosa.createAttributes().build());
        event.put(EOPHRYNUS.get(), Eophrynus.createAttributes().build());
        event.put(PHOLIDERPETON.get(), Pholiderpeton.createAttributes().build());
        event.put(STREPSODUS.get(), Strepsodus.createAttributes().build());
        event.put(HIBBERTOPTERUS.get(), Hibbertopterus.createAttributes().build());
        event.put(OPHIACODON.get(), Ophiacodon.createAttributes().build());
        event.put(LIMNOSCELIS.get(), Limnoscelis.createAttributes().build());
        event.put(DESMATODON.get(), Desmatodon.createAttributes().build());
        event.put(IANTHASAURUS.get(), Ianthasaurus.createAttributes().build());
        event.put(IANTHODON.get(), Ianthodon.createAttributes().build());
        event.put(PETROLACOSAURUS.get(), Petrolacosaurus.createAttributes().build());
        event.put(MEGANEURA.get(), Meganeura.createAttributes().build());
        event.put(STENODICTYA.get(), Stenodictya.createAttributes().build());
        event.put(DIPLOCAULUS.get(), Diplocaulus.createAttributes().build());
        event.put(ACTIOBATES.get(), Actiobates.createAttributes().build());
        event.put(MEGARACHNE.get(), Megarachne.createAttributes().build());
        event.put(DRACOPRISTIS.get(), Dracopristis.createAttributes().build());
        event.put(INIOPTERYX.get(), Iniopteryx.createAttributes().build());
        event.put(EDESTUS.get(), Edestus.createAttributes().build());
        event.put(LISTRACANTHUS.get(), Listracanthus.createAttributes().build());
        event.put(GONIATITE.get(), Goniatite.createAttributes().build());
        event.put(TRILOBITE.get(), Trilobite.createAttributes().build());
        event.put(ORTHOCONE.get(), Orthocone.createAttributes().build());
        event.put(STETHACANTHUS.get(), Stethacanthus.createAttributes().build());
        event.put(AMPHICENTRUM.get(), Amphicentrum.createAttributes().build());
        event.put(ORTHACANTHUS.get(), Orthacanthus.createAttributes().build());
        event.put(TULLIMONSTRUM.get(), Tullimonstrum.createAttributes().build());
        event.put(BANDRINGA.get(), Bandringa.createAttributes().build());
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
        event.register(MELANEDAPHODON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CARBONODRACO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ANTHRACODROMEUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AMPHIBAMUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawnAshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PHLEGETHONTIA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawnAshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ARTHROPLEURA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MAZOTHAIROS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ACANTHERPESTES.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ARCHAEOTHYRIS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                io.github.yol17.finalera.entity.Dinosaur::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ELONICHTHYS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                io.github.yol17.finalera.entity.RiverFish::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(RHABDODERMA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                io.github.yol17.finalera.entity.RiverFish::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MEGALICHTHYS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                io.github.yol17.finalera.entity.RiverFish::canSpawnInPool, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(GNATHORHIZA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                io.github.yol17.finalera.entity.RiverFish::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EOSCORPIUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Eoscorpius::canSpawnInCave, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ARTHROLYCOSA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EOPHRYNUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PHOLIDERPETON.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(STREPSODUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawnDeep, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HIBBERTOPTERUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawnAshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(OPHIACODON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(LIMNOSCELIS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DESMATODON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(IANTHASAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(IANTHODON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PETROLACOSAURUS.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MEGANEURA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(STENODICTYA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DIPLOCAULUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ACTIOBATES.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawnAshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MEGARACHNE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildAnimal::canSpawnAshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DRACOPRISTIS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawnDeep, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(INIOPTERYX.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EDESTUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Edestus::canSpawnOffshore, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(LISTRACANTHUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawnDeep, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(GONIATITE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(TRILOBITE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Trilobite::canSpawnSinking, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ORTHOCONE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawnDeep, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(STETHACANTHUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawnDeep, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AMPHICENTRUM.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ORTHACANTHUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(TULLIMONSTRUM.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BANDRINGA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterFauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {
    }
}
