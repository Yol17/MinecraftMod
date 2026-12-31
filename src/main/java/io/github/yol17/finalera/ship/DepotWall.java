package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.NacreDrawerBlock;
import io.github.yol17.finalera.block.entity.DepotMouthBlockEntity;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La pared de cajones: un abanico, como una concha abierta, en la curva del lobby que está debajo de los balcones y enfrente del camarote. En el
 * medio está la boca. Los niveles suman una tira de cajones por afuera. Las cuentas van desde el núcleo.
 */
public final class DepotWall {
    private static final int HINGE = 5;
    private static final int FROM = 2;
    private static final int TO = 8;
    private static final int HIGH = 5;
    /** Hasta dónde llega el abanico en cada nivel. */
    private static final double[] REACH = {0.0, 2.95, 4.3, 5.5};
    private static final List<BlockPos> DRAWERS = drawers();
    private static final Map<Room, BlockPos> MOUTHS = new HashMap<>();

    /** La primera pared yendo para el sur. */
    private static int face(int x) {
        int z = 12;
        while (Math.hypot(x, z) < Lobby.INNER) {
            z++;
        }
        return z;
    }

    /** Angosto abajo, donde se juntan las estrías, y con las puntas de arriba redondeadas. */
    private static int tier(int x, int y) {
        if (Math.abs(x - HINGE) > Math.min(3, y == HIGH ? 2 : y + 1)) {
            return 0;
        }
        double far = Math.hypot(x - HINGE, y);
        for (int level = 1; level < REACH.length; level++) {
            if (far < REACH[level]) {
                return level;
            }
        }
        return 0;
    }

    private static List<BlockPos> drawers() {
        List<BlockPos> all = new ArrayList<>();
        for (int x = FROM; x <= TO; x++) {
            for (int y = 0; y <= HIGH; y++) {
                if (tier(x, y) > 0 && !(x == HINGE && y <= 1)) {
                    all.add(new BlockPos(x, y, face(x)));
                }
            }
        }
        all.sort(Comparator.<BlockPos>comparingInt(pos -> tier(pos.getX(), pos.getY())).thenComparingDouble(pos -> Math.atan2(pos.getY(), HINGE - pos.getX())));
        return List.copyOf(all);
    }

    static BlockState shape(int x, int y, int z) {
        if (x < FROM || x > TO || y < 0 || y > HIGH || z != face(x)) {
            return null;
        }
        if (x == HINGE && y == 1) {
            return ModBlocks.DEPOT_MOUTH.get().defaultBlockState();
        }
        return tier(x, y) == 0 || x == HINGE && y == 0 ? ModBlocks.NACRE_RIB.get().defaultBlockState() : ModBlocks.NACRE_DRAWER.get().defaultBlockState();
    }

    /** La boca del lobby, que es la que sabe en qué nivel está el depósito. */
    public static BlockPos mouth(BlockPos center) {
        return center.offset(HINGE, 1, face(HINGE));
    }

    /** La boca de una sala: en la pared del pasaje de entrada, que no cambia cuando la sala crece. */
    public static BlockPos mouth(BlockPos center, Room room) {
        return center.offset(MOUTHS.computeIfAbsent(room, DepotWall::seek));
    }

    private static BlockPos seek(Room room) {
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(-32, 1, -32, 32, 1, 32)) {
            double t = pos.getX() * room.dx + pos.getZ() * room.dz;
            double s = pos.getZ() * room.dx - pos.getX() * room.dz;
            BlockState here = Interior.room(room, 1, pos.getX(), 1, pos.getZ());
            if (t < 17.0 || s < 0.0 || here == null || !here.is(ModBlocks.NACRE.get())) {
                continue;
            }
            boolean faces = Direction.Plane.HORIZONTAL.stream().anyMatch(side -> {
                BlockPos next = pos.relative(side);
                BlockState there = Interior.room(room, 1, next.getX(), 1, next.getZ());
                return there != null && there.isAir();
            });
            double far = Math.abs(t - (room.start - 2.2));
            if (faces && far < least) {
                least = far;
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Las luces según lo que hay guardado, los cajones que faltan aparecer y las bocas de las salas. */
    public static void tick(ServerLevel level, BlockPos center, Depot depot) {
        if (level.getBlockEntity(mouth(center)) instanceof DepotMouthBlockEntity mouth) {
            mouth.mirror(depot);
        }
        int open = (int) DRAWERS.stream().filter(pos -> tier(pos.getX(), pos.getY()) <= depot.level()).count();
        double full = depot.spaces() == 0 ? 0.0 : depot.used() / (double) depot.spaces() * open;
        // Los nuevos salen de a dos, no todos juntos.
        int fresh = 2;
        for (int i = 0; i < DRAWERS.size(); i++) {
            BlockPos pos = center.offset(DRAWERS.get(i));
            BlockState now = level.getBlockState(pos);
            if (!now.is(ModBlocks.NACRE_DRAWER.get())) {
                continue;
            }
            int wanted = i >= open ? 0 : 1 + Math.clamp((int) Math.ceil((full - i) * 4.0), 0, 4);
            int fill = now.getValue(NacreDrawerBlock.FILL);
            if (fill == wanted) {
                continue;
            }
            if (fill == 0) {
                if (fresh-- <= 0) {
                    continue;
                }
                level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.7F, 0.7F + i * 0.02F);
                level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() - 0.2, 4, 0.3, 0.3, 0.1, 0.02);
            }
            level.setBlock(pos, now.setValue(NacreDrawerBlock.FILL, wanted), 2);
        }
        if (depot.level() >= Depot.MOUTHS && level.getGameTime() % 20L == 0L) {
            for (Room room : Room.values()) {
                BlockPos pos = mouth(center, room);
                if (level.getBlockEntity(Interior.console(center, room)) instanceof RoomConsoleBlockEntity console && console.stage() > 0 && !console.isGrowing()
                        && level.getBlockState(pos).is(ModBlocks.NACRE.get())) {
                    level.setBlock(pos, ModBlocks.DEPOT_MOUTH.get().defaultBlockState(), 3);
                    level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.0F, 0.7F);
                }
            }
        }
    }

    private DepotWall() {
    }
}
