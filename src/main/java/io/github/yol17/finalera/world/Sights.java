package io.github.yol17.finalera.world;

import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Las cosas que vale la pena ir a ver en el Carbonífero. El mapa se reparte en casilleros grandes y en cada uno entra una sola, nunca cerca del
 * borde: desde cualquier lado se ve una y nada más. En muchos no hay ninguna. Dónde va cada una sale del relieve, sin generar nada.
 */
public final class Sights {
    public enum Kind {
        /** Tocones de un bosque que tapó el barro. */
        STUMPS(15),
        /** Un animal que dejó la marea. */
        STRANDED(8),
        /** Un lomo de algas en el fondo del mar. */
        MOUND(17),
        /** Una lagunita en un hueco de la cordillera. */
        TARN(14),
        /** Un derrumbe que dejó algo a la vista. */
        SLIDE(25),
        /** Un árbol gigante partido por un rayo. */
        SPLIT_TREE(18),
        /** Una montaña de troncos caídos. */
        LOG_PILE(14),
        /** Un tronco cruzado sobre un río. */
        BRIDGE(23),
        /** Un claro quemado que está rebrotando. */
        BURN(17),
        /** Un charco que se seca, lleno de anfibios. */
        PUDDLE(13),
        /** Un pedazo de bosque tapado por ceniza. */
        ASHEN(31);

        public final int reach;

        Kind(int reach) {
            this.reach = reach;
        }
    }

    /** "pos" es el medio, a la altura del piso o del agua; "turn", hacia dónde mira; "size" y "form" dependen de qué es. */
    public record Sight(Kind kind, BlockPos pos, long seed, double turn, double size, int form) {
        Random random() {
            Random random = new Random(seed);
            random.nextInt();
            return random;
        }

        public double far(double x, double z) {
            return Math.hypot(x - pos.getX(), z - pos.getZ());
        }
    }

    private static final int CELL = 128;
    /** Lo más lejos que puede quedar del medio del casillero. */
    private static final int SWAY = 38;
    private static final int SEA_CELL = 76;
    private static final Map<Relief, Map<Long, Optional<Sight>>> KNOWN = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<ServerLevel, Map<Sight, Boolean>> CAVES = Collections.synchronizedMap(new WeakHashMap<>());

    /** Las que pueden tocar ese cuadrado. */
    public static List<Sight> touching(Relief relief, int x0, int z0, int x1, int z1) {
        List<Sight> found = new ArrayList<>(2);
        if (relief.isFirst()) {
            return found;
        }
        collect(relief, found, CELL, 31, 0, x0, z0, x1, z1);
        collect(relief, found, SEA_CELL, 17, 1, x0, z0, x1, z1);
        return found;
    }

    private static void collect(Relief relief, List<Sight> found, int cell, int most, int layer, int x0, int z0, int x1, int z1) {
        for (int i = Math.floorDiv(x0 - most, cell); i <= Math.floorDiv(x1 + most, cell); i++) {
            for (int j = Math.floorDiv(z0 - most, cell); j <= Math.floorDiv(z1 + most, cell); j++) {
                Sight sight = in(relief, i, j, layer);
                if (sight != null && sight.pos.getX() + sight.kind.reach >= x0 && sight.pos.getX() - sight.kind.reach <= x1
                        && sight.pos.getZ() + sight.kind.reach >= z0 && sight.pos.getZ() - sight.kind.reach <= z1) {
                    found.add(sight);
                }
            }
        }
    }

    private static Sight in(Relief relief, int i, int j, int layer) {
        Map<Long, Optional<Sight>> known = KNOWN.computeIfAbsent(relief, any -> new ConcurrentHashMap<>());
        long key = ((long) i << 33 ^ (j & 0xFFFFFFFFL)) << 1 | layer;
        Optional<Sight> sight = known.get(key);
        if (sight == null) {
            if (known.size() > 20000) {
                known.clear();
            }
            Random random = new Random(relief.seed() * 31L + i * 341873128712L + j * 132897987541L + layer * 77003L);
            random.nextInt();
            sight = Optional.ofNullable(layer == 0 ? land(relief, i, j, random) : sea(relief, i, j, random));
            known.put(key, sight);
        }
        return sight.orElse(null);
    }

    /** La más cercana de ese tipo, o nulo. "form" menor que cero es cualquiera. */
    public static Sight nearest(ServerLevel level, Kind kind, int form, int x, int z, int radius) {
        Relief relief = ReliefTerrain.of(level);
        if (relief == null) {
            return null;
        }
        // Primero cerca y después más lejos: preguntar por las cuevas de cada una es lo que tarda.
        for (int reach = Math.min(600, radius); ; reach = Math.min(radius, reach * 2)) {
            List<Sight> found = touching(relief, x - reach, z - reach, x + reach, z + reach);
            found.removeIf(sight -> sight.kind != kind || form >= 0 && sight.form != form);
            found.sort(java.util.Comparator.comparingDouble(sight -> sight.far(x, z)));
            for (Sight sight : found) {
                if (isAllowed(level, sight)) {
                    return sight;
                }
            }
            if (reach >= radius) {
                return null;
            }
        }
    }

    /** Si hay alguna a menos de esa distancia: ahí no puede caer la máquina ni armarse el lugar donde se cargan las celdas. */
    public static boolean isNear(ServerLevel level, BlockPos pos, int radius) {
        Era era = Era.of(level.dimension());
        Relief relief = era == null || !PaleoMap.covers(era) ? null : ReliefTerrain.of(level);
        if (relief == null) {
            return false;
        }
        for (Sight sight : touching(relief, pos.getX() - radius, pos.getZ() - radius, pos.getX() + radius, pos.getZ() + radius)) {
            if (sight.far(pos.getX(), pos.getZ()) < sight.kind.reach + radius) {
                return true;
            }
        }
        return false;
    }

    /** Ni adentro del campo de un titán, ni en sus caminos, ni arriba de la boca de una cueva. */
    public static boolean isAllowed(ServerLevel level, Sight sight) {
        int x = sight.pos.getX();
        int z = sight.pos.getZ();
        for (TitanField field : TitanSites.fields(level)) {
            if (field.far(x, z) < field.end() + sight.kind.reach + 6.0 || field.trail(x, z) < sight.kind.reach + 5.0 || Math.abs(field.track(x, z)) < sight.kind.reach + 5.0) {
                return false;
            }
        }
        return CAVES.computeIfAbsent(level, any -> new ConcurrentHashMap<>()).computeIfAbsent(sight, any -> {
            for (CaveSite.Kind kind : CaveSite.Kind.values()) {
                CaveSite site = CaveSites.nearest(level, kind, sight.pos, sight.kind.reach + 54);
                if (site != null && Math.hypot(site.mouth.getX() - x, site.mouth.getZ() - z) < sight.kind.reach + (kind == CaveSite.Kind.LIMESTONE ? 52.0 : 22.0)) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Donde no puede crecer un árbol porque hay algo de esto. */
    static boolean isClear(Relief relief, int x, int z) {
        for (Sight sight : touching(relief, x, z, x, z)) {
            double far = sight.far(x, z);
            if (far < switch (sight.kind) {
                case TARN -> sight.size + 7.0;
                case SLIDE -> 21.0;
                case SPLIT_TREE -> 17.0;
                case LOG_PILE -> 13.0;
                case BURN -> 15.0;
                case PUDDLE -> 13.0;
                case ASHEN -> 29.0;
                case BRIDGE -> Math.abs((x - sight.pos.getX()) * Math.sin(sight.turn) - (z - sight.pos.getZ()) * Math.cos(sight.turn)) < 4.0 ? sight.size + 5.0 : 0.0;
                default -> 0.0;
            }) {
                return true;
            }
        }
        return false;
    }

    /** Donde el suelo ya no es el del relieve, o no va nada más encima. */
    static boolean isBusy(List<Sight> sights, int x, int z) {
        for (Sight sight : sights) {
            if (sight.far(x, z) < switch (sight.kind) {
                case TARN -> sight.size + 5.0;
                case SLIDE -> 24.0;
                case PUDDLE -> 11.0;
                case ASHEN -> 28.0;
                case BURN, LOG_PILE -> 12.0;
                case STRANDED -> 4.0;
                default -> 0.0;
            }) {
                return true;
            }
        }
        return false;
    }

    // --- dónde va cada una ---

    private static Sight land(Relief relief, int i, int j, Random random) {
        // Uno de cada seis casilleros queda vacío pase lo que pase.
        if (random.nextInt(6) == 0) {
            return null;
        }
        int roll = random.nextInt(100);
        int second = random.nextInt(100);
        long seed = random.nextLong();
        // La playa es angosta: primero se busca ahí, que si no siempre ganaría lo de tierra adentro.
        for (int tries = 0; tries < 66; tries++) {
            int x = i * CELL + CELL / 2 + random.nextInt(SWAY * 2 + 1) - SWAY;
            int z = j * CELL + CELL / 2 + random.nextInt(SWAY * 2 + 1) - SWAY;
            double turn = random.nextDouble() * Math.PI * 2.0;
            Spot spot = relief.at(x, z);
            if (tries < 40 && !(spot.beach > 0.7 && spot.water == 0)) {
                continue;
            }
            Sight sight = judge(relief, spot, x, z, turn, roll, second, seed);
            if (sight != null) {
                return sight;
            }
        }
        return null;
    }

    private static Sight judge(Relief relief, Spot spot, int x, int z, double turn, int roll, int second, long seed) {
        boolean dry = relief.isDry();
        if (spot.water > 0) {
            return roll >= 66 && !spot.still && spot.river < -2.5 && spot.coast > 90.0 && spot.base < 92.0 ? bridge(relief, spot, x, z, seed) : null;
        }
        if (spot.river < 6.0) {
            return null;
        }
        if (spot.beach > 0.7 && spot.coast > 11.0 && spot.coast < 48.0) {
            if (spot.stony > 0.4 || !isFlat(relief, x, z, 4, 1)) {
                return null;
            }
            if (spot.mud > 0.6 && roll < 58) {
                return new Sight(Kind.STUMPS, new BlockPos(x, spot.feet(), z), seed, turn, 11.0, 0);
            }
            // Lo demás de la playa queda vacío a propósito.
            if (roll < 58 || roll > 84) {
                return null;
            }
            int form = dry ? second < 66 ? 0 : 1 : second < 60 ? 0 : second < 91 ? 1 : 2;
            return form == 2 && !isFlat(relief, x, z, 7, 2) ? null : new Sight(Kind.STRANDED, new BlockPos(x, spot.feet(), z), seed, turn, 0.0, form);
        }
        if (spot.beach > 0.05 || spot.coast < 75.0) {
            return null;
        }
        if (spot.base > 92.0) {
            double up = Math.atan2(spot.upZ, spot.upX);
            if (spot.base > 118.0) {
                if (spot.height > 206.0) {
                    return null;
                }
                if (roll > 93 && spot.height < 150.0) {
                    return splitTree(relief, spot, x, z, turn, seed);
                }
                return roll < 66 ? spot.height > 126.0 ? tarn(relief, x, z, seed, second) : null : roll < 88 ? slide(relief, spot, x, z, up, second, seed) : null;
            }
            return roll < 9 ? splitTree(relief, spot, x, z, turn, seed) : roll < 28 ? slide(relief, spot, x, z, up, second, seed) : null;
        }
        if (spot.base > 71.0) {
            return roll < 5 ? splitTree(relief, spot, x, z, turn, seed) : roll < 30 ? pile(relief, spot, x, z, seed) : roll < 50 ? burn(relief, spot, x, z, seed) : null;
        }
        if (spot.reedy || spot.clear) {
            return null;
        }
        if (dry) {
            return roll < 3 ? spot.height > 64.0 && isFlat(relief, x, z, 20, 4) ? new Sight(Kind.ASHEN, new BlockPos(x, spot.feet(), z), seed, turn, 26.0, 0) : null
                    : roll < 44 ? puddle(relief, spot, x, z, seed) : roll < 60 ? burn(relief, spot, x, z, seed) : roll < 72 ? pile(relief, spot, x, z, seed) : null;
        }
        return roll < 42 ? pile(relief, spot, x, z, seed) : roll < 62 ? burn(relief, spot, x, z, seed) : null;
    }

    private static boolean isFlat(Relief relief, int x, int z, int radius, int most) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < 17; i++) {
            double far = i == 0 ? 0.0 : i < 9 ? radius * 0.5 : radius;
            Spot spot = relief.at(x + (int) Math.round(Math.cos(i * Math.PI / 4.0) * far), z + (int) Math.round(Math.sin(i * Math.PI / 4.0) * far));
            if (spot.water > 0) {
                return false;
            }
            low = Math.min(low, spot.feet());
            high = Math.max(high, spot.feet());
        }
        return high - low <= most;
    }

    private static Sight pile(Relief relief, Spot spot, int x, int z, long seed) {
        if (!isFlat(relief, x, z, 9, 2)) {
            return null;
        }
        int top = spot.feet();
        for (int dx = -9; dx <= 9; dx += 3) {
            for (int dz = -9; dz <= 9; dz += 3) {
                top = Math.max(top, relief.at(x + dx, z + dz).feet());
            }
        }
        return new Sight(Kind.LOG_PILE, new BlockPos(x, top, z), seed, (seed & 1) * Math.PI / 2.0, 10.0, 0);
    }

    private static Sight burn(Relief relief, Spot spot, int x, int z, long seed) {
        return isFlat(relief, x, z, 9, 3) ? new Sight(Kind.BURN, new BlockPos(x, spot.feet(), z), seed, 0.0, 14.0, 0) : null;
    }

    private static Sight puddle(Relief relief, Spot spot, int x, int z, long seed) {
        if (!isFlat(relief, x, z, 5, 1)) {
            return null;
        }
        int low = spot.feet();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                low = Math.min(low, relief.at(x + dx, z + dz).feet());
            }
        }
        return spot.feet() - low > 1 ? null : new Sight(Kind.PUDDLE, new BlockPos(x, low, z), seed, 0.0, 10.0, 0);
    }

    private static Sight splitTree(Relief relief, Spot spot, int x, int z, double turn, long seed) {
        if (spot.slope > 0.7 || !isFlat(relief, x, z, 4, 5)) {
            return null;
        }
        // Sobre una loma: tiene que asomar por arriba del bosque que lo rodea.
        int lower = 0;
        for (int i = 0; i < 8; i++) {
            lower += relief.at(x + (int) Math.round(Math.cos(i * Math.PI / 4.0) * 36.0), z + (int) Math.round(Math.sin(i * Math.PI / 4.0) * 36.0)).feet() < spot.feet() - 4 ? 1 : 0;
        }
        return lower < 5 ? null : new Sight(Kind.SPLIT_TREE, new BlockPos(x, spot.feet(), z), seed, turn, 44.0, 0);
    }

    /** El agua llega hasta la parte más baja del borde: así no se vuelca. */
    private static Sight tarn(Relief relief, int x, int z, long seed, int second) {
        for (double radius = 5.0 + second / 24.0; radius > 4.0; radius -= 1.5) {
            Sight sight = tarn(relief, x, z, seed, radius);
            if (sight != null) {
                return sight;
            }
        }
        return null;
    }

    private static Sight tarn(Relief relief, int x, int z, long seed, double radius) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double far = Math.hypot(dx, dz);
                if (far > radius + 3.0) {
                    continue;
                }
                Spot spot = relief.at(x + dx, z + dz);
                if (spot.river < 14.0 || spot.water > 0) {
                    return null;
                }
                if (far > radius - 2.5) {
                    low = Math.min(low, spot.feet());
                    high = Math.max(high, spot.feet());
                }
            }
        }
        return high - low > 9 ? null : new Sight(Kind.TARN, new BlockPos(x, low, z), seed, 0.0, radius, 0);
    }

    /** Las formas: de cero a tres, qué veta asoma; cuatro, la entrada a una cueva. */
    private static Sight slide(Relief relief, Spot spot, int x, int z, double up, int second, long seed) {
        int cx = x + (int) Math.round(Math.cos(up) * 8.0);
        int cz = z + (int) Math.round(Math.sin(up) * 8.0);
        int rise = relief.at(cx, cz).feet() - spot.feet();
        int back = relief.at(x + (int) Math.round(Math.cos(up) * 15.0), z + (int) Math.round(Math.sin(up) * 15.0)).feet() - spot.feet();
        if (spot.river < 20.0 || rise < 4 || rise > 13 || back < 8 || back > 28) {
            return null;
        }
        boolean deep = second < 40;
        for (int far = 20; far <= 32 && deep; far += 4) {
            deep = relief.at(x + (int) Math.round(Math.cos(up) * far), z + (int) Math.round(Math.sin(up) * far)).feet() - spot.feet() > 14;
        }
        return new Sight(Kind.SLIDE, new BlockPos(x, spot.feet(), z), seed, up, 0.0, deep ? 4 : second % 4);
    }

    /** Busca por dónde es más corto cruzar y apoya el tronco en las dos orillas. */
    private static Sight bridge(Relief relief, Spot spot, int x, int z, long seed) {
        Sight best = null;
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 12.0;
            int[] ends = new int[2];
            int[] feet = new int[2];
            for (int side = 0; side < 2; side++) {
                int far = 1;
                while (far < 17) {
                    Spot next = relief.at(x + (int) Math.round(Math.cos(angle) * (side == 0 ? far : -far)), z + (int) Math.round(Math.sin(angle) * (side == 0 ? far : -far)));
                    if (next.water == 0) {
                        ends[side] = far;
                        feet[side] = next.feet();
                        break;
                    }
                    far++;
                }
            }
            int wide = ends[0] + ends[1];
            // Derecho queda mucho mejor que en diagonal.
            wide += i % 6 == 0 ? 0 : 3;
            if (ends[0] == 0 || ends[1] == 0 || wide < 7 || Math.abs(feet[0] - feet[1]) > 2 || best != null && wide / 2.0 >= best.size) {
                continue;
            }
            double middle = (ends[0] - ends[1]) / 2.0;
            // Queda a ras de la orilla más alta, y nunca abajo del agua.
            int y = Math.max(Math.max(feet[0], feet[1]), spot.water + 1);
            best = new Sight(Kind.BRIDGE, new BlockPos(x + (int) Math.round(Math.cos(angle) * middle), y, z + (int) Math.round(Math.sin(angle) * middle)), seed, angle, wide / 2.0 - (i % 6 == 0 ? 0.0 : 1.0), 0);
        }
        return best;
    }

    private static Sight sea(Relief relief, int i, int j, Random random) {
        // Abundaban al final del Carbonífero.
        if (random.nextInt(100) >= (relief.isDry() ? 66 : 26)) {
            return null;
        }
        int x = i * SEA_CELL + 20 + random.nextInt(SEA_CELL - 40);
        int z = j * SEA_CELL + 20 + random.nextInt(SEA_CELL - 40);
        Spot spot = relief.at(x, z);
        double depth = Relief.SEA - spot.height;
        if (spot.coast > -60.0 || spot.coast < -560.0 || depth < 6.0 || depth > 27.0) {
            return null;
        }
        return new Sight(Kind.MOUND, new BlockPos(x, spot.feet(), z), random.nextLong(), random.nextDouble() * Math.PI, Math.min(depth - 3.0, 3.0 + random.nextInt(5)), 0);
    }

    private Sights() {
    }
}
