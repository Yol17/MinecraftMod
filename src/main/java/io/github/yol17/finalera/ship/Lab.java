package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.LabMachineBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * El laboratorio con la incubación: estantes de vidrio hasta el techo, luz ámbar, un entrepiso desde el segundo nivel y, en el medio del piso, la
 * tapa de la cámara de titanes. El último nivel la abre: está hecho, pero pide iridio. Las cuentas van desde el centro de la tapa.
 */
public final class Lab {
    /** Los niveles que ya se pueden construir. */
    public static final int OPEN = 3;
    private static final double SHAFT = 2.9;
    /** El piso de la cámara de abajo, y cuánto baja la escalera en cada vuelta. */
    private static final int DEEP = -26;
    private static final double TURN = 7.0;
    private static final double WIDE = 16.0;
    private static final double TALL = 18.0;
    /** Entre qué ángulos sube la rampa al entrepiso; 180 es la puerta. */
    private static final double FOOT = 150.0;
    private static final double HEAD = 20.0;
    private static final int DECK = 6;

    private static BlockState rib() {
        return ModBlocks.NACRE_RIB.get().defaultBlockState();
    }

    private static BlockState nacre() {
        return ModBlocks.NACRE.get().defaultBlockState();
    }

    private static BlockState tile() {
        return ModBlocks.NACRE_FLOOR.get().defaultBlockState();
    }

    private static BlockState rail() {
        return ModBlocks.SHELL_RAIL.get().defaultBlockState();
    }

    private static BlockState air() {
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    public static BlockPos hatch(BlockPos center) {
        return Interior.at(center, Room.LABORATORY, 0.0, 0.0).below();
    }

    /** Lo que va por dentro de la sala. Nulo donde queda como está. */
    static BlockState piece(int level, int x, int y, int z, BlockState base, double far, int angle, int radius) {
        double middle = Math.hypot(x, z);
        if (y == -1) {
            if (level > OPEN && middle < SHAFT) {
                return stair(x, y, z, middle);
            }
            return middle < SHAFT ? ModBlocks.TITAN_HATCH.get().defaultBlockState() : null;
        }
        if (!base.isAir()) {
            return shelf(y, base, angle);
        }
        // El borde del pozo, con lugar para bajar del lado de la puerta.
        if (level > OPEN && y == 0 && middle >= SHAFT && middle < SHAFT + 1.0 && !(x > 0 && z < 0)) {
            return rail();
        }
        BlockState machine = machine(level, x, y, z);
        return machine != null ? machine : level >= 2 ? deck(y, far, angle, radius) : null;
    }

    /** Entre costilla y costilla, estantes; cada tanto, un panel de ámbar que alumbra. */
    private static BlockState shelf(int y, BlockState base, int angle) {
        if (y < 1 || y > 12 || base.is(ModBlocks.NACRE_RIB.get()) || y == DECK - 1) {
            return null;
        }
        return (angle / 24 % 3 == 1 ? ModBlocks.AMBER_PANEL : ModBlocks.LAB_SHELF).get().defaultBlockState();
    }

    private static BlockState machine(int level, int x, int y, int z) {
        if (y > 1) {
            return null;
        }
        Object[][] all = {{1, 4.0, 0.0, ModBlocks.LAB_COMPUTER.get()}, {1, 2.2, -4.0, ModBlocks.EMBRYO_TUBE.get()}, {2, 2.2, 4.0, ModBlocks.CENTRIFUGE.get()}, {3, 5.8, 1.5, ModBlocks.EMBRYO_TUBE.get()}};
        for (Object[] one : all) {
            BlockPos pos = offset((double) one[1], (double) one[2]);
            if (level >= (int) one[0] && pos.getX() == x && pos.getZ() == z) {
                return ((LabMachineBlock) one[3]).defaultBlockState().setValue(LabMachineBlock.HALF, y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
        }
        return null;
    }

    private static BlockPos offset(double ahead, double aside) {
        return Interior.at(BlockPos.ZERO, Room.LABORATORY, ahead, aside).subtract(Interior.at(BlockPos.ZERO, Room.LABORATORY, 0.0, 0.0));
    }

    /** El entrepiso, pegado a los estantes, y la rampa que sube. */
    private static BlockState deck(int y, double far, int angle, int radius) {
        double inner = radius - 3.2;
        if (far < inner || angle > FOOT && angle < 360.0 - FOOT) {
            return null;
        }
        boolean edge = far < inner + 0.8;
        if (angle > HEAD && angle <= FOOT) {
            double top = Math.round(DECK * (FOOT - angle) / (FOOT - HEAD) * 2.0) / 2.0;
            int whole = (int) Math.floor(top);
            boolean half = top > whole;
            if (top <= 0.0) {
                return null;
            }
            if (edge && top >= 1.0) {
                return y == whole - 1 ? rib() : y == whole || half && y == whole + 1 ? rail() : null;
            }
            if (half && y == whole) {
                return ModBlocks.NACRE_STEP.get().defaultBlockState();
            }
            return y == whole - 1 ? half ? nacre() : tile() : y == whole - 2 ? nacre() : null;
        }
        if (y == DECK - 1) {
            return edge ? rib() : tile();
        }
        // La punta, arriba de la puerta, también lleva baranda.
        return y == DECK && (edge && !(angle > HEAD - 12.0 && angle <= HEAD) || angle <= 360.0 - FOOT + 8.0 && angle >= 360.0 - FOOT) ? rail() : null;
    }

    // ---------- la cámara de titanes ----------

    /** Una escalera caracol alrededor de un poste, desde la tapa hasta el fondo. */
    private static BlockState stair(int x, int y, int z, double middle) {
        if (middle < 0.6) {
            return rib();
        }
        double around = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, x)) + 45.0), 360) / 360.0;
        for (int turn = 0; turn < 4; turn++) {
            double top = Math.max(DEEP, -Math.round((turn + around) * TURN * 2.0) / 2.0);
            int whole = (int) Math.floor(top);
            boolean half = top > whole;
            if (top > DEEP && (half ? y == whole : y == whole - 1)) {
                return half ? ModBlocks.NACRE_STEP.get().defaultBlockState() : tile();
            }
            if (top > DEEP && half && y == whole - 1) {
                return nacre();
            }
        }
        return air();
    }

    /** De la tapa para abajo. El piso está en menos 26 y la cápsula, en el medio de la cámara. */
    static BlockState below(int x, int y, int z) {
        if (y < DEEP - 1) {
            return null;
        }
        double middle = Math.hypot(x, z);
        // El centro queda corrido para afuera: la escalera baja contra un costado.
        double cx = x - Room.LABORATORY.dx * 9.0;
        double cz = z - Room.LABORATORY.dz * 9.0;
        double far = Math.hypot(cx, cz);
        double up = (y - DEEP) / TALL;
        boolean chamber = y >= DEEP && far * far / (WIDE * WIDE) + up * up < 1.0;
        if (middle < SHAFT && y >= DEEP) {
            return stair(x, y, z, middle);
        }
        if (chamber) {
            return capsule(y - DEEP, far);
        }
        if (y == DEEP - 1) {
            return far < WIDE + 1.6 ? far > 5.0 && far < 6.2 ? ModBlocks.NACRE_LAMP.get().defaultBlockState() : tile() : null;
        }
        double out = (y - DEEP) / (TALL + 1.8);
        if (far * far / ((WIDE + 1.8) * (WIDE + 1.8)) + out * out < 1.0) {
            int angle = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(cz, cx))), 360);
            return angle % 20 < 5 ? rib() : y == DEEP + 4 && angle % 20 > 10 && angle % 20 < 14 ? ModBlocks.AMBER_PANEL.get().defaultBlockState() : nacre();
        }
        return middle < SHAFT + 1.6 ? nacre() : null;
    }

    /** Una gota de ámbar de once de alto, vacía, entre dos tapas de cobre. */
    private static BlockState capsule(int y, double far) {
        if (y <= 1) {
            return far < 4.2 - y ? ModBlocks.FOUNDRY_BAND.get().defaultBlockState() : air();
        }
        if (y > 12) {
            return far < 1.6 && y <= 13 ? ModBlocks.FOUNDRY_BAND.get().defaultBlockState() : far < 0.6 ? rib() : air();
        }
        double shape = far * far / 13.0 + Math.pow((y - 7.0) / 6.2, 2.0);
        double skin = far * far / 5.8 + Math.pow((y - 7.0) / 5.0, 2.0);
        return shape < 1.0 && skin >= 1.0 ? ModBlocks.AMBER_GLASS.get().defaultBlockState() : air();
    }

    private Lab() {
    }
}
