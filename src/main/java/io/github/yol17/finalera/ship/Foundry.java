package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.FoundryMouthBlock;
import io.github.yol17.finalera.block.entity.FoundryBlockEntity;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El horno del taller: el cuerpo en el medio, la chimenea hasta la concha y una cámara de fuego más por cada nivel, una al lado de la otra. Las
 * cuentas van desde el pie del horno; el norte es el frente, que mira a la puerta.
 */
public final class Foundry {
    /** Las que ya saben fundir algo. La tercera se ve, pero está fría hasta que haya qué fundir en el Triásico. */
    public static final int WORKING = 2;
    public static final int CHAMBERS = 3;

    private static BlockState brick() {
        return ModBlocks.FOUNDRY_BRICK.get().defaultBlockState();
    }

    private static BlockState band() {
        return ModBlocks.FOUNDRY_BAND.get().defaultBlockState();
    }

    static BlockPos foot(BlockPos center) {
        return Interior.at(center, Room.WORKSHOP, 0.0, 0.0);
    }

    /** El bloque que guarda lo de todas las cámaras. */
    public static BlockPos core(BlockPos center) {
        return foot(center).offset(0, 1, -2);
    }

    /** Cuántas cámaras hay construidas. */
    public static int stage(Level level, BlockPos pos) {
        BlockPos center = Interior.centerOf(pos);
        return level.dimension() == Interior.LEVEL && level.getBlockEntity(Interior.console(center, Room.WORKSHOP)) instanceof RoomConsoleBlockEntity console ? console.stage() : 0;
    }

    public static FoundryBlockEntity find(Level level, BlockPos pos) {
        return level.dimension() == Interior.LEVEL && level.getBlockEntity(core(Interior.centerOf(pos))) instanceof FoundryBlockEntity foundry ? foundry : null;
    }

    private static BlockState mouth(int chamber) {
        return ModBlocks.FOUNDRY_MOUTH.get().defaultBlockState().setValue(FoundryMouthBlock.CHAMBER, chamber);
    }

    /** Nulo donde no va nada del horno. */
    static BlockState piece(int level, int x, int y, int z) {
        int wide = Math.max(Math.abs(x), Math.abs(z));
        if (y < 0) {
            return null;
        }
        if (wide <= 2 && y <= 5) {
            if (z == -2 && Math.abs(x) <= 1 && (y == 1 || y == 2)) {
                return mouth(1);
            }
            if (y == 5 && Math.abs(x) == 2 && Math.abs(z) == 2) {
                return null;
            }
            return y == 3 || y == 5 && wide == 2 ? band() : brick();
        }
        if (wide <= 1) {
            return y % 4 == 2 ? band() : brick();
        }
        // Las alas: la segunda cámara a la derecha del que entra, la tercera a la izquierda.
        int side = Math.abs(x);
        if (side >= 3 && side <= 5 && Math.abs(z) <= 1 && level >= (x < 0 ? 2 : 3)) {
            if (y <= 3) {
                return z == -1 && (y == 1 || y == 2) ? mouth(x < 0 ? 2 : 3) : y == 3 ? band() : x < 0 ? brick() : ModBlocks.FOUNDRY_BASALT.get().defaultBlockState();
            }
            // El caño que la une al cuerpo.
            if (z == 0 && y <= 5) {
                return side == 4 && y == 4 || y == 5 && side <= 4 ? band() : null;
            }
        }
        return null;
    }

    private Foundry() {
    }
}
