package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/** Tipos de paisaje. Cada época tiene su versión de cada uno. */
public final class ModBiomes {
    public static final TagKey<Biome> FOREST = tag("past_forest");
    public static final TagKey<Biome> PLAINS = tag("past_plains");
    public static final TagKey<Biome> HIGHLANDS = tag("past_highlands");
    /** Tierras rojas, como las arcillas donde anidaban los titanosaurios. */
    public static final TagKey<Biome> RED_BEDS = tag("past_red_beds");

    private static TagKey<Biome> tag(String path) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path));
    }

    private ModBiomes() {
    }
}
