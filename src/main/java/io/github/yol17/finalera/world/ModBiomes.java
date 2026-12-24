package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/** Los biomas de cada época, cada uno con los animales y las plantas de su tiempo, más el mar. */
public final class ModBiomes {
    /** Hace unos 310 millones de años. */
    public static final ResourceKey<Biome> COAL_SWAMP = key("coal_swamp");
    /** Las lagunas y el mar de esa época, igual de oscuros que el pantano. */
    public static final ResourceKey<Biome> COAL_LAGOON = key("coal_lagoon");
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
    public static final List<ResourceKey<Biome>> LAND = List.of(COAL_SWAMP, RED_PLAIN, WET_FOREST, KOKORKOM, KAWAS_COAST, KAWAS_FOREST);

    /** Dónde vive cada especie: ahí deja la grieta de su esqueleto. */
    public static ResourceKey<Biome> home(Species species) {
        return switch (species) {
            case AMARGASAURUS -> RED_PLAIN;
            case PATAGOTITAN, GASPARINISAURA -> WET_FOREST;
            case BUITRERAPTOR -> KOKORKOM;
            case CARNOTAURUS, PATAGOPELTA -> KAWAS_COAST;
        };
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path));
    }

    private ModBiomes() {
    }
}
