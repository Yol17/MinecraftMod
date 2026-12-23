package io.github.yol17.finalera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;

/** Dunas del Kokorkom: lomas largas, tendidas del lado del viento y empinadas del otro. Se apagan hacia el borde del bioma. */
final class Dunes {
    private static final int CELL = 4;
    private static final int EDGE = 12;
    private final double[][] share = new double[5][5];
    private final boolean present;

    /** Mide cuánto desierto hay alrededor en una grilla fija del mundo, para que dos chunks vecinos coincidan. */
    Dunes(WorldGenLevel level, int startX, int startZ) {
        boolean any = false;
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                int inside = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        inside += level.getBiome(new BlockPos(startX + i * CELL + dx * EDGE, 80, startZ + j * CELL + dz * EDGE)).is(ModBiomes.KOKORKOM) ? 1 : 0;
                    }
                }
                share[i][j] = inside / 9.0;
                any |= inside > 0;
            }
        }
        present = any;
    }

    /** Altura de la duna en esa columna. dx y dz van de 0 a 15 dentro del chunk. */
    int height(int x, int z, int dx, int dz, int ground, int sea) {
        if (!present) {
            return 0;
        }
        int i = dx / CELL;
        int j = dz / CELL;
        double inside = Mth.lerp2(dx % CELL / (double) CELL, dz % CELL / (double) CELL, share[i][j], share[i + 1][j], share[i][j + 1], share[i + 1][j + 1]);
        double fade = Mth.clamp((inside - 0.4) / 0.6, 0.0, 1.0) * Mth.clamp((ground - sea) / 5.0, 0.0, 1.0);
        return fade == 0.0 ? 0 : (int) Math.round(shape(x, z) * fade);
    }

    private static double shape(int x, int z) {
        double warp = noise(x / 80.0, z / 80.0) * 0.45 + noise(x / 31.0 + 70.0, z / 31.0) * 0.12;
        double along = (x * 0.8 + z * 0.6) / 40.0 + warp;
        double t = along - Math.floor(along);
        double profile = t < 0.76 ? t / 0.76 : (1.0 - t) / 0.24;
        double smooth = profile * profile * (3.0 - 2.0 * profile);
        double crest = Mth.clamp(0.62 + noise(x / 52.0 + 9.0, z / 52.0) * 0.6, 0.08, 1.0);
        double size = 8.0 + 4.0 * noise(x / 160.0 + 40.0, z / 160.0);
        return smooth * crest * size;
    }

    static double noise(double x, double z) {
        return Biome.BIOME_INFO_NOISE.getValue(x, z, false);
    }
}
