package io.github.yol17.finalera.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

/** Dónde está cada cueva. Se calcula con la semilla y el relieve, sin generar nada, y se guarda para no repetir la cuenta. */
public final class CaveSites {
    private record Key(RandomState world, CaveSite.Kind kind, int column, int row) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && key.world == world && key.kind == kind && key.column == column && key.row == row;
        }

        @Override
        public int hashCode() {
            return (System.identityHashCode(world) * 31 + kind.ordinal()) * 31 * 31 + column * 7919 + row;
        }
    }

    private static final Map<Key, Optional<CaveSite>> KNOWN = new ConcurrentHashMap<>();

    /** Las que pueden tocar un chunk. */
    static List<CaveSite> touching(ServerLevel level, int startX, int startZ) {
        List<CaveSite> found = new ArrayList<>();
        for (CaveSite.Kind kind : CaveSite.Kind.values()) {
            for (int column = Math.floorDiv(startX - kind.reach, kind.cell); column <= Math.floorDiv(startX + 15 + kind.reach, kind.cell); column++) {
                for (int row = Math.floorDiv(startZ - kind.reach, kind.cell); row <= Math.floorDiv(startZ + 15 + kind.reach, kind.cell); row++) {
                    in(level, kind, column, row).filter(site -> site.mouth.getX() + kind.reach >= startX && site.mouth.getX() - kind.reach <= startX + 15
                            && site.mouth.getZ() + kind.reach >= startZ && site.mouth.getZ() - kind.reach <= startZ + 15).ifPresent(found::add);
                }
            }
        }
        return found;
    }

    /** La más cercana de ese tipo, o nulo si no hay ninguna a esa distancia. */
    public static CaveSite nearest(ServerLevel level, CaveSite.Kind kind, BlockPos from, int radius) {
        CaveSite best = null;
        int column = Math.floorDiv(from.getX(), kind.cell);
        int row = Math.floorDiv(from.getZ(), kind.cell);
        for (int ring = 0; ring <= radius / kind.cell + 1 && best == null; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) {
                        CaveSite site = in(level, kind, column + dx, row + dz).orElse(null);
                        if (site != null && (best == null || site.mouth.distSqr(from) < best.mouth.distSqr(from))) {
                            best = site;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static Optional<CaveSite> in(ServerLevel level, CaveSite.Kind kind, int column, int row) {
        Key key = new Key(level.getChunkSource().randomState(), kind, column, row);
        Optional<CaveSite> known = KNOWN.get(key);
        if (known == null) {
            if (KNOWN.size() > 20000) {
                KNOWN.clear();
            }
            known = Optional.ofNullable(search(level, kind, column, row));
            KNOWN.put(key, known);
        }
        return known;
    }

    private static int height(ServerLevel level, int x, int z) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
    }

    private static Holder<Biome> biome(ServerLevel level, int x, int z) {
        return level.getUncachedNoiseBiome(x >> 2, 20, z >> 2);
    }

    private static CaveSite search(ServerLevel level, CaveSite.Kind kind, int column, int row) {
        long seed = net.minecraft.util.Mth.getSeed(column, kind.ordinal() * 1000 + 7, row) ^ level.getSeed();
        SingleThreadedRandomSource random = new SingleThreadedRandomSource(seed);
        random.nextLong();
        return switch (kind) {
            case ROOTS -> roots(level, random, column * kind.cell, row * kind.cell, kind.cell, seed);
            case GAS -> gas(level, random, column * kind.cell, row * kind.cell, kind.cell, seed);
            case LIMESTONE -> limestone(level, random, column * kind.cell, row * kind.cell, kind.cell, seed);
        };
    }

    /** Tierra firme y pareja, sin agua alrededor. Devuelve la altura del primer bloque libre, o cero. */
    private static int firm(ServerLevel level, int x, int z, int least, int most) {
        int middle = height(level, x, z);
        if (middle < least || middle > most) {
            return 0;
        }
        for (int[] step : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
            int side = height(level, x + step[0], z + step[1]);
            if (side < least - 1 || Math.abs(side - middle) > 4) {
                return 0;
            }
        }
        return middle;
    }

    private static CaveSite roots(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        for (int i = 0; i < 8; i++) {
            int x = x0 + random.nextInt(cell);
            int z = z0 + random.nextInt(cell);
            if (!biome(level, x, z).is(ModBiomes.COAL_SWAMP) || !biome(level, x + 20, z).is(ModBiomes.COAL_SWAMP) || !biome(level, x - 20, z).is(ModBiomes.COAL_SWAMP)) {
                continue;
            }
            int ground = firm(level, x, z, 66, 84);
            if (ground == 0) {
                continue;
            }
            double way = random.nextDouble() * Math.PI * 2.0;
            int deep = Math.max(42, ground - 19);
            // El tocón cae sobre un costado de la sala, así se la ve entera al bajar.
            double cx = x + Math.cos(way) * 7.0;
            double cz = z + Math.sin(way) * 7.0;
            CaveSite site = new CaveSite(CaveSite.Kind.ROOTS, new BlockPos(x, ground, z), BlockPos.containing(cx, deep, cz), seed);
            site.add(cx, deep, cz, cx, deep, cz, 13.0, 0.46);
            for (int side = -1; side <= 1; side += 2) {
                double turn = way + side * (0.7 + random.nextDouble() * 0.5);
                double sx = cx + Math.cos(turn) * 10.0;
                double sz = cz + Math.sin(turn) * 10.0;
                site.add(sx, deep - 1.0, sz, sx, deep - 1.0, sz, 7.0 + random.nextDouble() * 2.0, 0.55);
            }
            site.add(x, ground + 4.0, z, x, deep, z, 2.4, 1.0);
            // Hacia dónde se abren las raíces grandes, por el techo.
            for (int root = 0; root < 6; root++) {
                double turn = root * Math.PI / 3.0 + random.nextDouble() * 0.6;
                double far = 9.0 + random.nextDouble() * 9.0;
                site.nodes.add(BlockPos.containing(x + Math.cos(turn) * far, deep - 4.0, z + Math.sin(turn) * far));
            }
            return site;
        }
        return null;
    }

    private static boolean isSwamp(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH);
    }

    private static CaveSite gas(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        for (int i = 0; i < 8; i++) {
            int x = x0 + random.nextInt(cell);
            int z = z0 + random.nextInt(cell);
            int ground = isSwamp(biome(level, x, z)) ? firm(level, x, z, 65, 74) : 0;
            if (ground == 0) {
                continue;
            }
            double way = random.nextDouble() * Math.PI * 2.0;
            int drop = ground - 39;
            double hx = x + Math.cos(way) * (drop + 14.0);
            double hz = z + Math.sin(way) * (drop + 14.0);
            if (!isSwamp(biome(level, (int) hx, (int) hz)) || !isSwamp(biome(level, (int) (hx + Math.cos(way) * 20.0), (int) (hz + Math.sin(way) * 20.0)))) {
                continue;
            }
            CaveSite site = new CaveSite(CaveSite.Kind.GAS, new BlockPos(x, ground, z), BlockPos.containing(hx, 39, hz), seed);
            site.add(hx, 39, hz, hx, 39, hz, 6.0, 0.55);
            // La bajada: una rampa que se camina.
            double foot = drop + 2.0;
            double fx = x + Math.cos(way) * foot;
            double fz = z + Math.sin(way) * foot;
            site.add(x - Math.cos(way) * 1.5, ground + 1.5, z - Math.sin(way) * 1.5, fx, 39.5, fz, 2.3, 1.0);
            // Arriba, un hundimiento: el suelo se vino abajo y se ve de lejos.
            site.add(x, ground + 1.0, z, x, ground + 1.0, z, 5.0, 0.8);
            site.add(x, ground, z, x + Math.cos(way) * 9.0, ground - 9.0, z + Math.sin(way) * 9.0, 3.4, 1.0);
            site.add(fx, 39, fz, hx, 39, hz, 2.5, 0.8);
            double lastX = 0.0;
            double lastZ = 0.0;
            int arms = 5;
            for (int arm = 0; arm < arms; arm++) {
                // En abanico, del lado contrario a la bajada.
                double turn = way + (arm - (arms - 1) / 2.0) * 1.05 + (random.nextDouble() - 0.5) * 0.4;
                double far = 13.0 + random.nextDouble() * 8.0;
                double ax = hx + Math.cos(turn) * far;
                double az = hz + Math.sin(turn) * far;
                site.add(hx, 38.7, hz, ax, 38.7, az, 2.4, 0.8);
                if (arm > 0 && random.nextInt(3) > 0) {
                    site.add(lastX, 38.7, lastZ, ax, 38.7, az, 2.1, 0.85);
                }
                // Al final de cada una, el techo se levanta: ahí se junta el gas, que pesa menos que el aire.
                site.add(ax, 40.0, az, ax, 40.0, az, 4.2, 0.85);
                site.nodes.add(BlockPos.containing(ax, 40, az));
                lastX = ax;
                lastZ = az;
            }
            return site;
        }
        return null;
    }

    private static CaveSite limestone(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        if (random.nextInt(4) == 0) {
            return null;
        }
        for (int i = 0; i < 2; i++) {
            int x = x0 + random.nextInt(cell);
            // De sur a norte, hasta donde termina la tierra. El norte es para donde baja z.
            for (int z = z0 + cell - 1; z >= z0; z -= 6) {
                if (!isSea(biome(level, x, z - 26)) || isSea(biome(level, x, z + 40)) || !BasinRocks.isBasin(biome(level, x, z + 40))) {
                    continue;
                }
                if (height(level, x, z) < 62 || height(level, x, z - 9) > 60 || height(level, x, z - 18) > 59 || height(level, x, z + 20) < 62) {
                    continue;
                }
                int shore = z;
                while (shore > z - 9 && height(level, x, shore - 1) >= 62) {
                    shore--;
                }
                CaveSite site = new CaveSite(CaveSite.Kind.LIMESTONE, new BlockPos(x, 62, shore), new BlockPos(x + 2, 62, shore + 52), seed);
                double bend = random.nextBoolean() ? 1.0 : -1.0;
                // La boca: un arco ancho, con la mitad de abajo tapada por el agua.
                site.add(x, 62.2, shore - 7, x, 62.0, shore + 2, 4.6, 1.0);
                site.add(x, 61.5, shore + 1, x, 61.5, shore + 9, 3.3, 1.0);
                site.add(x, 60.0, shore + 15, x, 60.0, shore + 16, 9.0, 0.72);
                // El sifón: el único paso va por abajo del agua.
                site.add(x + bend * 3.0, 56.0, shore + 20, x + bend * 6.0, 50.5, shore + 29, 2.7, 1.0);
                site.add(x + bend * 6.0, 50.5, shore + 29, x + bend * 4.0, 52.5, shore + 40, 2.6, 1.0);
                site.add(x + bend * 4.0, 52.5, shore + 40, x + 2, 58.0, shore + 46, 3.0, 1.0);
                site.add(x + 2, 61.5, shore + 51, x + 2, 61.5, shore + 55, 10.5, 0.74);
                return site;
            }
        }
        return null;
    }

    private static boolean isSea(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_LAGOON) || biome.is(ModBiomes.CRINOID_SEA);
    }

    private CaveSites() {
    }
}
