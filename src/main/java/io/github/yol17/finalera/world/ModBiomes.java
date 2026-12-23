package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** El pasado: la Patagonia cretácica sobre el mismo terreno del mundo del jugador. */
public final class ModBiomes {
    public static final ResourceKey<Level> PAST = ResourceKey.create(Registries.DIMENSION, id("past"));
    public static final ResourceKey<Biome> ARAUCARIA_FOREST = ResourceKey.create(Registries.BIOME, id("araucaria_forest"));
    public static final ResourceKey<Biome> DRY_PLAINS = ResourceKey.create(Registries.BIOME, id("dry_plains"));
    public static final ResourceKey<Biome> HIGHLANDS = ResourceKey.create(Registries.BIOME, id("highlands"));
    public static final ResourceKey<Biome> KAWAS_SEA = ResourceKey.create(Registries.BIOME, id("kawas_sea"));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path);
    }

    private ModBiomes() {
    }
}
