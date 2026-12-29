package io.github.yol17.finalera.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/**
 * El plano de cada cueva. No hay moldes: las salas brotan unas de otras, las galerías serpentean y se bifurcan, y cada tipo sortea
 * sus rasgos. Lo único fijo es lo que hace falta para que se pueda entrar, bajar y salir.
 */
final class CaveShapes {
    /** ¿Hay suelo de sobra arriba de ese lugar? */
    interface Roof {
        boolean covers(double x, double z, double top);
    }

    private record Room(double x, double z, double radius) {
    }

    private static double between(RandomSource random, double low, double high) {
        return low + random.nextDouble() * (high - low);
    }

    /** Que no se salga de lo que los chunks de alrededor van a mirar. */
    private static boolean fits(CaveSite site, double x, double z, double radius) {
        return Math.hypot(x - site.mouth.getX(), z - site.mouth.getZ()) + radius + 2.0 < site.kind.reach;
    }

    /** Una sala, redonda o estirada. {@code tall} es la mitad del alto. */
    private static Room room(CaveSite site, RandomSource random, double x, double y, double z, double radius, double tall) {
        double turn = random.nextDouble() * Math.PI;
        double long_ = radius * between(random, 0.0, 0.45);
        site.add(x - Math.cos(turn) * long_, y, z - Math.sin(turn) * long_, x + Math.cos(turn) * long_, y, z + Math.sin(turn) * long_, radius, Math.min(1.0, tall / radius));
        return new Room(x, z, radius + long_ * 0.5);
    }

    /** Le hace brotar salas a las que ya hay. Cada una se encima un poco con su madre y evita a las demás. */
    private static void grow(CaveSite site, RandomSource random, Roof roof, List<Room> rooms, int more, double y, double small, double big, double tall) {
        for (int i = 0; i < more; i++) {
            for (int attempt = 0; attempt < 14; attempt++) {
                Room mother = rooms.get(random.nextInt(rooms.size()));
                double radius = between(random, small, big);
                double turn = random.nextDouble() * Math.PI * 2.0;
                double far = (mother.radius + radius) * between(random, 0.62, 0.85);
                double x = mother.x + Math.cos(turn) * far;
                double z = mother.z + Math.sin(turn) * far;
                double high = tall * between(random, 0.6, 1.0);
                boolean clear = rooms.stream().allMatch(other -> other == mother || Math.hypot(other.x - x, other.z - z) > (other.radius + radius) * 0.7);
                if (clear && fits(site, x, z, radius * 1.45) && roof.covers(x, z, y + high)) {
                    // El piso de las salas chicas queda a la altura del de la grande.
                    rooms.add(room(site, random, x, y - (tall - high) * 0.8, z, radius, high));
                    break;
                }
            }
        }
    }

    /** Una galería que serpentea. Devuelve dónde termina y para dónde iba; si no pudo avanzar nada, nulo. */
    private static double[] wind(CaveSite site, RandomSource random, Roof roof, double x, double y, double z, double turn, double length, double radius, double squash) {
        double done = 0.0;
        double sway = between(random, 0.25, 0.9);
        while (done < length) {
            double step = Math.min(length - done, between(random, 5.0, 8.0));
            double nx = x + Math.cos(turn) * step;
            double nz = z + Math.sin(turn) * step;
            if (step < 2.0 || !fits(site, nx, nz, radius + 5.0) || !roof.covers(nx, nz, y + 6.0)) {
                break;
            }
            double wide = radius * between(random, 0.9, 1.25);
            site.add(x, y, z, nx, y, nz, wide, squash);
            x = nx;
            z = nz;
            done += step;
            turn += (random.nextDouble() - 0.5) * 2.0 * sway;
        }
        return done < 4.0 ? null : new double[] {x, z, turn, done};
    }

    /** Reparte galerías alrededor de una sala, a veces con una rama. Las puntas quedan en los nodos. {@code back} es para donde no va ninguna. */
    private static void arms(CaveSite site, RandomSource random, Roof roof, double x, double y, double z, double back, int count, double shortest, double longest, double radius, double end, double tall, double rise) {
        double open = Math.PI * 2.0 - 1.3;
        double first = back + 0.65 + random.nextDouble() * open / count;
        double[] last = null;
        for (int arm = 0; arm < count; arm++) {
            double turn = first + arm * open / count + (random.nextDouble() - 0.5) * 0.5 * open / count;
            double[] tip = wind(site, random, roof, x, y, z, turn, between(random, shortest, longest), radius, 0.82);
            if (tip == null) {
                continue;
            }
            tip(site, random, tip, y + rise, end, tall);
            if (random.nextInt(3) == 0) {
                double[] twig = wind(site, random, roof, (x + tip[0]) / 2.0, y, (z + tip[1]) / 2.0, turn + (random.nextBoolean() ? 1.1 : -1.1), between(random, 9.0, 14.0), radius * 0.9, 0.85);
                if (twig != null && Math.hypot(twig[0] - x, twig[1] - z) > 11.0) {
                    tip(site, random, twig, y + rise, end * 0.85, tall * 0.9);
                }
            }
            // A veces dos puntas se comunican y se puede dar la vuelta.
            if (last != null && random.nextInt(4) == 0 && Math.hypot(last[0] - tip[0], last[1] - tip[1]) < 24.0) {
                site.add(last[0], y, last[1], tip[0], y, tip[1], radius * 0.9, 0.85);
            }
            last = tip;
        }
    }

    private static void tip(CaveSite site, RandomSource random, double[] tip, double y, double radius, double tall) {
        double wide = radius * between(random, 0.75, 1.25);
        site.add(tip[0], y, tip[1], tip[0], y, tip[1], wide, Math.min(1.0, tall / wide));
        site.nodes.add(BlockPos.containing(tip[0], y, tip[1]));
    }

    // ---- Las del pantano

    static CaveSite roots(int x, int ground, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = Math.max(42, ground - 17 - random.nextInt(5));
        double wide = between(random, 10.0, 15.0);
        // El tocón cae sobre un costado de la sala, así se la ve entera al bajar.
        double off = between(random, 3.0, wide - 5.0);
        double cx = x + Math.cos(way) * off;
        double cz = z + Math.sin(way) * off;
        double tall = between(random, 5.2, 6.8);
        CaveSite site = new CaveSite(CaveSite.Kind.ROOTS, new BlockPos(x, ground, z), BlockPos.containing(cx, deep, cz), seed);
        site.add(cx, deep, cz, cx, deep, cz, wide, tall / wide);
        List<Room> rooms = new ArrayList<>(List.of(new Room(cx, cz, wide)));
        grow(site, random, roof, rooms, 1 + random.nextInt(4), deep - 0.5, 5.0, 9.0, 4.6);
        site.add(x, ground + 4.0, z, x, deep, z, 2.4, 1.0);
        // Hacia dónde se abren las raíces grandes, por el techo.
        int roots = 4 + random.nextInt(6);
        for (int root = 0; root < roots; root++) {
            double turn = root * Math.PI * 2.0 / roots + random.nextDouble() * 0.6;
            double far = between(random, 7.0, 19.0);
            site.nodes.add(BlockPos.containing(x + Math.cos(turn) * far, deep - 4.0, z + Math.sin(turn) * far));
        }
        return site;
    }

    /** La bajada por un hundimiento, con un codo. Devuelve dónde llega abajo. */
    private static double[] descend(CaveSite site, RandomSource random, int x, int ground, int z, double way, double hx, double hz, double deep, double radius) {
        double drop = ground - deep;
        double side = between(random, -9.0, 9.0);
        double kx = x + Math.cos(way) * drop * 0.5 - Math.sin(way) * side;
        double kz = z + Math.sin(way) * drop * 0.5 + Math.cos(way) * side;
        double fx = x + Math.cos(way) * (drop + 2.0);
        double fz = z + Math.sin(way) * (drop + 2.0);
        double upper = Math.hypot(kx - x, kz - z);
        double lower = Math.hypot(fx - kx, fz - kz);
        double knee = ground - drop * upper / (upper + lower);
        site.add(x, ground + 1.5, z, kx, knee + 1.5, kz, radius, 1.0);
        site.add(kx, knee + 1.5, kz, fx, deep + 0.5, fz, radius, 1.0);
        // Arriba el suelo se vino abajo, y se ve de lejos.
        double pan = between(random, 4.2, 6.4);
        site.add(x, ground + 1.0, z, x, ground + 1.0, z, pan, 4.0 / pan);
        site.add(x, ground, z, x + (kx - x) * 0.5, ground - (ground - knee) * 0.5, z + (kz - z) * 0.5, 3.4, 1.0);
        site.add(fx, deep, fz, hx, deep, hz, radius + 0.2, 0.82);
        // Y una senda que siempre se puede caminar.
        double foot = Math.max(deep - 2.0 - BasinRocks.sway((int) fx, (int) fz), ground - (5.0 + upper + lower) * 0.93);
        double middle = ground + (foot - ground) * (5.0 + upper) / (5.0 + upper + lower);
        double sx = (kx - x) / upper;
        double sz = (kz - z) / upper;
        site.walk(x - sx * 5.0, ground, z - sz * 5.0, kx, middle, kz);
        site.walk(kx, middle, kz, fx, foot, fz);
        site.walk(fx, foot, fz, hx, deep - 2.4 - BasinRocks.sway((int) hx, (int) hz), hz);
        return new double[] {fx, fz};
    }

    static CaveSite gas(int x, int ground, int z, double way, RandomSource random, Roof roof, long seed) {
        double far = ground - 39 + between(random, 10.0, 16.0);
        double hx = x + Math.cos(way) * far;
        double hz = z + Math.sin(way) * far;
        CaveSite site = new CaveSite(CaveSite.Kind.GAS, new BlockPos(x, ground, z), BlockPos.containing(hx, 39, hz), seed);
        double wide = between(random, 4.6, 7.6);
        site.add(hx, 39, hz, hx, 39, hz, wide, between(random, 3.2, 3.8) / wide);
        double[] foot = descend(site, random, x, ground, z, way, hx, hz, 39.0, 2.3);
        // Al final de cada galería el techo se levanta: ahí se junta el gas, que pesa menos que el aire.
        arms(site, random, roof, hx, 38.7, hz, Math.atan2(foot[1] - hz, foot[0] - hx), 3 + random.nextInt(4), 13.0, 25.0, 2.3, 4.2, 3.6, 1.3);
        return site.nodes.size() < 2 ? null : site;
    }

    static CaveSite embers(int x, int ground, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = 55;
        double far = ground - deep + between(random, 9.0, 16.0);
        double hx = x + Math.cos(way) * far;
        double hz = z + Math.sin(way) * far;
        CaveSite site = new CaveSite(CaveSite.Kind.EMBERS, new BlockPos(x, ground, z), BlockPos.containing(hx, deep, hz), seed);
        double wide = between(random, 5.6, 9.5);
        site.add(hx, deep, hz, hx, deep, hz, wide, between(random, 3.4, 4.2) / wide);
        double[] foot = descend(site, random, x, ground, z, way, hx, hz, deep, 2.5);
        arms(site, random, roof, hx, deep - 0.3, hz, Math.atan2(foot[1] - hz, foot[0] - hx), 2 + random.nextInt(4), 13.0, 27.0, 2.4, 5.0, 3.4, 0.9);
        return site.nodes.size() < 2 ? null : site;
    }

    // ---- La caliza

    static CaveSite limestone(int x, int shore, RandomSource random, long seed) {
        double hall = x + between(random, -1.0, 5.0);
        CaveSite site = new CaveSite(CaveSite.Kind.LIMESTONE, new BlockPos(x, 62, shore), BlockPos.containing(hall, 62, shore + 52), seed);
        double bend = (random.nextBoolean() ? 1.0 : -1.0) * between(random, 2.0, 11.0);
        // La boca: un arco ancho, con la mitad de abajo tapada por el agua.
        double arch = between(random, 3.8, 5.2);
        site.add(x, 62.2, shore - 7, x, 62.0, shore + 2, arch, 1.0);
        site.add(x, 61.5, shore + 1, x, 61.5, shore + 9, arch * 0.72, 1.0);
        double first = between(random, 6.8, 10.5);
        double slip = between(random, -3.0, 3.0);
        site.add(x + slip, 60.0, shore + 14, x + slip, 60.0, shore + 17, first, 6.4 / first);
        // El sifón: el único paso va por abajo del agua. Unos son hondos y otros apenas un codo.
        double sump = between(random, 48.5, 52.5);
        double mid = shore + between(random, 26.0, 32.0);
        site.add(x + slip, 56.0, shore + 19, x + bend, sump, mid, 2.7, 1.0);
        double late = x + bend * between(random, 0.2, 0.9);
        site.add(x + bend, sump, mid, late, 52.5, shore + 40, 2.6, 1.0);
        site.add(late, 52.5, shore + 40, hall, 58.0, shore + 46, 3.0, 1.0);
        double second = between(random, 8.8, 11.3);
        site.add(hall, 61.5, shore + 50.5, hall, 61.5, shore + 55, second, 7.6 / second);
        // Cámaras inundadas a los costados del sifón, para el que se anima a bucear.
        int pockets = random.nextInt(4);
        for (int i = 0; i < pockets; i++) {
            double from = i % 2 == 0 ? x + bend : late;
            double at = i % 2 == 0 ? mid : shore + 39.0;
            double side = i < 2 ? 1.0 : -1.0;
            double far = between(random, 8.0, 13.0) * side;
            double level = between(random, 49.0, 51.5);
            site.add(from, level, at, from + far, level, at + 2.0, 2.0, 1.0);
            site.add(from + far, level, at + 2.0, from + far, level, at + 2.0, between(random, 3.4, 5.4), 0.7);
        }
        return site;
    }

    // ---- La mina

    static CaveSite mine(int x, int ground, int z, double way, RandomSource random, Roof roof, long seed) {
        double dx = Math.cos(way);
        double dz = Math.sin(way);
        double side = random.nextBoolean() ? 1.0 : -1.0;
        double sx = -dz * side;
        double sz = dx * side;
        double door = between(random, 11.0, 18.0);
        double kink = between(random, -3.0, 3.0);
        double upper = between(random, 8.6, 12.0);
        double hall = door + upper * 0.85;
        double depth = between(random, 11.5, 15.0);
        double lower = between(random, 8.5, 13.0);
        double hole = hall + between(random, -1.0, 3.0);
        double wide = between(random, 4.6, 6.8);
        double under = hole + between(random, 1.0, lower * 0.6);
        double aside = between(random, -3.0, 4.0);
        CaveSite site = new CaveSite(CaveSite.Kind.MINE, new BlockPos(x, ground, z), BlockPos.containing(x + dx * under + sx * aside, ground - depth, z + dz * under + sz * aside), seed);
        double hx = x + dx * hall;
        double hz = z + dz * hall;
        if (!roof.covers(hx, hz, ground + 7.0) || !roof.covers(x + dx * (hall + upper), z + dz * (hall + upper), ground + 4.0)) {
            return null;
        }
        // La galería de entrada, apenas torcida.
        double jx = x + dx * door * 0.5 + sx * kink;
        double jz = z + dz * door * 0.5 + sz * kink;
        site.add(x - dx * 6.0, ground + 1.8, z - dz * 6.0, jx, ground + 1.2, jz, 3.0, 1.0);
        site.add(jx, ground + 1.2, jz, x + dx * (door + 1.0), ground + 0.6, z + dz * (door + 1.0), 3.0, 1.0);
        // La primera sala, con el pozo de un lado.
        site.add(hx, ground + 1.0, hz, hx, ground + 1.0, hz, upper, 5.04 / upper);
        site.pitWide = wide;
        site.pitHole = between(random, 1.6, Math.min(3.2, wide - 2.2));
        site.pit = BlockPos.containing(x + dx * hole + sx * 3.5, ground - 4, z + dz * hole + sz * 3.5);
        // La sala honda, la de la antracita, con galerías que siguen la veta.
        double bx = site.heart.getX() + 0.5;
        double bz = site.heart.getZ() + 0.5;
        site.add(bx, ground - depth, bz, bx, ground - depth, bz, lower, 5.7 / lower);
        // La bajada segura: sale del otro lado de la sala, da la vuelta y entra por el costado.
        double out = between(random, 11.5, 15.0);
        double run = between(random, 9.0, 15.0);
        double[][] path = {{-3.0, 0.0}, {door * 0.5, kink}, {door + 1.0, 0.0}, {hall - 1.0, -6.0}, {hall + 4.0, -out}, {hall + 4.0 + run, -out - between(random, -1.5, 2.0)}, {under, aside - 2.0}};
        double[] feet = {-1.0, -1.5, -2.0, -4.0, 0.0, 0.0, -depth - 4.6};
        double[] legs = new double[path.length];
        for (int i = 1; i < path.length; i++) {
            legs[i] = Math.hypot(path[i][0] - path[i - 1][0], path[i][1] - path[i - 1][1]);
        }
        double all = legs[4] + legs[5] + legs[6];
        feet[4] = feet[3] + (feet[6] - feet[3]) * legs[4] / all;
        feet[5] = feet[3] + (feet[6] - feet[3]) * (legs[4] + legs[5]) / all;
        for (int i = 1; i < path.length; i++) {
            double ax = x + dx * path[i - 1][0] + sx * path[i - 1][1];
            double az = z + dz * path[i - 1][0] + sz * path[i - 1][1];
            double ex = x + dx * path[i][0] + sx * path[i][1];
            double ez = z + dz * path[i][0] + sz * path[i][1];
            if (i > 3) {
                site.add(ax, ground + feet[i - 1] + 2.0, az, ex, ground + feet[i] + 2.0, ez, 2.5, 1.0);
            }
            site.walk(ax, ground + feet[i - 1], az, ex, ground + feet[i], ez);
        }
        arms(site, random, roof, bx, ground - depth - 1.0, bz, Math.atan2(-sz, -sx), 1 + random.nextInt(5), 12.0, 24.0, 2.3, 4.2, 3.5, 0.8);
        // A veces, una cámara más arriba, del lado del pozo.
        double rx = hx + sx * (upper + 4.0);
        double rz = hz + sz * (upper + 4.0);
        if (random.nextInt(5) < 2 && fits(site, rx, rz, 8.0) && roof.covers(rx, rz, ground + 6.0)) {
            double extra = between(random, 5.0, 7.5);
            site.add(rx, ground, rz, rx, ground, rz, extra, 4.0 / extra);
        }
        return site;
    }

    // ---- Las cavernas grandes

    static CaveSite lake(int x, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = 13 + random.nextInt(3);
        CaveSite site = new CaveSite(CaveSite.Kind.LAKE, new BlockPos(x, deep, z), new BlockPos(x, deep, z), seed);
        double tall = between(random, 9.5, 12.0);
        List<Room> rooms = new ArrayList<>(List.of(room(site, random, x, deep, z, between(random, 16.0, 25.0), tall)));
        grow(site, random, roof, rooms, 1 + random.nextInt(4), deep, 10.0, 19.0, tall);
        // Desde una sola isla grande hasta un reguero de islotes.
        int islands = 2 + random.nextInt(6);
        for (int island = 0; island < islands; island++) {
            Room room = island == 0 ? rooms.get(0) : rooms.get(random.nextInt(rooms.size()));
            double turn = random.nextDouble() * Math.PI * 2.0;
            double far = island == 0 ? between(random, 0.0, 5.0) : room.radius * between(random, 0.25, 0.8);
            site.nodes.add(BlockPos.containing(room.x + Math.cos(turn) * far, CaveSite.LAKE_LEVEL + 1.0 + random.nextInt(4), room.z + Math.sin(turn) * far));
            site.sizes.add(islands < 4 ? between(random, 3.0, 6.5) : between(random, 0.8, 3.4));
        }
        return site;
    }

    static CaveSite columns(int x, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = 15;
        CaveSite site = new CaveSite(CaveSite.Kind.COLUMNS, new BlockPos(x, deep, z), new BlockPos(x, deep, z), seed);
        double tall = between(random, 10.0, 13.0);
        List<Room> rooms = new ArrayList<>(List.of(room(site, random, x, deep, z, between(random, 15.0, 25.0), tall)));
        grow(site, random, roof, rooms, 1 + random.nextInt(4), deep, 9.0, 18.0, tall);
        // Tres maneras: un bosque de fustes finos, pocos pilares enormes, o de todo un poco.
        switch (random.nextInt(3)) {
            case 0 -> site.pillars(between(random, 0.45, 0.6), 0.4, 1.0, between(random, 0.018, 0.03));
            case 1 -> site.pillars(between(random, 0.14, 0.22), 2.4, 2.4, 0.006);
            default -> site.pillars(between(random, 0.28, 0.42), 0.7, 1.7, 0.012);
        }
        return site;
    }

    static CaveSite petrified(int x, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = -30;
        CaveSite site = new CaveSite(CaveSite.Kind.PETRIFIED, new BlockPos(x, deep, z), new BlockPos(x, deep, z), seed);
        double tall = between(random, 10.5, 13.0);
        List<Room> rooms = new ArrayList<>(List.of(room(site, random, x, deep, z, between(random, 16.0, 24.0), tall)));
        grow(site, random, roof, rooms, random.nextInt(4), deep, 11.0, 17.0, tall);
        for (Room room : rooms.subList(1, rooms.size())) {
            site.halls.add(BlockPos.containing(room.x, deep, room.z));
        }
        // Las galerías salen de cualquiera de las salas.
        int arms = 2 + random.nextInt(4);
        for (int arm = 0; arm < arms || site.nodes.isEmpty() && arm < 40; arm++) {
            Room room = rooms.get(random.nextInt(rooms.size()));
            double turn = random.nextDouble() * Math.PI * 2.0;
            double from = room.radius * 0.6;
            double[] tip = wind(site, random, roof, room.x + Math.cos(turn) * from, deep - 4.5, room.z + Math.sin(turn) * from, turn, between(random, 16.0, 34.0), 4.8, 0.95);
            if (tip != null && tip[3] > 11.0) {
                tip(site, random, tip, deep - 4.0, 8.5, 6.5);
            }
        }
        return site.nodes.isEmpty() ? null : site;
    }

    static CaveSite skylight(int x, int ground, int z, double way, RandomSource random, Roof roof, long seed) {
        int deep = ground - 17 - random.nextInt(4);
        double wide = between(random, 17.0, 24.0);
        double off = between(random, 0.0, 8.0);
        double turn = random.nextDouble() * Math.PI * 2.0;
        double cx = x + Math.cos(turn) * off;
        double cz = z + Math.sin(turn) * off;
        CaveSite site = new CaveSite(CaveSite.Kind.SKYLIGHT, BlockPos.containing(x + Math.cos(way) * 13.0, ground, z + Math.sin(way) * 13.0), new BlockPos(x, deep, z), seed);
        double tall = Math.min(14.0, ground - 4.5 - deep);
        if (!roof.covers(cx, cz, ground - 4.0)) {
            return null;
        }
        site.add(cx, deep, cz, cx, deep, cz, wide, tall / wide);
        List<Room> rooms = new ArrayList<>(List.of(new Room(cx, cz, wide)));
        grow(site, random, roof, rooms, random.nextInt(3), deep - 3.0, 8.0, 14.0, 9.0);
        // El agujero: redondo o alargado.
        double hole = between(random, 5.5, 9.0);
        double slit = random.nextInt(3) == 0 ? between(random, 3.0, 6.0) : 0.0;
        double cut = random.nextDouble() * Math.PI;
        for (int end = -1; end <= 1; end += 2) {
            double ex = x + Math.cos(cut) * slit * end;
            double ez = z + Math.sin(cut) * slit * end;
            site.add(ex, ground - 9, ez, ex, ground + 4, ez, hole, 1.0);
        }
        // La rampa da la vuelta por la pared, para un lado o para el otro, y termina en la loma del medio.
        double spin = random.nextBoolean() ? 1.0 : -1.0;
        double steep = between(random, 0.42, 0.56);
        double[] last = null;
        double bottom = deep - ground - tall + 3.0;
        int steps = 8;
        for (int i = 0; i <= steps + 1; i++) {
            double angle = way + spin * Math.min(i, steps) * steep;
            double far = i > steps ? 4.0 : Math.min(17.0, 13.0 + i * 0.8);
            double[] at = {x + Math.cos(angle) * far, ground + (i > steps ? deep - 6.0 - ground : Math.max(bottom, -i * 3.7)), z + Math.sin(angle) * far};
            if (last != null) {
                site.walk(last[0], last[1], last[2], at[0], at[1], at[2]);
            }
            last = at;
        }
        return site;
    }

    private CaveShapes() {
    }
}
