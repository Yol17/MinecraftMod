package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * El árbol de los rayos, donde vive la Meganeura: un gigante muerto y hueco que un rayo abrió en dos, de arriba abajo. Desde la llegada se lo ve de
 * frente, con el tajo en el medio. Por adentro del tajo se camina, y ahí es el centro del campo; por las ramas rotas se sube con el gancho.
 */
public final class StormTree extends TitanField {
    /** Hasta dónde se pelea. */
    public static final int RADIUS = 40;
    /** Lo que mide cada mitad. */
    public static final int TALL = 84;
    private static final int SHORT = 53;
    private static final double FLAT = 16.0;
    private static final double OPEN = 44.0;
    private static final double END = 62.0;
    private static final double TRAIL = 104.0;

    /** Una plataforma: el lugar donde se queda parado, y si la Meganeura entra a posarse. */
    public record Deck(BlockPos feet, boolean perch) {
    }

    private final List<Deck> decks = new ArrayList<>();
    private final List<BlockPos> hooks = new ArrayList<>();
    private final List<BlockPos> tips = new ArrayList<>();
    private final List<BlockPos> mats = new ArrayList<>();
    private final List<BlockPos> hollows = new ArrayList<>();
    /** Hacia el frente, y hacia el costado de la mitad alta. */
    private final double ux;
    private final double uz;

    StormTree(TitanSites.Spot spot) {
        super(spot, 18.0, TRAIL);
        ux = Math.cos(ways[0]);
        uz = Math.sin(ways[0]);
    }

    @Override
    public double end() {
        return END;
    }

    @Override
    int depth() {
        return 16;
    }

    public List<Deck> decks() {
        ready();
        return decks;
    }

    /** Los bloques donde se clava el gancho: son los tocones que salen de cada plataforma. */
    public List<BlockPos> hooks() {
        ready();
        return hooks;
    }

    /** El lugar vacío justo arriba de cada punta: ahí cae el rayo. La primera es la más alta. */
    public List<BlockPos> tips() {
        ready();
        return tips;
    }

    /** El medio de cada colchón de ramas. */
    public List<BlockPos> mats() {
        ready();
        return mats;
    }

    /** El piso de cada hueco del tronco. Ahí no llegan los rayos de la Meganeura. */
    public List<BlockPos> hollows() {
        ready();
        return hollows;
    }

    /** Si ese bloque es de un hueco: el aire de adentro y el nudo que lo rodea. */
    private boolean isHollow(BlockPos pos) {
        return hollows.stream().anyMatch(hollow -> hollow.distSqr(pos) < 30.0);
    }

    /** Agrega los huecos a un árbol que se generó cuando todavía no los tenía. No toca lo que haya puesto un jugador. */
    static void hollowOut(ServerLevel level, BlockPos center) {
        for (TitanField field : TitanSites.fields(level)) {
            if (field instanceof StormTree tree && field.center.equals(center)) {
                tree.ready();
                for (BlockPos hollow : tree.hollows) {
                    for (BlockPos pos : BlockPos.betweenClosed(hollow.offset(-5, -2, -5), hollow.offset(5, 6, 5))) {
                        BlockState now = level.getBlockState(pos);
                        boolean ours = now.isAir() || now.is(net.minecraft.tags.BlockTags.LOGS) || now.is(ModBlocks.COAL_EMBERS.get());
                        if (ours && tree.isHollow(pos)) {
                            BlockState wanted = tree.at(pos);
                            if (!wanted.isAir() || !now.isAir()) {
                                level.setBlock(pos, wanted, 2 | 16);
                            }
                        }
                    }
                }
                TitanArena.at(TitanKind.MEGANEURA, center, RADIUS).with(TitanArena.HOLLOW, tree.hollows).register(level);
            }
        }
    }

    @Override
    public List<BlockPos> smokes() {
        return tips();
    }

    /** El rastro no es de patas: es la marca de los rayos en el suelo, en zigzag. */
    @Override
    boolean isPrint(double along, double side) {
        double zigzag = Math.abs(Mth.positiveModulo(along, 11.0) - 5.5) - 2.75;
        return Math.abs(side - zigzag) < 0.95;
    }

    @Override
    BlockState mark(double along, double side, double roll) {
        return isPrint(along, side) ? Blocks.SMOOTH_BASALT.defaultBlockState() : Math.abs(side) < 3.8 && roll < 0.6 ? ModBlocks.ASH.get().defaultBlockState() : null;
    }

    // --- el árbol ---

    private Vec3 at(double front, double side, double y) {
        return new Vec3(center.getX() + ux * front - uz * side, center.getY() + y, center.getZ() + uz * front + ux * side);
    }

    private static BlockPos pos(Vec3 at) {
        return new BlockPos((int) Math.round(at.x), (int) Math.round(at.y), (int) Math.round(at.z));
    }

    private double height(int half) {
        return half > 0 ? TALL : SHORT;
    }

    /** El medio de cada mitad a esa altura. Se van abriendo hacia arriba. */
    private Vec3 core(int half, double y) {
        double up = Math.max(0.0, y);
        double out = 8.8 + (half > 0 ? 5.5 : 7.0) * Math.pow(up / height(half), 1.6);
        return at(Math.sin(up / 12.0 + shift + half) * 1.5 * Math.min(1.0, up / 20.0), out * half, y);
    }

    private double thick(int half, double y) {
        return half > 0 ? Mth.lerp(Math.max(0.0, y) / TALL, 4.5, 1.5) : Mth.lerp(Math.max(0.0, y) / SHORT, 4.1, 2.4);
    }

    private BlockState wood(BlockPos pos, Direction.Axis axis) {
        double patch = Dunes.noise((pos.getX() + pos.getZ()) / 4.0 + shift, pos.getY() / 9.0);
        boolean burnt = pos.getY() < center.getY() + 3 || patch > 0.42 || roll(pos.getX(), pos.getY() / 2, pos.getZ(), 2) < 0.06;
        return (burnt ? ModBlocks.CHARRED_LOG : ModBlocks.LEPIDODENDRON_LOG).get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private void wood(Vec3 at, Direction.Axis axis) {
        BlockPos pos = pos(at);
        put(pos, wood(pos, axis));
    }

    @Override
    void grow() {
        for (int half = -1; half <= 1; half += 2) {
            shell(half);
            pole(half);
        }
        roots();
        // De abajo a arriba, saltando de una mitad a la otra y del frente al fondo: siempre hay una a tiro de gancho.
        deck(1, 11, 1, 3.6, false);
        deck(-1, 19, 1, 3.8, false);
        deck(1, 28, -1, 4.4, true);
        deck(-1, 37, -1, 4.4, true);
        deck(1, 46, 1, 4.4, true);
        crown();
        deck(1, 57, -1, 4.2, true);
        deck(1, 67, 1, 3.6, true);
        // Ramas peladas que terminan en punta.
        spike(1, 61, 6.0, 24.0, 76);
        spike(1, 38, -9.0, 27.0, 53);
        spike(-1, 29, 4.0, -26.0, 44);
        spike(-1, 41, -11.0, -21.0, 58);
        // En cada plataforma, donde la rama sale del tronco, un nudo hueco: entra uno parado.
        for (int[] at : new int[][] {{1, 11, 1}, {-1, 19, 1}, {1, 28, -1}, {-1, 37, -1}, {1, 46, 1}, {1, 57, -1}, {1, 67, 1}}) {
            hollow(at[0], at[1], at[2]);
        }
        den(1);
        den(-1);
        double[] turns = {25, -25, 64, -64, 155, -155, 116, -116};
        for (int i = 0; i < turns.length; i++) {
            mat(Math.toRadians(turns[i]), 17.5 + i % 3, 7 + i % 3);
        }
        fallen();
        pockets();
    }

    /** Los huecos cerrados entre las raíces se rellenan: ahí se podía caer y no salir. */
    private void pockets() {
        int size = 34;
        int wide = size * 2 + 1;
        int[] tall = new int[wide * wide];
        for (int i = 0; i < tall.length; i++) {
            while (tall[i] < 9 && isBuilt(center.offset(i % wide - size, tall[i], i / wide - size))) {
                tall[i]++;
            }
        }
        boolean[] seen = new boolean[tall.length];
        ArrayDeque<Integer> next = new ArrayDeque<>(List.of(size * wide + size));
        seen[size * wide + size] = true;
        while (!next.isEmpty()) {
            int at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int x = at % wide + side.getStepX();
                int z = at / wide + side.getStepZ();
                int to = z * wide + x;
                if (x >= 0 && z >= 0 && x < wide && z < wide && !seen[to] && Math.abs(tall[to] - tall[at]) <= 1) {
                    seen[to] = true;
                    next.add(to);
                }
            }
        }
        for (int i = 0; i < tall.length; i++) {
            // Un lugar bajo al que no se llega caminando, tampoco se deja caminando.
            for (int y = tall[i]; !seen[i] && y < 4; y++) {
                BlockPos pos = center.offset(i % wide - size, y, i / wide - size);
                put(pos, wood(pos, Direction.Axis.Y));
            }
        }
    }

    /** La base: un tronco hueco del que quedaron dos medias paredes, astilladas arriba. */
    private void shell(int half) {
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double far = Math.hypot(dx, dz);
                double front = dx * ux + dz * uz;
                double side = (-dx * uz + dz * ux) * half;
                if (side <= 0.0 || far < 7.2 || far > 14.5) {
                    continue;
                }
                // Cuánto se aparta del medio de la mitad.
                double turn = Math.toDegrees(Math.atan2(Math.abs(front), side));
                double jag = Dunes.noise(turn / 9.0 + shift, front > 0.0 ? 5.0 : 25.0) * 6.0;
                double top = (74.0 - turn) * 0.48 + jag;
                for (int y = -2; y < Math.min(top, 27.0); y++) {
                    if (far < 12.6 - Math.max(0, y) * 0.1 + Math.max(0, 3 - y) * 0.5) {
                        BlockPos pos = center.offset(dx, y, dz);
                        put(pos, wood(pos, Direction.Axis.Y));
                    }
                }
            }
        }
    }

    /** Cada mitad, hasta la punta, con la quemadura del rayo que baja dando vueltas. */
    private void pole(int half) {
        int tall = (int) height(half);
        for (int y = -2; y < tall; y++) {
            Vec3 core = core(half, y);
            BlockPos middle = pos(core);
            double thick = thick(half, y);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double far = Math.hypot(dx, dz);
                    if (far >= thick) {
                        continue;
                    }
                    double angle = Math.atan2(dz, dx);
                    double left = tall - y;
                    if (half > 0 && left < 9.0 * (0.5 + 0.5 * Math.sin(angle + shift)) * far / thick) {
                        continue;
                    }
                    BlockPos pos = middle.offset(dx, 0, dz);
                    double turn = Math.abs(Mth.wrapDegrees(Math.toDegrees(angle) - y * 6.0 - shift * 57.0));
                    boolean outer = far > thick - 1.3;
                    BlockState state = wood(pos, Direction.Axis.Y);
                    if (outer && turn < 34.0) {
                        state = (turn < 16.0 && y > 5 && y < tall - 3 ? ModBlocks.COAL_EMBERS : ModBlocks.CHARRED_LOG).get().defaultBlockState();
                    }
                    put(pos, state);
                }
            }
        }
        if (half > 0) {
            tips.add(top(middleOf(half, tall)));
        }
    }

    private BlockPos middleOf(int half, double y) {
        return pos(core(half, y));
    }

    /** El lugar libre de arriba de todo en esa columna, empezando cerca de ahí. */
    private BlockPos top(BlockPos from) {
        BlockPos pos = from.above(12);
        while (pos.getY() > center.getY() && !isBuilt(pos.below())) {
            pos = pos.below();
        }
        return pos;
    }

    private void roots() {
        for (int i = 0; i < 12; i++) {
            double angle = ways[0] + Math.toRadians(15.0 + i * 30.0) + (roll(i, 0, 0, 11) - 0.5) * 0.12;
            for (double far = 11.0; far < 27.0; far += 0.5) {
                double left = 1.0 - (far - 11.0) / 16.0;
                double bend = angle + Math.sin(far / 5.0 + i) * 0.05;
                double x = center.getX() + Math.cos(bend) * far;
                double z = center.getZ() + Math.sin(bend) * far;
                // Por los caminos se entra derecho.
                if (trail(x, z) < 4.0 || far < 18.0 && Math.abs(-Math.cos(bend) * uz * far + Math.sin(bend) * ux * far) < 4.0) {
                    continue;
                }
                double wide = 0.6 + left * 1.2;
                for (double across = -wide; across <= wide; across += 0.5) {
                    double tall = left * 4.2 - Math.abs(across) * 0.9;
                    for (int y = -2; y < Math.max(1.0, tall); y++) {
                        BlockPos pos = new BlockPos((int) Math.round(x - Math.sin(bend) * across), center.getY() + y, (int) Math.round(z + Math.cos(bend) * across));
                        put(pos, wood(pos, Math.abs(Math.cos(bend)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
                    }
                }
            }
        }
    }

    private void limb(Vec3 from, Vec3 to, double thick, double thin) {
        Vec3 way = to.subtract(from);
        double long_ = way.length();
        Direction.Axis axis = Math.abs(way.y) > Math.max(Math.abs(way.x), Math.abs(way.z)) ? Direction.Axis.Y : Math.abs(way.x) > Math.abs(way.z) ? Direction.Axis.X : Direction.Axis.Z;
        int steps = (int) Math.ceil(long_ * 2.0);
        for (int step = 0; step <= steps; step++) {
            Vec3 here = from.add(way.scale(step / (double) steps));
            double wide = Mth.lerp(step / (double) steps, thick, thin);
            int reach = (int) Math.ceil(wide);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dy = -reach; dy <= reach; dy++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= wide * wide) {
                            BlockPos pos = pos(here).offset(dx, dy, dz);
                            if (!isBuilt(pos)) {
                                put(pos, wood(pos, axis));
                            }
                        }
                    }
                }
            }
        }
    }

    /** Lo que quedó de una rama enorme: un piso plano, con dos tocones en el borde para clavar el gancho. */
    private void deck(int half, int y, int face, double wide, boolean perch) {
        Vec3 core = core(half, y);
        Vec3 middle = at(face * 11.0, half * (8.0 + y * 0.03), y);
        limb(core.add(0.0, -5.0, 0.0), middle.add(0.0, -1.0, 0.0), 1.9, 1.2);
        floor(pos(middle), wide, perch);
    }

    /** Un nudo del tronco, abierto hacia la plataforma y a su misma altura. */
    private void hollow(int half, int y, int face) {
        Vec3 core = core(half, y);
        Vec3 deck = at(face * 11.0, half * (8.0 + y * 0.03), y);
        Vec3 way = deck.subtract(core).multiply(1.0, 0.0, 1.0);
        double far = way.length();
        way = way.normalize();
        // Pegado al borde de la plataforma, del lado del tronco.
        Vec3 heart = core.add(way.scale(Math.max(thick(half, y) * 0.5, far - 7.2)));
        cave(pos(heart), way, 3.7);
        // El umbral: de la boca del nudo hasta la plataforma se camina derecho.
        for (double step = 1.0; step < far - (Math.max(thick(half, y) * 0.5, far - 7.2)) - 2.0; step += 0.5) {
            for (double side = -1.0; side <= 1.0; side += 0.5) {
                BlockPos floor = pos(heart.add(way.scale(step)).add(-way.z * side, 0.0, way.x * side));
                if (!isBuilt(floor)) {
                    put(floor, wood(floor, Direction.Axis.Y));
                }
                for (int up = 1; up <= 3; up++) {
                    remove(floor.above(up));
                }
            }
        }
    }

    /** Uno en la base de cada mitad, que da al tajo. */
    private void den(int half) {
        cave(pos(at(0.0, half * 10.6, -1.0)), at(0.0, -half, 0.0).subtract(at(0.0, 0.0, 0.0)), 4.2);
        Vec3 heart = at(0.0, half * 10.6, -1.0);
        for (double out = 1.0; out < 7.5; out += 0.5) {
            for (double side = -1.0; side <= 1.0; side += 0.5) {
                BlockPos floor = pos(heart.add(at(side, -half * out, 0.0).subtract(at(0.0, 0.0, 0.0))));
                for (int up = 1; up <= 3; up++) {
                    remove(floor.above(up));
                }
            }
        }
    }

    /** Una bola de madera con lugar adentro para dos, techo, y la boca para un solo lado. "floor" es el bloque del piso. */
    private void cave(BlockPos floor, Vec3 way, double wide) {
        int reach = (int) Math.ceil(wide) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                for (int dy = -2; dy <= 5; dy++) {
                    BlockPos pos = floor.offset(dx, dy, dz);
                    double along = dx * way.x + dz * way.z;
                    double across = Math.abs(-dx * way.z + dz * way.x);
                    double ball = Math.sqrt(dx * dx + dz * dz + Math.pow((dy - 1.6) * 1.05, 2.0)) + Dunes.noise(pos.getX() / 2.0 + shift, pos.getZ() / 2.0 + pos.getY()) * 0.35;
                    boolean room = dy >= 1 && dy <= 3 && (Math.hypot(dx, dz) < 1.75 || along > 0.0 && across < 1.1 && along < wide + 1.0);
                    if (room) {
                        remove(pos);
                    } else if (ball < wide && along < wide - 0.9) {
                        put(pos, wood(pos, Direction.Axis.Y));
                    }
                }
            }
        }
        hollows.add(floor.above());
    }

    private void floor(BlockPos middle, double wide, boolean perch) {
        int reach = (int) Math.ceil(wide) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.hypot(dx, dz) + Dunes.noise((middle.getX() + dx) / 2.0, (middle.getZ() + dz) / 2.0 + shift) * 0.6;
                BlockPos pos = middle.offset(dx, 0, dz);
                if (far < wide) {
                    put(pos, wood(pos, Math.abs(ux) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
                    for (int up = 1; up <= 6; up++) {
                        remove(pos.above(up));
                    }
                }
                if (far < wide - 1.8) {
                    put(pos.below(), wood(pos.below(), Direction.Axis.Y));
                }
            }
        }
        // Uno mira al medio del árbol y el otro para afuera: se ven desde abajo y desde enfrente.
        Vec3 in = new Vec3(center.getX() - middle.getX(), 0.0, center.getZ() - middle.getZ()).normalize();
        for (int side = -1; side <= 1; side += 2) {
            BlockPos foot = middle.offset((int) Math.round(in.x * side * (wide + 0.25)), 0, (int) Math.round(in.z * side * (wide + 0.25)));
            for (int up = -1; up <= 3; up++) {
                put(foot.above(up), ModBlocks.CHARRED_LOG.get().defaultBlockState());
            }
            hooks.add(foot.above(3));
            hooks.add(foot.below());
        }
        decks.add(new Deck(middle.above(), perch));
    }

    /** Donde se quebró la mitad baja: una meseta, con una astilla más alta a un costado. */
    private void crown() {
        BlockPos middle = middleOf(-1, SHORT);
        floor(middle, 4.8, true);
        Vec3 base = core(-1, SHORT - 4).add(at(0.0, -5.7, 0.0).subtract(at(0.0, 0.0, 0.0)));
        limb(base, base.add(at(0.0, -2.0, 0.0).subtract(at(0.0, 0.0, 0.0))).add(0.0, 13.0, 0.0), 1.4, 0.6);
        tips.add(top(pos(base.add(at(0.0, -2.0, 0.0).subtract(at(0.0, 0.0, 0.0))).add(0.0, 13.0, 0.0))));
    }

    /** Una rama que sale para afuera y se endereza hacia el cielo. */
    private void spike(int half, int from, double front, double side, int to) {
        Vec3 elbow = at(front * 0.8, side * 0.85, Mth.lerp(0.45, from, to));
        Vec3 end = at(front, side, to);
        limb(core(half, from), elbow, 1.6, 1.1);
        limb(elbow, end, 1.1, 0.5);
        for (int i = 0; i < 3; i++) {
            Vec3 start = elbow.lerp(end, 0.1 + i * 0.25);
            limb(start, start.add(at((i % 2 == 0 ? 5.0 : -6.0), Math.signum(side) * (i - 1) * 3.0, 0.0).subtract(at(0.0, 0.0, 0.0))).add(0.0, 2.0 + i, 0.0), 0.6, 0.4);
        }
        tips.add(top(pos(end)));
    }

    /** Un colchón de ramas enredadas, donde se cae sin matarse. */
    private void mat(double turn, double far, int y) {
        Vec3 middle = at(Math.cos(turn) * far, Math.sin(turn) * far, y);
        int half = Math.sin(turn) > 0.0 ? 1 : -1;
        limb(core(half, y - 2), middle.add(0.0, -1.0, 0.0), 1.4, 0.7);
        BlockPos at = pos(middle);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double out = Math.hypot(dx, dz) + Dunes.noise((at.getX() + dx) / 2.5 + shift, (at.getZ() + dz) / 2.5) * 1.3;
                // Los bordes cuelgan un poco.
                BlockPos pos = at.offset(dx, out > 4.3 ? -1 : 0, dz);
                if (out < 5.4 && !isBuilt(pos)) {
                    put(pos, ModBlocks.DEAD_BOUGHS.get().defaultBlockState());
                }
            }
        }
        put(at, ModBlocks.DEAD_BOUGHS.get().defaultBlockState());
        mats.add(at);
    }

    /** Pedazos enormes que se vinieron abajo: sirven para cubrirse del viento. */
    private void fallen() {
        for (int i = 0; i < 4; i++) {
            double angle = ways[0] + Math.toRadians(40.0 + i * 88.0);
            double far = 30.0 + i % 2 * 4.0;
            double turn = angle + 1.1 + i * 0.7;
            Vec3 middle = new Vec3(center.getX() + Math.cos(angle) * far, center.getY() + 0.5, center.getZ() + Math.sin(angle) * far);
            Vec3 half = new Vec3(Math.cos(turn) * 5.5, 0.0, Math.sin(turn) * 5.5);
            boolean lane = trail(middle.x, middle.z) < 9.0 || trail(middle.x + half.x, middle.z + half.z) < 5.0 || trail(middle.x - half.x, middle.z - half.z) < 5.0;
            if (!lane) {
                limb(middle.subtract(half), middle.add(half), 1.9, 1.5);
            }
        }
    }

    // --- el suelo ---

    int feet(int x, int z, int natural) {
        double far = far(x, z);
        if (far < FLAT) {
            return center.getY();
        }
        double wave = Dunes.noise(x / 15.0 + shift, z / 15.0) * 1.7 * smooth(FLAT, 28.0, far);
        if (far < OPEN) {
            return center.getY() + (int) Math.round(wave);
        }
        if (far < END) {
            return Math.max(natural < 63 && trail(x, z) > 3.0 ? 60 : 63, (int) Math.round(Mth.lerp(smooth(OPEN, END, far), center.getY() + wave, natural)));
        }
        return trail(x, z) < 2.8 && natural >= 54 ? Math.max(63, natural) : NONE;
    }

    /** Ceniza y tierra quemada, y las marcas que dejaron los rayos al correr por el suelo: salen del árbol y se van abriendo. */
    private BlockState skin(int x, int z) {
        double far = far(x, z);
        double angle = Math.atan2(z - center.getZ(), x - center.getX());
        double lane = far > 24.0 ? trail(x, z) : 99.0;
        for (int i = 0; far < 42.0 && i < 9; i++) {
            double path = i * Math.PI * 2.0 / 9.0 + shift + Dunes.noise(far / 5.0 + i * 40.0, shift) * 0.32;
            lane = Math.min(lane, Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - path))) * Mth.DEG_TO_RAD * far * 1.9);
            if (far > 20.0) {
                double fork = path + (far - 20.0) * 0.012 * (i % 2 == 0 ? 1.0 : -1.0) + Dunes.noise(far / 4.0 + i * 40.0 + 20.0, shift) * 0.1;
                lane = Math.min(lane, Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - fork))) * Mth.DEG_TO_RAD * far * 1.9);
            }
        }
        double roll = roll(x, 0, z, 1);
        if (lane < 1.1) {
            return Blocks.SMOOTH_BASALT.defaultBlockState();
        }
        double noise = Dunes.noise(x / 7.0 + shift, z / 7.0) + (roll - 0.5) * 0.12;
        return (noise > 0.3 ? ModBlocks.ASH.get() : noise > -0.3 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState();
    }

    @Override
    void dig(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int natural = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                int feet = feet(x, z, natural);
                if (feet == NONE) {
                    continue;
                }
                double far = far(x, z);
                for (int y = Math.max(feet, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)) + 1; y >= feet; y--) {
                    if (!level.isEmptyBlock(pos.set(x, y, z)) && (level.getFluidState(pos).isEmpty() || feet >= 63)) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                for (int y = feet - 1; y > Math.min(natural, feet) - 4 || far < OPEN && y > feet - 10; y--) {
                    pos.set(x, y, z);
                    if (y >= feet - 3 || !level.getBlockState(pos).isSolid() || !level.getFluidState(pos).isEmpty()) {
                        set(level, pos, y == feet - 1 ? skin(x, z) : Blocks.COARSE_DIRT.defaultBlockState());
                    }
                }
            }
        }
    }

    @Override
    void finish(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // También lo que un vecino dejó caer de este lado, o lo que cayó del lado de un vecino ya hecho.
        for (int x = startX - 10; x < startX + 26; x++) {
            for (int z = startZ - 10; z < startZ + 26; z++) {
                if (far(x, z) > OPEN - 2.0 && trail(x, z) > 2.8) {
                    continue;
                }
                int floor = far(x, z) < OPEN ? feet(x, z, 0) : level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int y = floor + 6; y >= floor; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.blocksMotion() && state.getFluidState().isEmpty()) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                boolean open = far(x, z) < OPEN;
                int feet = feet(x, z, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
                if (feet == NONE || !open && trail(x, z) > 2.8) {
                    continue;
                }
                for (int y = feet + (open ? 40 : 5); y >= feet; y--) {
                    if (!level.isEmptyBlock(pos.set(x, y, z))) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    }
                }
                set(level, pos.set(x, feet - 1, z), skin(x, z));
            }
        }
        build(level, startX, startZ);
        // Alrededor, los que también cayeron: ninguno le llega ni a la cuarta parte.
        for (int i = 0; i < 34; i++) {
            double angle = roll(i, 1, 0, 21) * Math.PI * 2.0;
            double far = 45.0 + roll(i, 2, 0, 22) * 20.0;
            BlockPos base = center.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
            if (isIn(base, startX, startZ) && trail(base.getX(), base.getZ()) > 5.0) {
                stump(level, base, 3 + (int) (roll(i, 3, 0, 23) * 12.0));
            }
        }
        TitanArena arena = TitanArena.at(TitanKind.MEGANEURA, center, RADIUS)
                .with(TitanArena.CLIMB, mine(hooks, startX, startZ))
                .with(TitanArena.TIP, mine(tips, startX, startZ))
                .with(TitanArena.PERCH, mine(decks.stream().filter(Deck::perch).map(Deck::feet).toList(), startX, startZ))
                .with(TitanArena.BRANCH, mine(mats, startX, startZ))
                .with(TitanArena.HOLLOW, mine(hollows, startX, startZ));
        if (arena.points().values().stream().anyMatch(points -> !points.isEmpty())) {
            arena.register(level);
        }
    }

    private static List<BlockPos> mine(List<BlockPos> all, int startX, int startZ) {
        return all.stream().filter(pos -> isIn(pos, startX, startZ)).toList();
    }

    private void stump(WorldGenLevel level, BlockPos at, int size) {
        BlockPos base = at.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ()));
        if (!level.getFluidState(base).isEmpty() || !level.getBlockState(base.below()).isSolid()) {
            return;
        }
        BlockState log = ModBlocks.CHARRED_LOG.get().defaultBlockState();
        for (int y = 0; y < size; y++) {
            set(level, base.above(y), log);
        }
        for (int i = 0; i < size / 5; i++) {
            Direction side = Direction.from2DDataValue(size + i * 3);
            for (int out = 1; out <= 1 + i % 2; out++) {
                set(level, base.above(size - 2 - i * 3).relative(side, out), log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
    }
}
