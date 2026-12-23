package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/** Dos biomas por época, bien distintos, más el agua. */
public final class ModBiomes {
    public static final ResourceKey<Biome> WET_FOREST = key("araucaria_forest");
    public static final ResourceKey<Biome> RED_PLAIN = key("red_plain");
    public static final ResourceKey<Biome> KAWAS_SEA = key("kawas_sea");

    /** Dónde vive cada especie: ahí deja la grieta de su esqueleto. */
    public static ResourceKey<Biome> home(Species species) {
        return switch (species) {
            case CARNOTAURUS, BUITRERAPTOR, PATAGOPELTA -> WET_FOREST;
            case GASPARINISAURA, AMARGASAURUS, PATAGOTITAN -> RED_PLAIN;
        };
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path));
    }

    private ModBiomes() {
    }
}
