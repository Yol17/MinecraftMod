package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/**
 * El camarote: una pieza chica de barco al lado de la ventana del lobby, con dos cuchetas, un cofre donde cada uno ve lo suyo, la mesa del
 * cuaderno y una ventanita a la época. Está desde el principio. Las cuentas van desde el núcleo.
 */
public final class Cabin {
    /** Hasta dónde llega para el norte, con la pared. */
    static final int NORTH = -24;
    /** Dónde estaba la cama cuando el lobby era también el dormitorio: la almohada y los pies. */
    private static final int[][] OLD_BED = {{-6, 0, -5}, {-5, 0, -5}};
    private static final int[][] OLD_RUG = {{-4, 0, -5}, {-5, 0, -4}, {-6, 0, -4}, {-4, 0, -4}};

    private static BlockState rib() {
        return ModBlocks.NACRE_RIB.get().defaultBlockState();
    }

    private static BlockState nacre() {
        return ModBlocks.NACRE.get().defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static boolean isInside(int x, int y, int z) {
        return x >= 2 && x <= 8 && z >= -23 && z <= -18 && y >= 0 && (y <= 3 || y == 4 && z >= -22 && z <= -19);
    }

    /** Qué va en ese lugar. Nulo donde no hay camarote. */
    static BlockState shape(int x, int y, int z) {
        if (x < 1 || x > Interior.FRONT || z < NORTH || z > -15 || y < -1 || y > 5) {
            return null;
        }
        boolean door = (x == 5 || x == 6) && z >= -17;
        if (door && y >= 0 && y <= 2) {
            return air();
        }
        if (y == -1 && (door || isInside(x, 0, z))) {
            return ModBlocks.NACRE_FLOOR.get().defaultBlockState();
        }
        if (isInside(x, y, z)) {
            return furniture(x, y, z);
        }
        if (z <= -17) {
            for (BlockPos near : BlockPos.betweenClosed(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1)) {
                if (isInside(near.getX(), near.getY(), near.getZ())) {
                    return x == Interior.FRONT ? porthole(y, z) : wall(x, y, z);
                }
            }
            return null;
        }
        // El marco de la entrada, metido en la pared del lobby.
        return x >= 4 && x <= 7 && y <= 3 ? door ? ModBlocks.NACRE_LAMP.get().defaultBlockState() : rib() : null;
    }

    /** Un ojo de buey. Da a la misma vista que la ventana grande. */
    private static BlockState porthole(int y, int z) {
        double side = Math.abs(z + 20.5);
        return side < 1.0 && y >= 1 && y <= 4 || side < 2.0 && y >= 2 && y <= 3 ? ModBlocks.NACRE_GLASS.get().defaultBlockState() : rib();
    }

    /** Cuadernas cada tres bloques, que siguen por el techo, y un zócalo de madera. */
    private static BlockState wall(int x, int y, int z) {
        if (z == -17 && y == 3 && (x == 3 || x == 8)) {
            return ModBlocks.NACRE_LAMP.get().defaultBlockState();
        }
        if (x == 1 && y == 2 && (z == -21 || z == -19)) {
            return ModBlocks.FOSSIL_WALL.get().defaultBlockState();
        }
        return y == 0 || Math.floorMod(x, 3) == 1 && x > 1 || x == 1 && (z == NORTH || z == -17) ? rib() : nacre();
    }

    private static BlockState furniture(int x, int y, int z) {
        if (x == 4 && z == -23) {
            return rib();
        }
        if (y == 0 && x == 8 && z >= -22 && z <= -19) {
            return ModBlocks.NACRE_STEP.get().defaultBlockState();
        }
        if (y == 0 && x == 2 && z == -20) {
            return ModBlocks.CABIN_CHEST.get().defaultBlockState();
        }
        return y == 0 && x == 6 && z == -23 ? ModBlocks.LOG_DESK.get().defaultBlockState() : air();
    }

    public static BlockPos chest(BlockPos center) {
        return center.offset(2, 0, -20);
    }

    /** La almohada de la cucheta de abajo. */
    public static BlockPos pillow(BlockPos center) {
        return center.offset(2, 0, -23);
    }

    /** Parado en el medio, mirando para la ventanita. */
    public static Vec3 rest(BlockPos center) {
        return Vec3.atBottomCenterOf(center.offset(5, 0, -19));
    }

    private static void bed(ServerLevel level, BlockPos pillow) {
        if (level.isEmptyBlock(pillow) && level.isEmptyBlock(pillow.east())) {
            BlockState bed = Blocks.ORANGE_BED.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST);
            level.setBlock(pillow.east(), bed.setValue(BedBlock.PART, BedPart.FOOT), Voyage.QUIET);
            level.setBlock(pillow, bed.setValue(BedBlock.PART, BedPart.HEAD), Voyage.QUIET);
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        if (level.isEmptyBlock(pos)) {
            level.setBlock(pos, block.defaultBlockState(), Voyage.QUIET);
        }
    }

    /** Lo que el jugador puede mover o cambiar. Va una sola vez. */
    static void furnish(ServerLevel level, BlockPos center) {
        bed(level, pillow(center));
        bed(level, pillow(center).above(2));
        put(level, center.offset(7, 0, -23), Blocks.BOOKSHELF);
        put(level, center.offset(8, 0, -23), Blocks.BOOKSHELF);
        put(level, center.offset(8, 1, -23), Blocks.BOOKSHELF);
        put(level, center.offset(7, 1, -23), ModBlocks.SPECIMEN_JAR.get());
        put(level, center.offset(2, 0, -18), ModBlocks.PLANTER.get());
        put(level, center.offset(4, 4, -21), ModBlocks.AMBER_LANTERN.get());
        for (int x = 4; x <= 6; x++) {
            put(level, center.offset(x, 0, -21), Blocks.ORANGE_CARPET);
            put(level, center.offset(x, 0, -20), Blocks.ORANGE_CARPET);
        }
    }

    /** La cama del lobby se muda acá, si es la original y nadie la movió. Los que revivían en ella ahora reviven en el camarote. */
    static void move(ServerLevel level, BlockPos center) {
        BlockPos head = center.offset(OLD_BED[0][0], OLD_BED[0][1], OLD_BED[0][2]);
        BlockPos foot = center.offset(OLD_BED[1][0], OLD_BED[1][1], OLD_BED[1][2]);
        if (!level.getBlockState(head).is(Blocks.ORANGE_BED) || !level.getBlockState(foot).is(Blocks.ORANGE_BED)) {
            return;
        }
        level.setBlock(foot, air(), Voyage.QUIET);
        level.setBlock(head, air(), Voyage.QUIET);
        for (int[] rug : OLD_RUG) {
            BlockPos pos = center.offset(rug[0], rug[1], rug[2]);
            if (level.getBlockState(pos).is(Blocks.ORANGE_CARPET)) {
                level.setBlock(pos, air(), Voyage.QUIET);
            }
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            BlockPos home = player.getRespawnDimension() == Interior.LEVEL ? player.getRespawnPosition() : null;
            if (head.equals(home) || foot.equals(home)) {
                player.setRespawnPosition(Interior.LEVEL, pillow(center), 0.0F, false, false);
            }
        }
    }

    private Cabin() {
    }
}
