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
            double dx = Math.cos(way);
            double dz = Math.sin(way);
            double side = random.nextBoolean() ? 1.0 : -1.0;
            double sx = -dz * side;
            double sz = dx * side;
            CaveSite site = new CaveSite(CaveSite.Kind.MINE, new BlockPos(x, ground, z), BlockPos.containing(x + dx * 32.0, ground - 14, z + dz * 32.0), seed);
            // La galería de entrada, casi derecha.
            site.add(x - dx * 6.0, ground + 1.8, z - dz * 6.0, x + dx * 14.0, ground + 0.6, z + dz * 14.0, 3.0, 1.0);
            // La primera sala, con el pozo de un lado.
            site.add(x + dx * 22.0, ground + 1.0, z + dz * 22.0, x + dx * 24.0, ground + 1.0, z + dz * 24.0, 10.5, 0.48);
            site.pit = BlockPos.containing(x + dx * 25.0 + sx * 3.5, ground - 4, z + dz * 25.0 + sz * 3.5);
            // La bajada segura: sale del otro lado de la sala y da la vuelta.
            double rx = x + dx * 27.0 - sx * 13.0;
            double rz = z + dz * 27.0 - sz * 13.0;
            site.add(x + dx * 21.0 - sx * 7.0, ground - 1.5, z + dz * 21.0 - sz * 7.0, rx, ground - 6.0, rz, 2.5, 1.0);
            site.add(rx, ground - 6.0, rz, rx + dx * 13.0, ground - 10.0, rz + dz * 13.0, 2.5, 1.0);
            site.add(rx + dx * 13.0, ground - 10.0, rz + dz * 13.0, x + dx * 36.0, ground - 14.5, z + dz * 36.0, 2.6, 1.0);
            // La sala honda, la de la antracita, con tres galerías cortas.
            site.add(x + dx * 30.0, ground - 14.0, z + dz * 30.0, x + dx * 33.0, ground - 14.0, z + dz * 33.0, 11.0, 0.52);
            // Por la senda se llega hasta el fondo sin pisar el piso flojo.
            double[][] path = {{-3.0, 0.0, -1.0}, {14.0, 0.0, -2.0}, {20.0, -6.5, -4.0}, {27.0, -13.0, -8.0}, {40.0, -13.0, -13.0}, {34.0, -3.0, -19.0}};
            for (int j = 1; j < path.length; j++) {
                double[] a = path[j - 1];
                double[] b = path[j];
                site.walk(x + dx * a[0] + sx * a[1], ground + a[2], z + dz * a[0] + sz * a[1], x + dx * b[0] + sx * b[1], ground + b[2], z + dz * b[0] + sz * b[1]);
            }
            for (int arm = -1; arm <= 1; arm++) {
                double turn = way + arm * 1.1 + (random.nextDouble() - 0.5) * 0.4;
                double ax = x + dx * 32.0 + Math.cos(turn) * 21.0;
                double az = z + dz * 32.0 + Math.sin(turn) * 21.0;
                site.add(x + dx * 32.0, ground - 15.5, z + dz * 32.0, ax, ground - 14.5, az, 2.4, 0.9);
                site.add(ax, ground - 14.0, az, ax, ground - 14.0, az, 4.4, 0.8);
                site.nodes.add(BlockPos.containing(ax, ground - 14.5, az));
            }
            return site;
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
            CaveSite site = new CaveSite(CaveSite.Kind.EMBERS, new BlockPos(x, ground, z), BlockPos.containing(hx, deep, hz), seed);
            site.add(hx, deep, hz, hx, deep, hz, 7.5, 0.52);
            double fx = x + Math.cos(way) * (drop + 2.0);
            double fz = z + Math.sin(way) * (drop + 2.0);
            site.add(x - Math.cos(way) * 1.5, ground + 1.5, z - Math.sin(way) * 1.5, fx, deep + 0.5, fz, 2.5, 1.0);
            // Arriba, el suelo hundido: abajo el carbón se hizo ceniza y ya no sostiene nada.
            site.add(x, ground + 1.0, z, x, ground + 1.0, z, 5.0, 0.8);
            site.add(x, ground, z, x + Math.cos(way) * 7.0, ground - 7.0, z + Math.sin(way) * 7.0, 3.4, 1.0);
            site.add(fx, deep, fz, hx, deep, hz, 2.6, 0.85);
            double foot = Math.max(deep - 2.0 - BasinRocks.sway((int) fx, (int) fz), ground - (drop + 6.0) * 0.95);
            site.walk(x - Math.cos(way) * 5.0, ground, z - Math.sin(way) * 5.0, fx, foot, fz);
            site.walk(fx, foot, fz, hx, deep - 3.0 - BasinRocks.sway((int) hx, (int) hz), hz);
            int arms = 4;
            for (int arm = 0; arm < arms; arm++) {
                double turn = way + (arm - (arms - 1) / 2.0) * 1.25 + (random.nextDouble() - 0.5) * 0.4;
                double far = 14.0 + random.nextDouble() * 7.0;
                double ax = hx + Math.cos(turn) * far;
                double az = hz + Math.sin(turn) * far;
                site.add(hx, deep - 0.3, hz, ax, deep - 0.3, az, 2.5, 0.8);
                site.add(ax, deep + 0.6, az, ax, deep + 0.6, az, 5.2, 0.66);
                site.nodes.add(BlockPos.containing(ax, deep, az));
            }
            return site;
        }
        return null;
    }

    /** En el agujero de un techo caído, o pegado al borde. Ahí no crece ningún árbol: el resto de la copa quedaría flotando. */
    static boolean isSunken(net.minecraft.world.level.WorldGenLevel level, BlockPos pos) {
        Era era = Era.of(level.getLevel().dimension());
        if (era == null || !PaleoMap.covers(era)) {
            return false;
        }
        for (CaveSite site : touching(level.getLevel(), pos.getX() & ~15, pos.getZ() & ~15)) {
            if (site.kind == CaveSite.Kind.SKYLIGHT && Math.hypot(pos.getX() - site.heart.getX(), pos.getZ() - site.heart.getZ()) < 17.0) {
                return true;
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
            double dx = Math.cos(way);
            double dz = Math.sin(way);
            if (kind == CaveSite.Kind.SKYLIGHT) {
                CaveSite site = skylight(level, x, z, way, seed);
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
            CaveSite site = new CaveSite(kind, new BlockPos(x, deep, z), new BlockPos(x, deep, z), seed);
            site.turn = way;
            double side = random.nextBoolean() ? 1.0 : -1.0;
            switch (kind) {
                case LAKE -> {
                    site.add(x - dx * 13.0, deep, z - dz * 13.0, x + dx * 13.0, deep, z + dz * 13.0, 25.0, 0.48);
                    site.add(x - dz * side * 24.0, deep - 1.0, z + dx * side * 24.0, x - dz * side * 30.0, deep - 1.0, z + dx * side * 30.0, 14.0, 0.6);
                    for (int island = 0; island < 4; island++) {
                        double turn = way + island * 1.57 + random.nextDouble();
                        double far = island == 0 ? 3.0 : 11.0 + random.nextDouble() * 8.0;
                        site.nodes.add(BlockPos.containing(x + Math.cos(turn) * far, CaveSite.LAKE_LEVEL + 2 + random.nextInt(2), z + Math.sin(turn) * far));
                    }
                }
                case COLUMNS -> {
                    site.add(x - dx * 9.0, deep, z - dz * 9.0, x + dx * 9.0, deep, z + dz * 9.0, 25.0, 0.52);
                    for (int end = -1; end <= 1; end += 2) {
                        site.add(x + dx * end * 30.0, deep - 2.0, z + dz * end * 30.0, x + dx * end * 34.0, deep - 2.0, z + dz * end * 34.0, 12.0, 0.7);
                    }
                }
                default -> {
                    site.add(x - dx * 12.0, deep, z - dz * 12.0, x + dx * 12.0, deep, z + dz * 12.0, 25.0, 0.5);
                    for (int arm = 0; arm < 3; arm++) {
                        double turn = way + 0.6 + arm * 2.09;
                        double ax = x + Math.cos(turn) * 46.0;
                        double az = z + Math.sin(turn) * 46.0;
                        site.add(x + Math.cos(turn) * 16.0, deep - 4.0, z + Math.sin(turn) * 16.0, ax, deep - 5.0, az, 5.5, 0.9);
                        site.add(ax, deep - 4.0, az, ax, deep - 4.0, az, 10.0, 0.7);
                        site.nodes.add(BlockPos.containing(ax, deep - 5.0, az));
                    }
                }
            }
            return site;
        }
        return null;
    }

    private static CaveSite skylight(ServerLevel level, int x, int z, double way, long seed) {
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
            if (side < Math.max(64, ground - 3) || side > ground + 9) {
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
        CaveSite site = new CaveSite(CaveSite.Kind.SKYLIGHT, BlockPos.containing(x + Math.cos(way) * 13.0, ground, z + Math.sin(way) * 13.0), new BlockPos(x, ground - 19, z), seed);
        site.add(x, ground - 19, z, x, ground - 19, z, 24.0, 0.6);
        site.add(x, ground - 9, z, x, ground + 4, z, 8.5, 1.0);
        // La rampa da la vuelta por la pared, de arriba al fondo.
        double[] last = null;
        for (int i = 0; i <= 8; i++) {
            double turn = way + i * 0.5;
            double far = Math.min(17.0, 13.0 + i * 0.8);
            double[] at = {x + Math.cos(turn) * far, ground - i * 3.9, z + Math.sin(turn) * far};
            if (last != null) {
                site.walk(last[0], last[1], last[2], at[0], at[1], at[2]);
            }
            last = at;
        }
        return site;
    }

    private static boolean isSea(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_LAGOON) || biome.is(ModBiomes.CRINOID_SEA);
    }

    private CaveSites() {
    }
}
