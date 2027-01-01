package io.github.yol17.finalera.notebook;

import io.github.yol17.finalera.world.ModBiomes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.resources.ResourceKey;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Las páginas que se descubren. Cada una pertenece a un episodio, que es una parada de la línea de tiempo. */
public enum Page {
    PLACE_310(Era.PANTANO, () -> Blocks.MUD),
    REEDBED(Era.PANTANO, ModBiomes.CALAMITES_MARSH, () -> ModBlocks.CALAMITES.get()),
    RANGE(Era.PANTANO, ModBiomes.PANGEA_RANGE, () -> ModBlocks.CORDAITES_LEAVES.get()),
    CYCLOTHEM(Era.PANTANO, ModBlocks.BLACK_SHALE),
    LEPIDODENDRON(Era.PANTANO, ModBlocks.LEPIDODENDRON_LOG, ModBlocks.LEPIDODENDRON_LEAVES, ModBlocks.LEPIDODENDRON_WOOD),
    CALAMITES(Era.PANTANO, ModBlocks.CALAMITES),
    SIGILLARIA(Era.PANTANO, ModBlocks.SIGILLARIA_LOG, ModBlocks.SIGILLARIA_LEAVES, ModBlocks.SIGILLARIA_WOOD),
    CORDAITES(Era.PANTANO, ModBlocks.CORDAITES_LEAVES, ModBlocks.CORDAITES_LOG, ModBlocks.CORDAITES_WOOD),
    GIANT_FERN(Era.PANTANO, ModBlocks.PSARONIUS_CROWN, ModBlocks.PSARONIUS_TRUNK, ModBlocks.TREE_FERN),
    MEDULLOSA(Era.PANTANO, ModBlocks.MEDULLOSA),
    SPHENOPHYLLUM(Era.PANTANO, ModBlocks.SPHENOPHYLLUM),
    MARIOPTERIS(Era.PANTANO, ModBlocks.MARIOPTERIS),
    PEAT(Era.PANTANO, ModBlocks.PEAT),
    SIDERITE(Era.PANTANO, ModBlocks.SIDERITE_NODULE),
    PYRITE(Era.PANTANO, ModBlocks.PYRITE_ORE),
    PYRITE_SUN(Era.PANTANO, ModBlocks.PYRITE_SUN),
    VIVIANITE(Era.PANTANO, ModBlocks.VIVIANITE),
    ANTHRACITE(Era.PANTANO, ModBlocks.ANTHRACITE_ORE, ModBlocks.IRIDESCENT_ANTHRACITE),
    VEIN_QUARTZ(Era.PANTANO, ModBlocks.VEIN_QUARTZ),
    DRIPSTONE(Era.PANTANO, ModBlocks.STALACTITE, ModBlocks.CAVE_COLUMN, ModBlocks.STONE_CURTAIN),
    CAVE_PEARLS(Era.PANTANO, ModBlocks.CAVE_PEARLS),
    GYPSUM_FLOWER(Era.PANTANO, ModBlocks.GYPSUM_FLOWER),
    STIGMARIA(Era.PANTANO, ModBlocks.STIGMARIA_ROOT),
    FIREDAMP(Era.PANTANO, ModBlocks.BUBBLING_MUD, ModBlocks.SWAMP_GAS),
    NACRE_BED(Era.PANTANO, ModBlocks.NACRE_BED),
    FERN_SHALE(Era.PANTANO, ModBlocks.FERN_SHALE),
    CAST_LOG(Era.PANTANO, ModBlocks.CAST_LOG),
    FOOTPRINTS(Era.PANTANO, ModBlocks.FOOTPRINTS),
    CRACKED_ROCK(Era.PANTANO, ModBlocks.CRACKED_ROCK),
    PETRIFIED_SEA(Era.PANTANO, ModBlocks.PETRIFIED_SEABED, ModBlocks.RED_MUDSTONE),
    DUNKLEOSTEUS(Era.PANTANO, ModBlocks.DUNKLEOSTEUS_FOSSIL),
    BOTHRIOLEPIS(Era.PANTANO, ModBlocks.BOTHRIOLEPIS_FOSSIL),
    HYNERPETON(Era.PANTANO, ModBlocks.HYNERPETON_FOSSIL),
    EURYPTERUS(Era.PANTANO, ModBlocks.EURYPTERUS_FOSSIL),
    AMERICASPIS(Era.PANTANO, ModBlocks.AMERICASPIS_FOSSIL),
    AMMONITE(Era.PANTANO, ModBlocks.AMMONITE_RIB, ModBlocks.AMMONITE_SHELL),
    MELANEDAPHODON(Era.PANTANO, ModEntities.MELANEDAPHODON::get, () -> ModItems.MELANEDAPHODON_SPAWN_EGG.toStack()),
    CARBONODRACO(Era.PANTANO, ModEntities.CARBONODRACO::get, () -> ModItems.CARBONODRACO_SPAWN_EGG.toStack()),
    ANTHRACODROMEUS(Era.PANTANO, ModEntities.ANTHRACODROMEUS::get, () -> ModItems.ANTHRACODROMEUS_SPAWN_EGG.toStack()),
    AMPHIBAMUS(Era.PANTANO, ModEntities.AMPHIBAMUS::get, () -> ModItems.AMPHIBAMUS_SPAWN_EGG.toStack()),
    PHLEGETHONTIA(Era.PANTANO, ModEntities.PHLEGETHONTIA::get, () -> ModItems.PHLEGETHONTIA_SPAWN_EGG.toStack()),
    ARTHROPLEURA(Era.PANTANO, ModEntities.ARTHROPLEURA::get, () -> ModItems.ARTHROPLEURA_SPAWN_EGG.toStack()),
    MAZOTHAIROS(Era.PANTANO, ModEntities.MAZOTHAIROS::get, () -> ModItems.MAZOTHAIROS_SPAWN_EGG.toStack()),
    ACANTHERPESTES(Era.PANTANO, ModEntities.ACANTHERPESTES::get, () -> ModItems.ACANTHERPESTES_SPAWN_EGG.toStack()),
    ELONICHTHYS(Era.PANTANO, ModEntities.ELONICHTHYS::get, () -> ModItems.ELONICHTHYS_SPAWN_EGG.toStack()),
    RHABDODERMA(Era.PANTANO, ModEntities.RHABDODERMA::get, () -> ModItems.RHABDODERMA_SPAWN_EGG.toStack()),
    MEGALICHTHYS(Era.PANTANO, ModEntities.MEGALICHTHYS::get, () -> ModItems.MEGALICHTHYS_SPAWN_EGG.toStack()),
    EOSCORPIUS(Era.PANTANO, ModEntities.EOSCORPIUS::get, () -> ModItems.EOSCORPIUS_SPAWN_EGG.toStack()),
    ARTHROLYCOSA(Era.PANTANO, ModEntities.ARTHROLYCOSA::get, () -> ModItems.ARTHROLYCOSA_SPAWN_EGG.toStack()),
    EOPHRYNUS(Era.PANTANO, ModEntities.EOPHRYNUS::get, () -> ModItems.EOPHRYNUS_SPAWN_EGG.toStack()),
    PHOLIDERPETON(Era.PANTANO, ModEntities.PHOLIDERPETON::get, () -> ModItems.PHOLIDERPETON_SPAWN_EGG.toStack()),
    STREPSODUS(Era.PANTANO, ModEntities.STREPSODUS::get, () -> ModItems.STREPSODUS_SPAWN_EGG.toStack()),
    HIBBERTOPTERUS(Era.PANTANO, ModEntities.HIBBERTOPTERUS::get, () -> ModItems.HIBBERTOPTERUS_SPAWN_EGG.toStack()),
    ORTHACANTHUS(Era.PANTANO, ModEntities.ORTHACANTHUS::get, () -> ModItems.ORTHACANTHUS_SPAWN_EGG.toStack()),
    TULLIMONSTRUM(Era.PANTANO, ModEntities.TULLIMONSTRUM::get, () -> ModItems.TULLIMONSTRUM_SPAWN_EGG.toStack()),
    AMPHICENTRUM(Era.PANTANO, ModEntities.AMPHICENTRUM::get, () -> ModItems.AMPHICENTRUM_SPAWN_EGG.toStack()),
    PANTHALASSA(Era.PANTANO, ModBiomes.PANTHALASSA, () -> net.minecraft.world.item.Items.PRISMARINE_CRYSTALS),
    GLASS_SPONGE(Era.PANTANO, ModBlocks.GLASS_SPONGE),
    GONIATITE(Era.PANTANO, ModEntities.GONIATITE::get, () -> ModItems.GONIATITE_SPAWN_EGG.toStack()),
    STETHACANTHUS(Era.PANTANO, ModEntities.STETHACANTHUS::get, () -> ModItems.STETHACANTHUS_SPAWN_EGG.toStack()),
    BANDRINGA(Era.PANTANO, ModEntities.BANDRINGA::get, () -> ModItems.BANDRINGA_SPAWN_EGG.toStack()),
    GIANT_STORM(Era.PANTANO, Kind.EVENT, () -> ModBlocks.RESIN_SCAR.get()),
    RISING_WATER(Era.PANTANO, Kind.EVENT, () -> Items.WATER_BUCKET),
    EARTHQUAKE(Era.PANTANO, Kind.EVENT, () -> ModBlocks.CRACKED_ROCK.get()),
    AMPHIBIAN_NIGHT(Era.PANTANO, Kind.EVENT, () -> ModItems.AMPHIBIAN_EGGS.get()),

    PLACE_305(Era.QUEMADO, () -> Blocks.COARSE_DIRT),
    REFUGE(Era.QUEMADO, ModBiomes.LAST_REFUGE, () -> Blocks.MOSS_BLOCK),
    DEAD_FOREST(Era.QUEMADO, ModBlocks.LEPIDODENDRON_LOG, ModBlocks.LEPIDODENDRON_WOOD),
    WALCHIA(Era.QUEMADO, ModBlocks.WALCHIA_LEAVES, ModBlocks.WALCHIA_LOG, ModBlocks.WALCHIA_WOOD),
    CHARRED_LOG(Era.QUEMADO, ModBlocks.CHARRED_LOG),
    FIRE_ASH(Era.QUEMADO, ModBlocks.ASH),
    CLINKER(Era.QUEMADO, ModBlocks.CLINKER),
    SULFUR_CRUST(Era.QUEMADO, ModBlocks.SULFUR_CRUST),
    SAL_AMMONIAC(Era.QUEMADO, ModBlocks.SAL_AMMONIAC),
    COAL_EMBERS(Era.QUEMADO, ModBlocks.COAL_EMBERS, ModBlocks.SCORCHED_GROUND),
    ROASTED_SIDERITE(Era.QUEMADO, ModBlocks.ROASTED_SIDERITE_NODULE),
    LAST_FERNS(Era.QUEMADO, ModBlocks.PSARONIUS_CROWN, ModBlocks.PSARONIUS_TRUNK, ModBlocks.MEDULLOSA),
    CRINOID(Era.QUEMADO, ModBlocks.CRINOID),
    OPHIACODON(Era.QUEMADO, ModEntities.OPHIACODON::get, () -> ModItems.OPHIACODON_SPAWN_EGG.toStack()),
    LIMNOSCELIS(Era.QUEMADO, ModEntities.LIMNOSCELIS::get, () -> ModItems.LIMNOSCELIS_SPAWN_EGG.toStack()),
    DESMATODON(Era.QUEMADO, ModEntities.DESMATODON::get, () -> ModItems.DESMATODON_SPAWN_EGG.toStack()),
    IANTHASAURUS(Era.QUEMADO, ModEntities.IANTHASAURUS::get, () -> ModItems.IANTHASAURUS_SPAWN_EGG.toStack()),
    IANTHODON(Era.QUEMADO, ModEntities.IANTHODON::get, () -> ModItems.IANTHODON_SPAWN_EGG.toStack()),
    PETROLACOSAURUS(Era.QUEMADO, ModEntities.PETROLACOSAURUS::get, () -> ModItems.PETROLACOSAURUS_SPAWN_EGG.toStack()),
    MEGANEURA(Era.QUEMADO, ModEntities.MEGANEURA::get, () -> ModItems.MEGANEURA_SPAWN_EGG.toStack()),
    STENODICTYA(Era.QUEMADO, ModEntities.STENODICTYA::get, () -> ModItems.STENODICTYA_SPAWN_EGG.toStack()),
    MEGARACHNE(Era.QUEMADO, ModEntities.MEGARACHNE::get, () -> ModItems.MEGARACHNE_SPAWN_EGG.toStack()),
    ARCHAEOTHYRIS(Era.QUEMADO, ModEntities.ARCHAEOTHYRIS::get, () -> ModItems.egg(Species.ARCHAEOTHYRIS, 100)),
    ARCHAEOTHYRIS_FOSSIL(Era.QUEMADO, Species.ARCHAEOTHYRIS),
    GNATHORHIZA(Era.QUEMADO, ModEntities.GNATHORHIZA::get, () -> ModItems.GNATHORHIZA_SPAWN_EGG.toStack()),
    DIPLOCAULUS(Era.QUEMADO, ModEntities.DIPLOCAULUS::get, () -> ModItems.DIPLOCAULUS_SPAWN_EGG.toStack()),
    ACTIOBATES(Era.QUEMADO, ModEntities.ACTIOBATES::get, () -> ModItems.ACTIOBATES_SPAWN_EGG.toStack()),
    DRACOPRISTIS(Era.QUEMADO, ModEntities.DRACOPRISTIS::get, () -> ModItems.DRACOPRISTIS_SPAWN_EGG.toStack()),
    INIOPTERYX(Era.QUEMADO, ModEntities.INIOPTERYX::get, () -> ModItems.INIOPTERYX_SPAWN_EGG.toStack()),
    EDESTUS(Era.QUEMADO, ModEntities.EDESTUS::get, () -> ModItems.EDESTUS_SPAWN_EGG.toStack()),
    LISTRACANTHUS(Era.QUEMADO, ModEntities.LISTRACANTHUS::get, () -> ModItems.LISTRACANTHUS_SPAWN_EGG.toStack()),
    DRY_STORM(Era.QUEMADO, Kind.EVENT, () -> Items.CHARCOAL),
    LAST_POOL(Era.QUEMADO, Kind.EVENT, () -> ModItems.DNA_DART.get()),

    SHALLOW_SEA(Era.QUEMADO, ModBiomes.CRINOID_SEA, () -> ModBlocks.CRINOID.get()),
    REEF(Era.QUEMADO, ModBlocks.PHYLLOID_ALGAE, ModBlocks.CHAETETID),
    FUSULINID(Era.QUEMADO, ModBlocks.FUSULINID_LIMESTONE),
    HORN_CORAL(Era.QUEMADO, ModBlocks.HORN_CORAL),
    SYRINGOPORA(Era.QUEMADO, ModBlocks.SYRINGOPORA),
    BRACHIOPOD(Era.QUEMADO, ModBlocks.BRACHIOPODS, ModBlocks.BRYOZOAN),
    SEA_URCHIN(Era.QUEMADO, ModBlocks.SEA_URCHIN),
    TRILOBITE(Era.QUEMADO, ModEntities.TRILOBITE::get, () -> ModItems.TRILOBITE_SPAWN_EGG.toStack()),
    ORTHOCONE(Era.QUEMADO, ModEntities.ORTHOCONE::get, () -> ModItems.ORTHOCONE_SPAWN_EGG.toStack()),

    PLACE_230(Era.CENIZA, () -> Blocks.LIGHT_GRAY_TERRACOTTA),
    DICROIDIUM(Era.CENIZA, ModBlocks.DICROIDIUM_LEAVES, ModBlocks.DICROIDIUM_LOG, ModBlocks.DICROIDIUM_WOOD),
    VOLCANIC_ASH(Era.CENIZA, ModBlocks.ASH),
    HOODOO(Era.CENIZA, Blocks.BROWN_TERRACOTTA, Blocks.CYAN_TERRACOTTA),
    OLD_HORSETAIL(Era.CENIZA, ModBlocks.HORSETAIL),

    PLACE_205(Era.SALINA, () -> Blocks.TERRACOTTA),
    GYPSUM(Era.SALINA, ModBlocks.GYPSUM),
    CLATHROPTERIS(Era.SALINA, ModBlocks.CLATHROPTERIS),
    OLD_GINKGO(Era.SALINA, ModBlocks.GINKGO_LEAVES, ModBlocks.GINKGO_LOG, ModBlocks.GINKGO_WOOD),
    DRY_CONIFER(Era.SALINA, ModBlocks.CHEIROLEPIS_LEAVES, ModBlocks.CHEIROLEPIS_LOG, ModBlocks.CHEIROLEPIS_WOOD),

    PLACE_190(Era.POLAR, () -> Blocks.PODZOL),
    PODOCARP(Era.POLAR, ModBlocks.PODOCARP_LEAVES, ModBlocks.PODOCARP_LOG, ModBlocks.PODOCARP_WOOD),
    BASALT(Era.POLAR, Blocks.BASALT, Blocks.SMOOTH_BASALT),
    SULFUR(Era.POLAR, ModBlocks.SULFUR),
    CYCAD(Era.POLAR, ModBlocks.CYCAD),

    PLACE_150(Era.SABANA, () -> Blocks.GRASS_BLOCK),
    SEQUOIA(Era.SABANA, ModBlocks.SEQUOIA_LEAVES, ModBlocks.SEQUOIA_LOG, ModBlocks.SEQUOIA_WOOD),
    GASTROLITH(Era.SABANA, ModBlocks.GASTROLITH),
    FERN_PRAIRIE(Era.SABANA, ModBlocks.DRY_FERN),
    TALL_ARAUCARIA(Era.SABANA, ModBlocks.ARAUCARIA_LEAVES, ModBlocks.ARAUCARIA_LOG, ModBlocks.ARAUCARIA_WOOD),

    PLACE_125(Era.LLANURA, () -> Blocks.RED_SAND),
    AMARGASAURUS(Era.LLANURA, ModEntities.AMARGASAURUS::get, () -> ModItems.egg(Species.AMARGASAURUS, 100)),
    AMARGASAURUS_FOSSIL(Era.LLANURA, Species.AMARGASAURUS),
    VINCELESTES(Era.LLANURA, ModEntities.VINCELESTES::get, () -> ModItems.VINCELESTES_SPAWN_EGG.toStack()),
    CHEIROLEPIS(Era.LLANURA, ModBlocks.CHEIROLEPIS_LEAVES, ModBlocks.CHEIROLEPIS_LOG, ModBlocks.CHEIROLEPIS_WOOD),
    GINKGO(Era.LLANURA, ModBlocks.GINKGO_LEAVES, ModBlocks.GINKGO_LOG, ModBlocks.GINKGO_WOOD),
    BENNETTITE(Era.LLANURA, ModBlocks.BENNETTITE),
    TAR(Era.LLANURA, () -> ModItems.TAR.toStack(), ModBlocks.TAR),
    NEST(Era.LLANURA, ModBlocks.NEST),

    PLACE_100(Era.BOSQUE, () -> Blocks.MOSS_BLOCK),
    PATAGOTITAN(Era.BOSQUE, ModEntities.PATAGOTITAN::get, () -> ModItems.egg(Species.PATAGOTITAN, 100)),
    PATAGOTITAN_FOSSIL(Era.BOSQUE, Species.PATAGOTITAN),
    GASPARINISAURA(Era.BOSQUE, ModEntities.GASPARINISAURA::get, () -> ModItems.egg(Species.GASPARINISAURA, 100)),
    GASPARINISAURA_FOSSIL(Era.BOSQUE, Species.GASPARINISAURA),
    PATAGONIAEMYS(Era.BOSQUE, ModEntities.PATAGONIAEMYS::get, () -> ModItems.PATAGONIAEMYS_SPAWN_EGG.toStack()),
    ARAUCARIA(Era.BOSQUE, ModBlocks.ARAUCARIA_LEAVES, ModBlocks.ARAUCARIA_LOG, ModBlocks.ARAUCARIA_WOOD),
    TREE_FERN(Era.BOSQUE, ModBlocks.TREE_FERN),
    CLUBMOSS(Era.BOSQUE, ModBlocks.CLUBMOSS),
    HORSETAIL(Era.BOSQUE, ModBlocks.HORSETAIL),
    RESIN(Era.BOSQUE, ModBlocks.RESIN_LOG),

    PLACE_95(Era.DESIERTO, () -> Blocks.SAND),
    BUITRERAPTOR(Era.DESIERTO, ModEntities.BUITRERAPTOR::get, () -> ModItems.egg(Species.BUITRERAPTOR, 100)),
    BUITRERAPTOR_FOSSIL(Era.DESIERTO, Species.BUITRERAPTOR),
    PETRIFIED_LOG(Era.DESIERTO, ModBlocks.PETRIFIED_LOG),
    BONES(Era.DESIERTO, Blocks.BONE_BLOCK, Blocks.SUSPICIOUS_SAND),
    OASIS(Era.DESIERTO, ModBlocks.CHEIROLEPIS_LEAVES, ModBlocks.CHEIROLEPIS_LOG, ModBlocks.CHEIROLEPIS_WOOD, ModBlocks.HORSETAIL, ModBlocks.AZOLLA),

    PLACE_70(Era.COSTA, () -> Blocks.WATER),
    CARNOTAURUS(Era.COSTA, ModEntities.CARNOTAURUS::get, () -> ModItems.egg(Species.CARNOTAURUS, 100)),
    CARNOTAURUS_FOSSIL(Era.COSTA, Species.CARNOTAURUS),
    PATAGOPELTA(Era.COSTA, ModEntities.PATAGOPELTA::get, () -> ModItems.egg(Species.PATAGOPELTA, 100)),
    PATAGOPELTA_FOSSIL(Era.COSTA, Species.PATAGOPELTA),
    YAMINUECHELYS(Era.COSTA, ModEntities.YAMINUECHELYS::get, () -> ModItems.YAMINUECHELYS_SPAWN_EGG.toStack()),
    NOTHOFAGUS(Era.COSTA, ModBlocks.NOTHOFAGUS_LEAVES, ModBlocks.NOTHOFAGUS_LOG, ModBlocks.NOTHOFAGUS_WOOD),
    PALM(Era.COSTA, ModBlocks.PALM_CROWN, ModBlocks.PALM_TRUNK),
    GUNNERA(Era.COSTA, ModBlocks.GUNNERA),
    LOTUS(Era.COSTA, ModBlocks.LOTUS),
    COQUINA(Era.COSTA, ModBlocks.COQUINA);

    /** EVENT: lo que pasa en el mundo. Se anota después de vivirlo, ver event/EventDirector. */
    public enum Kind { PLACE, ANIMAL, FOSSIL, THING, EVENT }

    public final Era era;
    public final Kind kind;
    private final Supplier<ItemStack> icon;
    private final Supplier<? extends EntityType<?>> animal;
    private final Species fossil;
    /** Solo en las páginas de un bioma. */
    private ResourceKey<Biome> biome;
    private final List<Supplier<? extends Block>> blocks;

    Page(Era era, Kind kind, Supplier<ItemStack> icon, Supplier<? extends EntityType<?>> animal, Species fossil, List<Supplier<? extends Block>> blocks) {
        this.era = era;
        this.kind = kind;
        this.icon = icon;
        this.animal = animal;
        this.fossil = fossil;
        this.blocks = blocks;
    }

    /** El lugar: se escribe sola al llegar. */
    /** Un lugar dentro de la época: se anota al pisarlo. */
    Page(Era era, ResourceKey<Biome> biome, Supplier<ItemLike> icon) {
        this(era, Kind.PLACE, () -> new ItemStack(icon.get()), null, null, List.of());
        this.biome = biome;
    }

    Page(Era era, Supplier<ItemLike> icon) {
        this(era, Kind.PLACE, () -> icon.get() == Blocks.WATER ? new ItemStack(Items.WATER_BUCKET) : new ItemStack(icon.get()), null, null, List.of());
    }

    Page(Era era, Kind kind, Supplier<ItemLike> icon) {
        this(era, kind, () -> new ItemStack(icon.get()), null, null, List.of());
    }

    Page(Era era, Supplier<? extends EntityType<?>> animal, Supplier<ItemStack> icon) {
        this(era, Kind.ANIMAL, icon, animal, null, List.of());
    }

    Page(Era era, Species fossil) {
        this(era, Kind.FOSSIL, () -> ModItems.bone(fossil, FossilBone.SKULL, BoneCondition.INTACT), null, fossil, List.of());
    }

    public ResourceKey<Biome> biome() {
        return biome;
    }

    @SafeVarargs
    Page(Era era, net.neoforged.neoforge.registries.DeferredBlock<? extends Block>... blocks) {
        this(era, Kind.THING, () -> new ItemStack(blocks[0].get()), null, null, List.of(blocks));
    }

    /** Un bloque que no se puede tener en la mano, con otro dibujo. */
    Page(Era era, Supplier<ItemStack> icon, net.neoforged.neoforge.registries.DeferredBlock<? extends Block> block) {
        this(era, Kind.THING, icon, null, null, List.of(block));
    }

    Page(Era era, Block icon, Block other) {
        this(era, Kind.THING, () -> new ItemStack(icon), null, null, List.of(() -> icon, () -> other));
    }

    public ItemStack icon() {
        return icon.get();
    }

    /** El tipo de animal que la ilustra, o nulo. */
    public EntityType<?> animal() {
        return animal == null ? null : animal.get();
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("notebook.finalera." + id());
    }

    public Component text() {
        return Component.translatable("notebook.finalera." + id() + ".text");
    }

    public static List<Page> of(Era era) {
        return java.util.Arrays.stream(values()).filter(page -> page.era == era).toList();
    }

    /** Los fósiles valen en cualquier lado; lo demás, solo si se lo ve en su época. */
    public static Page seen(BlockState state, Era here) {
        if (state.getBlock() instanceof FossilBlock block) {
            for (Page page : values()) {
                if (page.fossil == block.species() && state.getValue(FossilBlock.COVER) == 0) {
                    return page;
                }
            }
            return null;
        }
        for (Page page : values()) {
            if (page.era == here && page.blocks.stream().anyMatch(block -> state.is(block.get()))) {
                return page;
            }
        }
        // Las cuevas son las mismas en las dos paradas del Carbonífero, y sus páginas están en la primera.
        if (here == Era.QUEMADO) {
            for (Page page : java.util.EnumSet.range(SIDERITE, AMERICASPIS)) {
                if (page.blocks.stream().anyMatch(block -> state.is(block.get()))) {
                    return page;
                }
            }
        }
        // El mar playo y la cordillera ya estaban cinco millones de años antes: lo que se ve ahí también se anota.
        return here == Era.PANTANO ? seen(state, Era.QUEMADO) : null;
    }

    public static Page seen(Entity entity, Era here) {
        for (Page page : values()) {
            if (page.era == here && page.animal != null && page.animal.get() == entity.getType()) {
                return page;
            }
        }
        return here == Era.PANTANO ? seen(entity, Era.QUEMADO) : null;
    }
}
