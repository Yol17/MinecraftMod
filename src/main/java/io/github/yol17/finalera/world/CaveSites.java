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
    public static List<CaveSite> touching(ServerLevel level, int startX, int startZ) {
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
        io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level);
        if (relief != null) {
            return relief.at(x, z).feet();
        }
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
            case MINE -> mine(level, random, column * kind.cell, row * kind.cell, kind.cell, seed);
            case EMBERS -> embers(level, random, column * kind.cell, row * kind.cell, kind.cell, seed);
            case LAKE, COLUMNS, SKYLIGHT, PETRIFIED -> cavern(level, kind, random, column, row, seed);
        };
    }

    /** Tierra firme y pareja, sin agua alrededor. Devuelve la altura del primer bloque libre, o cero. */
    private static int firm(ServerLevel level, int x, int z, int least, int most) {
        int middle = height(level, x, z);
        io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level);
        if (relief != null) {
            // La llanura nueva es más baja: alcanza con que esté seco.
            least = 64;
            for (int side = 0; side < 16; side++) {
                io.github.yol17.finalera.world.relief.Spot spot = relief.at(x + (int) (Math.cos(side * 0.3927) * (side % 2 == 0 ? 7 : 13)), z + (int) (Math.sin(side * 0.3927) * (side % 2 == 0 ? 7 : 13)));
                if (spot.water > 0 || spot.river < 3.0) {
                    return 0;
                }
            }
        }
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
        // La llanura nueva tiene mucho más lugar seco: no va una en cada casilla.
        if (ReliefTerrain.of(level) != null && random.nextInt(100) < 45) {
            return null;
        }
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
            return CaveShapes.roots(x, ground, z, way, random, (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 3.0, seed);
        }
        return null;
    }

    private static boolean isSwamp(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH);
    }

    private static CaveSite gas(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        if (ReliefTerrain.of(level) != null && random.nextInt(100) < 35) {
            return null;
        }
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
            CaveSite site = CaveShapes.gas(x, ground, z, way, random, (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 3.0, seed);
            if (site != null) {
                return site;
            }
        }
        return null;
    }

    private static CaveSite limestone(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        if (random.nextInt(4) == 0) {
            return null;
        }
        io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level);
        for (int i = 0; i < (relief == null ? 2 : 5); i++) {
            int x = x0 + random.nextInt(cell);
            // De sur a norte, hasta donde termina la tierra. El norte es para donde baja z.
            for (int z = z0 + cell - 1; z >= z0; z -= 6) {
                if (!isSea(biome(level, x, z - 26)) || isSea(biome(level, x, z + 40)) || !BasinRocks.isBasin(biome(level, x, z + 40))) {
                    continue;
                }
                if (relief != null) {
                    // La costa nueva baja muy de a poco: la boca queda en un peñasco, con el agua playa adelante.
                    var spot = relief.at(x, z);
                    if (spot.coast < 0.0 || spot.coast > 7.0 || spot.river < 20.0 || spot.mud > 0.7 || relief.at(x, z - 12).coast > -3.0 || relief.at(x, z + 25).coast < 15.0) {
                        continue;
                    }
                } else if (height(level, x, z) < 62 || height(level, x, z - 9) > 60 || height(level, x, z - 18) > 59 || height(level, x, z + 20) < 62) {
                    continue;
                }
                int shore = z;
                while (shore > z - 9 && height(level, x, shore - 1) >= 62) {
                    shore--;
                }
                return CaveShapes.limestone(x, shore, random, seed);
            }
        }
        return null;
    }

    /** Busca una ladera: que adelante baje y que atrás haya montaña de sobra para tapar las salas. */
    private static CaveSite mine(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        for (int i = 0; i < 14; i++) {
            int x = x0 + random.nextInt(cell);
            int z = z0 + random.nextInt(cell);
            if (!ModBiomes.isRange(biome(level, x, z))) {
                continue;
            }
            int ground = height(level, x, z);
            if (ground < 78 || ground > 165) {
                continue;
            }
            double best = 0.0;
            double way = 0.0;
            for (int turn = 0; turn < 8; turn++) {
                double angle = turn * Math.PI / 4.0;
                int front = height(level, x - (int) (Math.cos(angle) * 12.0), z - (int) (Math.sin(angle) * 12.0));
                if (front > ground - 4) {
                    continue;
                }
                int[] over = new int[3];
                for (int far = 0; far < 3; far++) {
                    over[far] = height(level, x + (int) (Math.cos(angle) * (15.0 + far * 14.0)), z + (int) (Math.sin(angle) * (15.0 + far * 14.0))) - ground;
                }
                if (over[0] >= 9 && over[1] >= 11 && over[2] >= 6 && over[1] + ground - front > best && ModBiomes.isRange(biome(level, x + (int) (Math.cos(angle) * 50.0), z + (int) (Math.sin(angle) * 50.0)))) {
                    best = over[1] + ground - front;
                    way = angle;
                }
            }
            if (best == 0.0) {
                continue;
            }
            CaveSite site = CaveShapes.mine(x, ground, z, way, random, (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 3.0, seed);
            if (site != null) {
                return site;
            }
        }
        return null;
    }

    private static boolean isBurnt(Holder<Biome> biome) {
        return biome.is(ModBiomes.BURNT_UPLAND);
    }

    /** La veta de arriba, a unos quince bloques del suelo: por eso el calor llega afuera. */
    private static CaveSite embers(ServerLevel level, SingleThreadedRandomSource random, int x0, int z0, int cell, long seed) {
        for (int i = 0; i < 10; i++) {
            int x = x0 + random.nextInt(cell);
            int z = z0 + random.nextInt(cell);
            int ground = isBurnt(biome(level, x, z)) ? firm(level, x, z, 68, 88) : 0;
            if (ground == 0) {
                continue;
            }
            double way = random.nextDouble() * Math.PI * 2.0;
            int deep = 55;
            int drop = ground - deep;
            double hx = x + Math.cos(way) * (drop + 13.0);
            double hz = z + Math.sin(way) * (drop + 13.0);
            // Que quede techo encima de la sala y de las puntas.
            if (!isBurnt(biome(level, (int) hx, (int) hz)) || !isBurnt(biome(level, (int) (hx + Math.cos(way) * 18.0), (int) (hz + Math.sin(way) * 18.0)))
                    || height(level, (int) hx, (int) hz) < 67 || height(level, (int) (hx + Math.cos(way) * 18.0), (int) (hz + Math.sin(way) * 18.0)) < 67) {
                continue;
            }
            CaveSite site = CaveShapes.embers(x, ground, z, way, random, (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 3.0, seed);
            if (site != null) {
                return site;
            }
        }
        return null;
    }

    /** En el agujero de un techo caído, o pegado al borde. Ahí no crece ningún árbol: el resto de la copa quedaría flotando. */
    static boolean isSunken(net.minecraft.world.level.WorldGenLevel level, BlockPos pos) {
        Era era = Era.of(level.getLevel().dimension());
        if (era == null || !PaleoMap.covers(era)) {
            return false;
        }
        if (TitanSites.isCleared(level.getLevel(), pos)) {
            return true;
        }
        io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level.getLevel());
        if (relief != null && ReliefGround.isOpen(relief, pos)) {
            return true;
        }
        for (CaveSite site : touching(level.getLevel(), pos.getX() & ~15, pos.getZ() & ~15)) {
            if (site.kind == CaveSite.Kind.SKYLIGHT && Math.hypot(pos.getX() - site.heart.getX(), pos.getZ() - site.heart.getZ()) < 17.0) {
                return true;
            }
            // Tampoco arriba de una bajada: taparía la entrada.
            for (int dx = -2; dx <= 2; dx += 2) {
                for (int dz = -2; dz <= 2; dz += 2) {
                    int feet = site.trail(pos.getX() + dx, pos.getZ() + dz);
                    if (feet != Integer.MIN_VALUE && Math.abs(feet - pos.getY()) < 8) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Las cavernas grandes. Cada una tiene su franja de altura, así no se pisan entre ellas ni con las otras cuevas. */
    private static CaveSite cavern(ServerLevel level, CaveSite.Kind kind, SingleThreadedRandomSource random, int column, int row, long seed) {
        // El lago y el salón van a la misma altura: en cada casilla toca uno solo.
        if (kind == CaveSite.Kind.LAKE && Math.floorMod(column + row, 2) == 1 || kind == CaveSite.Kind.COLUMNS && Math.floorMod(column + row, 2) == 0) {
            return null;
        }
        // El margen aleja las de casillas vecinas.
        int margin = kind == CaveSite.Kind.SKYLIGHT ? 0 : 60;
        for (int i = 0; i < 16; i++) {
            int x = column * kind.cell + margin + random.nextInt(kind.cell - margin * 2);
            int z = row * kind.cell + margin + random.nextInt(kind.cell - margin * 2);
            double way = random.nextDouble() * Math.PI * 2.0;
            if (kind == CaveSite.Kind.SKYLIGHT) {
                CaveSite site = skylight(level, random, x, z, way, seed);
                if (site != null) {
                    return site;
                }
                continue;
            }
            Holder<Biome> biome = biome(level, x, z);
            if (!BasinRocks.isBasin(biome) && !ModBiomes.isRange(biome)) {
                continue;
            }
            int deep = kind == CaveSite.Kind.LAKE ? 14 : kind == CaveSite.Kind.COLUMNS ? 15 : -30;
            // Que quede techo de sobra, también abajo del mar.
            boolean roofed = height(level, x, z) >= deep + 28;
            for (int side = 0; side < 4 && roofed; side++) {
                roofed = height(level, x + (side - 1) % 2 * 36, z + (side - 2) % 2 * 36) >= deep + 28;
            }
            if (!roofed) {
                continue;
            }
            CaveShapes.Roof roof = (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 14.0;
            CaveSite site = kind == CaveSite.Kind.LAKE ? CaveShapes.lake(x, z, way, random, roof, seed) : kind == CaveSite.Kind.COLUMNS ? CaveShapes.columns(x, z, way, random, roof, seed) : CaveShapes.petrified(x, z, way, random, roof, seed);
            if (site != null) {
                return site;
            }
        }
        return null;
    }

    private static CaveSite skylight(ServerLevel level, SingleThreadedRandomSource random, int x, int z, double way, long seed) {
        Holder<Biome> biome = biome(level, x, z);
        if (!biome.is(ModBiomes.COAL_SWAMP) && !isBurnt(biome) && !biome.is(ModBiomes.LAST_REFUGE)) {
            return null;
        }
        int ground = firm(level, x, z, 66, 92);
        if (ground == 0) {
            return null;
        }
        for (int[] step : new int[][] {{20, 0}, {-20, 0}, {0, 20}, {0, -20}}) {
            int side = height(level, x + step[0], z + step[1]);
            if (side < Math.max(63, ground - 3) || side > ground + 9) {
                return null;
            }
        }
        // Lejos de las otras cuevas que llegan hasta arriba.
        BlockPos center = new BlockPos(x, ground, z);
        for (CaveSite.Kind other : List.of(CaveSite.Kind.ROOTS, CaveSite.Kind.GAS, CaveSite.Kind.EMBERS)) {
            CaveSite near = nearest(level, other, center, other.cell);
            if (near != null && Math.hypot(near.mouth.getX() - x, near.mouth.getZ() - z) < other.reach + 30) {
                return null;
            }
        }
        return CaveShapes.skylight(x, ground, z, way, random, (px, pz, top) -> height(level, (int) px, (int) pz) >= top + 3.0, seed);
    }

    private static boolean isSea(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_LAGOON) || biome.is(ModBiomes.CRINOID_SEA);
    }

    private CaveSites() {
    }
}
