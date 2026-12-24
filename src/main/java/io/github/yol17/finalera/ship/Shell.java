package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** La máquina vista de afuera: un amonite chico, macizo, con la puerta en la boca. Todo lo demás está en {@link Interior}. */
public final class Shell {
    /** Cuánto lugar ocupa hacia cada lado, con un poco de aire alrededor. */
    public static final int HALF = 6;
    /** El costado, de arriba hacia abajo: L concha, D surco de la espiral, G luz. */
    private static final String[] SPIRAL = {
        "..LLL..",
        ".DDDDD.",
        "LDLLLDL",
        "LDLGLDL",
        "LDLDDDL",
        ".DLLLL."};

    /** Qué bloque lleva ahí, o nulo. */
    static BlockState at(int x, int y, int z) {
        BlockState shell = ModBlocks.AMMONITE_SHELL.get().defaultBlockState();
        BlockState rib = ModBlocks.AMMONITE_RIB.get().defaultBlockState();
        if (x == 4) {
            // El labio de la boca.
            return z == 0 && (y == 0 || y == 1) || Math.abs(z) > 1 || y < 0 || y > 2 ? null : rib;
        }
        if (x < -3 || x > 3 || y < 0 || y > 5 || Math.abs(z) > 2) {
            return null;
        }
        if (x == 3 && z == 0 && y <= 1) {
            return ModBlocks.SHELL_DOOR.get().defaultBlockState();
        }
        char mark = SPIRAL[5 - y].charAt(x + 3);
        if (mark == '.' && !(y == 0 && Math.abs(z) < 2)) {
            return null;
        }
        if (Math.abs(z) == 2) {
            return mark == 'G' ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : mark == 'D' ? rib : shell;
        }
        return x % 2 == 0 ? shell : rib;
    }

    public static void build(ServerLevel level, BlockPos core) {
        each(core, (pos, state) -> level.setBlock(pos, state, Voyage.QUIET));
    }

    /** La saca de la época que deja. */
    public static void remove(ServerLevel level, BlockPos core) {
        each(core, (pos, state) -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET));
    }

    private static void each(BlockPos core, java.util.function.BiConsumer<BlockPos, BlockState> action) {
        for (int y = 5; y >= 0; y--) {
            for (int x = -3; x <= 4; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockState state = at(x, y, z);
                    if (state != null) {
                        action.accept(core.offset(x, y, z), state);
                    }
                }
            }
        }
    }

    /** Hace lugar para posarse donde ya estuvo. Lo que haya puesto alguien ahí cae al piso. */
    public static void free(ServerLevel level, BlockPos core) {
        each(core, (pos, state) -> clear(level, pos));
        for (int y = 0; y <= 1; y++) {
            clear(level, core.offset(4, y, 0));
            clear(level, core.offset(5, y, 0));
        }
    }

    private static void clear(ServerLevel level, BlockPos pos) {
        if (!level.isEmptyBlock(pos) && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0.0F) {
            level.destroyBlock(pos, true);
        }
    }

    /** Del lado de afuera de la puerta. */
    public static Vec3 threshold(BlockPos core) {
        return Vec3.atBottomCenterOf(core.offset(5, 0, 0));
    }

    private static boolean isPart(ServerLevel level, BlockPos pos) {
        GlobalPos ship = Fleet.get(level.getServer()).near(level.dimension(), pos);
        if (ship == null) {
            return false;
        }
        BlockPos offset = pos.subtract(ship.pos());
        return at(offset.getX(), offset.getY(), offset.getZ()) != null;
    }

    /** No se rompe: es la única forma de volver. */
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isPart(level, event.getPos())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.finalera.shell_hard"), true);
            }
        }
    }

    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getAffectedBlocks().removeIf(pos -> isPart(level, pos));
        }
    }

    private Shell() {
    }
}
