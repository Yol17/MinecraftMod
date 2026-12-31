package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.CoreRiftBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * El corazón de la base: una sala alta con dos balcones y una rampa en espiral alrededor del núcleo. Todas las salas salen de acá. El puente de
 * mando está en el primer balcón, atrás del núcleo y mirando a la ventana. Las cuentas van desde el núcleo; los ángulos, en grados: cero es la
 * ventana y 90 es el sur.
 */
public final class Lobby {
    private static final int BACK = -18;
    private static final int SIDE = 18;
    private static final int TOP = 26;
    static final double INNER = 15.5;
    private static final double OUTER = 17.0;
    /** Por dónde va la rampa. Afuera de ella están los balcones. */
    private static final double RAMP_IN = 8.5;
    private static final double RAMP_OUT = 11.5;
    /** A qué altura se camina en cada balcón. */
    public static final int FIRST = 7;
    public static final int SECOND = 13;
    /** El primer tramo llega al puente por un lado y el segundo sale por el otro. */
    private static final double START = 300.0;
    private static final double ARRIVE = 205.0;
    private static final double LEAVE = 155.0;
    private static final double END = 60.0;
    private static final int[] COLUMNS = {80, 114, 157, 203, 244, 288};
    /** Frente al puente, detrás del núcleo, y una a cada lado de la ventana. */
    private static final int[][] RIFTS = {{2, 5}, {2, -5}, {-5, 0}};

    private static BlockState nacre() {
        return ModBlocks.NACRE.get().defaultBlockState();
    }

    private static BlockState rib() {
        return ModBlocks.NACRE_RIB.get().defaultBlockState();
    }

    private static BlockState tile() {
        return ModBlocks.NACRE_FLOOR.get().defaultBlockState();
    }

    private static BlockState lamp() {
        return ModBlocks.NACRE_LAMP.get().defaultBlockState();
    }

    private static BlockState glass() {
        return ModBlocks.NACRE_GLASS.get().defaultBlockState();
    }

    private static BlockState rail() {
        return ModBlocks.SHELL_RAIL.get().defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static double degrees(double x, double z) {
        double angle = Math.toDegrees(Math.atan2(z, x));
        return angle < 0.0 ? angle + 360.0 : angle;
    }

    /** Paredes derechas hasta los nueve de alto; de ahí para arriba se cierran. */
    private static boolean within(double r, int y, double wide, double high) {
        double up = Math.max(0, y - 9) / high;
        return r * r / (wide * wide) + up * up < 1.0;
    }

    /** Qué va en ese lugar. Nulo donde no hay nada. */
    static BlockState shape(int x, int y, int z) {
        if (x > Interior.FRONT || y < -1 || y > TOP) {
            return null;
        }
        double r = Math.hypot(x, z);
        if (!within(r, y, OUTER, 16.0)) {
            return null;
        }
        double angle = degrees(x, z);
        boolean inside = within(r, y, INNER, 14.4);
        if (y == -1) {
            return floor(r, angle);
        }
        if (x == Interior.FRONT) {
            return inside ? window(y, z) : wall(x, y, z, r, angle);
        }
        return inside ? structure(x, y, z, r, angle) : wall(x, y, z, r, angle);
    }

    /** Madera pulida, con una espiral de nácar que sale del núcleo. */
    private static BlockState floor(double r, double angle) {
        if (r < 1.2) {
            return tile();
        }
        double turn = Math.log(r / 2.2) / 0.27 - Math.toRadians(angle);
        double off = Math.abs(turn - Math.round(turn / (Math.PI * 2.0)) * Math.PI * 2.0) * r * 0.26;
        return off < 0.55 && r > 3.6 ? nacre() : tile();
    }

    /** Las varillas se abren desde la puerta, como las estrías de una concha. */
    private static BlockState window(int y, int z) {
        int side = Math.abs(z);
        if (side == 0 && y <= 1) {
            return ModBlocks.SHELL_DOOR.get().defaultBlockState();
        }
        if (side <= 1 && y <= 2) {
            return rib();
        }
        double far = Math.hypot(z, y + 2.0);
        double angle = Math.toDegrees(Math.atan2(y + 2.0, side));
        // Cuatro nada más, y ninguna en el medio: desde el puente se tiene que ver para afuera.
        double off = Math.min(Math.abs(angle - 30.0), Math.abs(angle - 62.0));
        return Math.toRadians(off) * far < 0.45 ? rib() : glass();
    }

    private static BlockState wall(int x, int y, int z, double r, double angle) {
        if (y <= 3 && x <= 3) {
            for (Room room : Room.values()) {
                if (!room.isOpen()) {
                    continue;
                }
                double ahead = x * room.dx + z * room.dz;
                double aside = z * room.dx - x * room.dz;
                if (ahead > 0.0 && Math.abs(aside) < 2.6) {
                    // El arco tapiado: ahí va a haber una puerta.
                    return Math.abs(aside) < 1.6 && y <= 2 ? nacre() : rib();
                }
            }
        }
        if (y >= 20 && r < 5.0) {
            return glass();
        }
        // Las costillas giran al subir.
        double turn = (angle + y * 3.2) % 30.0;
        if (turn < 5.0) {
            return y == 4 || y == 10 || y == 16 ? lamp() : rib();
        }
        return (y == 2 || y == 8) && turn > 14.0 && turn < 19.0 ? ModBlocks.FOSSIL_WALL.get().defaultBlockState() : nacre();
    }

    // ---------- balcones, rampa y puente ----------

    private static boolean isDeck(int x, int z, double r, double angle) {
        return x <= -4 && (angle >= LEAVE && angle <= ARRIVE || r < RAMP_IN + 0.4 && Math.abs(z) <= 5);
    }

    private static boolean isBalcony(double r, double angle) {
        return r >= RAMP_OUT && angle >= END && angle <= START;
    }

    /** A qué altura se camina en la rampa, de a medio bloque; menos uno si ahí no hay. */
    private static double climb(int x, int z, double r, double angle) {
        if (r < RAMP_IN || r >= RAMP_OUT || isDeck(x, z, r, angle)) {
            return -1.0;
        }
        double height = angle > ARRIVE && angle <= START ? FIRST * (START - angle) / (START - ARRIVE)
                : angle >= END && angle < LEAVE ? FIRST + (SECOND - FIRST) * (LEAVE - angle) / (LEAVE - END) : -1.0;
        return height < 0.0 ? -1.0 : Math.round(height * 2.0) / 2.0;
    }

    private static BlockState structure(int x, int y, int z, double r, double angle) {
        if (y == 0) {
            for (int i = 0; i < RIFTS.length; i++) {
                if (x == RIFTS[i][0] && z == RIFTS[i][1]) {
                    return ModBlocks.CORE_RIFT.get().defaultBlockState().setValue(CoreRiftBlock.PLACE, i);
                }
            }
        }
        for (int column : COLUMNS) {
            if (x == (int) Math.round(Math.cos(Math.toRadians(column)) * 12.2) && z == (int) Math.round(Math.sin(Math.toRadians(column)) * 12.2) && y < SECOND) {
                return rib();
            }
        }
        double top = climb(x, z, r, angle);
        if (top > 0.0) {
            BlockState step = ramp(y, r, angle, top);
            if (step != null) {
                return step;
            }
        }
        boolean deck = isDeck(x, z, r, angle);
        boolean balcony = isBalcony(r, angle);
        if (y == FIRST - 1 && (deck || balcony) || y == SECOND - 1 && balcony) {
            return r >= 13.0 && r < 14.0 && angle % 30.0 < 5.0 || deck && !balcony && x == -8 && Math.abs(z) == 2 ? lamp() : balcony && !(deck && y < FIRST) && r < RAMP_OUT + 0.8 ? rib() : tile();
        }
        if (y == FIRST && deck && r < INNER) {
            BlockState piece = bridge(x, z);
            if (piece != null) {
                return piece;
            }
        }
        if (y == FIRST && balcony && !deck) {
            double near = climb(0, 0, RAMP_IN, angle);
            boolean open = near >= FIRST - 1.0 && near <= FIRST + 1.0;
            return r < RAMP_OUT + 0.8 && !open || angle < END + 4.0 || angle > START - 4.0 ? rail() : air();
        }
        if (y == SECOND && balcony) {
            boolean open = climb(0, 0, RAMP_IN, angle) >= SECOND - 1.0;
            return r < RAMP_OUT + 0.8 && !open || angle < END + 4.0 || angle > START - 4.0 ? rail() : air();
        }
        return air();
    }

    /** Un pedazo de la rampa: el piso, lo que lo sostiene y la baranda. */
    private static BlockState ramp(int y, double r, double angle, double top) {
        int whole = (int) Math.floor(top);
        boolean half = top > whole;
        int level = angle > ARRIVE ? FIRST : top < (FIRST + SECOND) / 2.0 ? FIRST : SECOND;
        boolean edge = r < RAMP_IN + 0.8 || r >= RAMP_OUT - 0.8 && Math.abs(top - level) > 1.0 || angle < END + 4.0;
        if (top >= 1.0 && edge) {
            if (y == whole - 1) {
                return rib();
            }
            if (y == whole || half && y == whole + 1) {
                return rail();
            }
            return null;
        }
        if (half && y == whole) {
            return ModBlocks.NACRE_STEP.get().defaultBlockState();
        }
        return y == whole - 1 ? half ? nacre() : tile() : y == whole - 2 ? nacre() : null;
    }

    /** El borde de adelante lleva las diez luces de la carga; un paso atrás, los mandos. */
    private static BlockState bridge(int x, int z) {
        if (x == -4 && Math.abs(z) <= 5) {
            return z == 0 ? rib() : ModBlocks.CHARGE_LIGHT.get().defaultBlockState();
        }
        if (x == -5 && Math.abs(z) <= 1) {
            return (z == 0 ? ModBlocks.ERA_DIAL : z == 1 ? ModBlocks.TRAVEL_LEVER : ModBlocks.CHART_TABLE).get().defaultBlockState();
        }
        if (x == -5 && z == 2) {
            return ModBlocks.CELL_DOCK.get().defaultBlockState();
        }
        return Math.abs(z) == 5 && Math.hypot(x, z) < RAMP_IN ? rail() : null;
    }

    public static BlockPos dial(BlockPos center) {
        return center.offset(-5, FIRST, 0);
    }

    public static BlockPos lever(BlockPos center) {
        return center.offset(-5, FIRST, 1);
    }

    /** Los enchufes para las celdas, a la derecha de la palanca. */
    public static BlockPos dock(BlockPos center) {
        return center.offset(-5, FIRST, 2);
    }

    /** Las luces del puente, de izquierda a derecha para el que mira la ventana. */
    public static BlockPos light(BlockPos center, int light) {
        return center.offset(-4, FIRST, light < 5 ? light - 5 : light - 4);
    }

    public static BlockPos rift(BlockPos center, int index) {
        return center.offset(RIFTS[index][0], 0, RIFTS[index][1]);
    }

    // ---------- armarlo ----------

    /** El lobby con el camarote al lado y la pared del depósito. */
    private static BlockState whole(int x, int y, int z) {
        BlockState cabin = Cabin.shape(x, y, z);
        BlockState depot = cabin == null ? DepotWall.shape(x, y, z) : cabin;
        return depot == null ? shape(x, y, z) : depot;
    }

    static void build(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(BACK, -1, Cabin.NORTH, Interior.FRONT, TOP, SIDE)) {
            BlockState state = whole(pos.getX(), pos.getY(), pos.getZ());
            if (state != null) {
                level.setBlock(center.offset(pos), state, Voyage.QUIET);
            }
        }
        join(level, center);
    }

    /** Las barandas se enganchan con lo que tienen al lado. */
    private static void join(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(BACK, 0, Cabin.NORTH, Interior.FRONT, TOP, SIDE)) {
            BlockPos at = center.offset(pos);
            BlockState state = level.getBlockState(at);
            if (state.is(ModBlocks.SHELL_RAIL.get())) {
                level.setBlock(at, Block.updateFromNeighbourShapes(state, level, at), Voyage.QUIET);
            }
        }
    }

    /**
     * Pasa el corazón y el pasillo de una versión anterior al lobby. Lo que haya puesto alguien se queda donde está; si justo ahí ahora hay una
     * rampa o una columna, va a parar entero a un barril, con lo que tuviera adentro. Las salas no se tocan.
     */
    public static void renew(ServerLevel level, BlockPos center) {
        renew(level, center, 0);
    }

    /** Desde qué forma viene: lo que solo cambió en versiones viejas no se repite. */
    public static void renew(ServerLevel level, BlockPos center, int from) {
        for (int[] hook : new int[][] {{5, 5}, {5, -5}, {-5, 4}, {-5, -4}}) {
            for (int y = 0; y <= 11; y++) {
                BlockPos pos = center.offset(hook[0], y, hook[1]);
                if (level.getBlockState(pos).is(ModBlocks.AMBER_LANTERN.get()) || level.getBlockState(pos).is(Blocks.CHAIN)) {
                    level.setBlock(pos, air(), Voyage.QUIET);
                }
            }
        }
        boolean moved = level.getBlockState(Cabin.chest(center)).is(ModBlocks.CABIN_CHEST.get());
        List<ItemStack> kept = new ArrayList<>();
        int[] stages = new int[Room.values().length];
        Set<BlockPos> consoles = new java.util.HashSet<>(Set.of(center));
        for (Room room : Room.values()) {
            stages[room.ordinal()] = level.getBlockEntity(Interior.console(center, room)) instanceof io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity console ? console.stage() : 0;
            // La de incubación queda solo donde la sala ya estaba hecha.
            if (room.isOpen() || stages[room.ordinal()] > 0) {
                consoles.add(Interior.console(center, room));
            }
        }
        if (stages[Room.INCUBATOR.ordinal()] == 0 && level.getBlockEntity(Interior.console(center, Room.INCUBATOR)) instanceof io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity unused && from < 4) {
            kept.addAll(unused.refund(true));
        }
        for (BlockPos pos : BlockPos.betweenClosed(BACK, -1, Cabin.NORTH, Interior.FRONT, TOP, SIDE)) {
            BlockPos at = center.offset(pos);
            BlockState wanted = whole(pos.getX(), pos.getY(), pos.getZ());
            for (Room room : Room.values()) {
                BlockState cut = Interior.room(room, stages[room.ordinal()], pos.getX(), pos.getY(), pos.getZ());
                wanted = cut != null && wanted != null && Math.hypot(pos.getX(), pos.getZ()) >= INNER - 0.5 ? cut : wanted;
            }
            BlockState now = level.getBlockState(at);
            if (wanted == null || now == wanted || consoles.contains(at) || now.is(ModBlocks.CABIN_CHEST.get()) && now.is(wanted.getBlock())) {
                continue;
            }
            // Lo nuestro no se puede romper: todo lo demás es del jugador.
            if (!now.isAir() && now.getDestroySpeed(level, at) >= 0.0F) {
                if (wanted.isAir()) {
                    continue;
                }
                take(level, at, now, kept);
            }
            level.setBlock(at, wanted, Voyage.QUIET);
        }
        for (BlockPos pos : BlockPos.betweenClosed(BACK, 0, Cabin.NORTH, Interior.FRONT, TOP, SIDE)) {
            BlockPos at = center.offset(pos);
            BlockState now = level.getBlockState(at);
            if (!now.isAir() && now.getDestroySpeed(level, at) >= 0.0F && !now.canSurvive(level, at)) {
                take(level, at, now, kept);
                level.setBlock(at, air(), Voyage.QUIET);
            }
        }
        Interior.remodel(level, center, from, kept);
        if (!moved) {
            Cabin.furnish(level, center);
            Cabin.move(level, center);
        }
        join(level, center);
        stow(level, center, kept);
        for (ServerPlayer player : level.players()) {
            if (Interior.area(center).contains(player.position()) && !level.noCollision(player)) {
                Vec3 door = Interior.threshold(center);
                player.connection.teleport(door.x, door.y, door.z, 90.0F, 0.0F);
            }
        }
    }

    static void take(ServerLevel level, BlockPos pos, BlockState state, List<ItemStack> kept) {
        if (level.getBlockEntity(pos) instanceof Container box) {
            for (int slot = 0; slot < box.getContainerSize(); slot++) {
                if (!box.getItem(slot).isEmpty()) {
                    kept.add(box.removeItemNoUpdate(slot));
                }
            }
        }
        kept.addAll(Block.getDrops(state, level, pos, level.getBlockEntity(pos)));
        level.removeBlockEntity(pos);
    }

    /** En barriles nuevos, en lugares libres cerca del núcleo. */
    static void stow(ServerLevel level, BlockPos center, List<ItemStack> items) {
        int next = 0;
        for (int far = 4; far <= 14 && next < items.size(); far++) {
            for (int step = 0; step < 24 && next < items.size(); step++) {
                double angle = Math.toRadians(180 + (step % 2 == 0 ? step : -step) * 6.0);
                BlockPos pos = center.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far));
                if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                    continue;
                }
                level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 2);
                if (level.getBlockEntity(pos) instanceof Container barrel) {
                    for (int slot = 0; slot < barrel.getContainerSize() && next < items.size(); slot++) {
                        barrel.setItem(slot, items.get(next++));
                    }
                }
            }
        }
        for (; next < items.size(); next++) {
            Block.popResource(level, center.offset(4, 0, 0), items.get(next));
        }
    }

    private Lobby() {
    }
}
