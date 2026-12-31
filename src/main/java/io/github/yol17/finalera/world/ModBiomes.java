package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/** Los biomas de cada época, cada uno con los animales y las plantas de su tiempo, más el mar. */
public final class ModBiomes {
    /** Hace unos 310 millones de años. */
    public static final ResourceKey<Biome> COAL_SWAMP = key("coal_swamp");
    /** Bajos anegados, tapados de calamites. */
    public static final ResourceKey<Biome> CALAMITES_MARSH = key("calamites_marsh");
    /** La cordillera que levantó el choque de Gondwana con Euramérica. Está en las dos paradas del Carbonífero. */
    public static final ResourceKey<Biome> PANGEA_RANGE = key("pangea_range");
    /** La misma cordillera en la parada de 305: igual en todo, salvo en los animales. Para preguntar por el lugar, {@link #isRange}. */
    public static final ResourceKey<Biome> PANGEA_RANGE_305 = key("pangea_range_305");
    /** Las lagunas y el mar de esa época, igual de oscuros que el pantano. */
    public static final ResourceKey<Biome> COAL_LAGOON = key("coal_lagoon");
    /** Donde la llanura se encuentra con el mar: arena, barro o piedra. Está en las dos paradas. */
    public static final ResourceKey<Biome> TIDAL_SHORE = key("tidal_shore");
    /** Hace unos 305 millones de años: el clima se seca y el bosque se prende fuego. */
    public static final ResourceKey<Biome> BURNT_UPLAND = key("burnt_upland");
    /** Las orillas de los ríos en esa sequía: lo último que queda verde. */
    public static final ResourceKey<Biome> LAST_REFUGE = key("last_refuge");
    /** El mar del bosque muerto, con praderas de lirios de mar. */
    public static final ResourceKey<Biome> PANTHALASSA = key("panthalassa");
    public static final ResourceKey<Biome> CRINOID_SEA = key("crinoid_sea");
    /** Hace unos 230 millones de años. */
    public static final ResourceKey<Biome> ASH_VALLEY = key("ash_valley");
    /** Hace unos 205 millones de años. */
    public static final ResourceKey<Biome> GYPSUM_FLATS = key("gypsum_flats");
    /** Hace unos 190 millones de años. */
    public static final ResourceKey<Biome> POLAR_FOREST = key("polar_forest");
    /** Hace unos 150 millones de años. */
    public static final ResourceKey<Biome> FERN_SAVANNA = key("fern_savanna");
    /** El mar de esas épocas, todavía sin pastos marinos. */
    public static final ResourceKey<Biome> PRIMEVAL_SEA = key("primeval_sea");
    /** Hace unos 125 millones de años. */
    public static final ResourceKey<Biome> RED_PLAIN = key("red_plain");
    /** Hace unos 100 millones de años. */
    public static final ResourceKey<Biome> WET_FOREST = key("araucaria_forest");
    /** Hace unos 95 millones de años. */
    public static final ResourceKey<Biome> KOKORKOM = key("kokorkom");
    /** Hace unos 70 millones de años. */
    public static final ResourceKey<Biome> KAWAS_COAST = key("kawas_coast");
    /** Tierra adentro de la misma época que la costa. */
    public static final ResourceKey<Biome> KAWAS_FOREST = key("kawas_forest");
    public static final ResourceKey<Biome> KAWAS_SEA = key("kawas_sea");
    /** El mar de las épocas anteriores. */
    public static final ResourceKey<Biome> ANCIENT_SEA = key("ancient_sea");

    /** Los de tierra firme. */
    public static final List<ResourceKey<Biome>> LAND = List.of(COAL_SWAMP, CALAMITES_MARSH, PANGEA_RANGE, PANGEA_RANGE_305, TIDAL_SHORE, BURNT_UPLAND, LAST_REFUGE, ASH_VALLEY, GYPSUM_FLATS, POLAR_FOREST, FERN_SAVANNA, RED_PLAIN, WET_FOREST, KOKORKOM, KAWAS_COAST, KAWAS_FOREST);

    /** Dónde vive cada especie: ahí deja la grieta de su esqueleto. */
    public static ResourceKey<Biome> home(Species species) {
        return switch (species) {
            case AMARGASAURUS -> RED_PLAIN;
            case PATAGOTITAN, GASPARINISAURA -> WET_FOREST;
            case BUITRERAPTOR -> KOKORKOM;
            case CARNOTAURUS, PATAGOPELTA -> KAWAS_COAST;
            case ARCHAEOTHYRIS -> PANGEA_RANGE_305;
        };
    }

    /** Si es la cordillera de Pangea, en cualquiera de las dos paradas. */
    public static boolean isRange(Holder<Biome> biome) {
        return biome.is(PANGEA_RANGE) || biome.is(PANGEA_RANGE_305);
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path));
    }

    private ModBiomes() {
    }
}
