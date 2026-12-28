package io.github.yol17.finalera.world;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.level.LevelEvent;

/** El relieve propio de cada época: los continentes se movieron, así que ni las costas ni los ríos ni las cuevas coinciden con los de hoy. */
public final class EraTerrain {
    /** Marca, en la carpeta de la dimensión, que nació con relieve propio. */
    private static final String MARK = "finalera_relieve.txt";
    /** Lo mismo, para las que además siguen el mapa de su época. */
    private static final String MAP_MARK = "finalera_mapa.txt";

    /** Sale de la semilla del mundo, para que dos mundos con la misma semilla sigan siendo iguales. */
    public static long seed(long world, Era era) {
        return RandomSupport.mixStafford13(world + era.millions * RandomSupport.GOLDEN_RATIO_64);
    }

    /** Después de crear la dimensión y antes de que genere nada. */
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && Era.of(level.dimension()) != null) {
            Path folder = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT));
            Era era = Era.of(level.dimension());
            boolean mapped = PaleoMap.covers(era) && isFresh(folder, MAP_MARK);
            if (isFresh(folder) || mapped) {
                apply(level, era, mapped);
            }
        }
    }

    /** Una época que ya se exploró con el relieve viejo lo conserva, para que no queden cortes entre lo hecho y lo nuevo. */
    public static boolean isFresh(Path folder) {
        return isFresh(folder, MARK);
    }

    public static boolean isFresh(Path folder, String mark) {
        try {
            if (Files.exists(folder.resolve(mark))) {
                return true;
            }
            Path region = folder.resolve("region");
            if (Files.isDirectory(region)) {
                try (Stream<Path> files = Files.list(region)) {
                    if (files.findAny().isPresent()) {
                        return false;
                    }
                }
            }
            Files.createDirectories(folder);
            Files.writeString(folder.resolve(mark), "Final Era: esta epoca tiene su propio relieve. No borrar.\n");
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + folder, e);
        }
    }

    public static void apply(ServerLevel level, Era era) {
        apply(level, era, PaleoMap.covers(era));
    }

    private static void apply(ServerLevel level, Era era, boolean mapped) {
        if (level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator) {
            ChunkMap chunks = level.getChunkSource().chunkMap;
            long seed = seed(level.getSeed(), era);
            NoiseGeneratorSettings settings = mapped ? PaleoMap.redraw(generator.generatorSettings().value(), era, seed) : generator.generatorSettings().value();
            chunks.randomState = RandomState.create(PaleoMap.covers(era) ? PaleoMap.calmCaverns(PaleoMap.withoutIron(settings), PaleoMap.CALM) : settings, level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
            chunks.chunkGeneratorState = generator.createState(level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET), chunks.randomState, seed);
        }
    }

    /** El mismo relieve con otra cantidad de cavernas al azar, para comparar. */
    public static RandomState withCaverns(ServerLevel level, Era era, double amount) {
        long seed = seed(level.getSeed(), era);
        NoiseGeneratorSettings base = ((NoiseBasedChunkGenerator) level.getChunkSource().getGenerator()).generatorSettings().value();
        return RandomState.create(PaleoMap.calmCaverns(PaleoMap.withoutIron(PaleoMap.redraw(base, era, seed)), amount), level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
    }

    private EraTerrain() {
    }
}
