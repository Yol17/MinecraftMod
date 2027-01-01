package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.ShowcaseBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La galería: un salón largo que en el segundo nivel sigue en media vuelta, como la punta de la concha, con vitrinas a los dos lados. Las cuentas
 * van desde el núcleo.
 */
public final class Gallery {
    private static final int LINE = -4;
    private static final int FROM = -29;
    private static final int TURN = -46;
    /** El radio de la media vuelta. */
    private static final int BEND = 13;
    private static final double HALF = 3.6;
    static final int[] BOX = {LINE - 2 * BEND - 6, TURN - BEND - 6, 2, -15};

    /** Las colecciones. Se completan teniendo todo a la vez en las vitrinas. */
    public enum Collection {
        MINERALS("minerals", "siderite", "pyrite", "anthracite", "vivianite", "pyrite_sun", "cave_pearls", "sulfur_crust", "sal_ammoniac", "vein_quartz", "gypsum_flower"),
        FOSSILS("fossils", "perfect_fossil", "dunkleosteus_fossil", "bothriolepis_fossil", "hynerpeton_fossil", "eurypterus_fossil", "americaspis_fossil"),
        /** Lo que deja cada titán. Son del código de los titanes: mientras no esté unido, no hay cómo completarla. */
        TROPHIES("trophies", "meganeura_wing", "pholiderpeton_hide", "arthropleura_plate");

        public final String id;
        private final List<ResourceLocation> names;

        Collection(String id, String... names) {
            this.id = id;
            this.names = java.util.Arrays.stream(names).map(name -> ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name)).toList();
        }

        public Component title() {
            return Component.translatable("screen.finalera.collection." + id);
        }

        /** Los que existen en esta versión del mod. */
        public List<Item> items() {
            return names.stream().filter(BuiltInRegistries.ITEM::containsKey).map(BuiltInRegistries.ITEM::get).toList();
        }

        public int size() {
            return names.size();
        }

        public boolean isComplete(Set<Item> shown) {
            return items().size() == names.size() && shown.containsAll(items());
        }
    }

    /** A qué distancia está del medio del salón. */
    private static double away(int level, double x, double z) {
        double ahead = Math.clamp(z, TURN, FROM);
        double least = Math.hypot(x - LINE, z - ahead);
        if (level >= 2) {
            double cx = x - (LINE - BEND);
            double cz = z - TURN;
            least = Math.min(least, cz <= 0.0 ? Math.abs(Math.hypot(cx, cz) - BEND) : Math.hypot(x - (LINE - 2 * BEND), cz));
        }
        return least;
    }

    private static boolean within(double far, int y, double half, double high) {
        double up = Math.max(0, y - 3) / high;
        return far * far / (half * half) + up * up < 1.0;
    }

    static BlockState shape(int level, int x, int y, int z) {
        Room room = Room.GALLERY;
        double t = x * room.dx + z * room.dz;
        double s = Math.abs(z * room.dx - x * room.dz);
        if (t >= 15.0 && t <= room.start + 3 && s < 1.6 && y >= -1 && y <= 2) {
            return y == -1 ? ModBlocks.NACRE_FLOOR.get().defaultBlockState() : air();
        }
        double far = away(level, x, z);
        if (y >= 0 && within(far, y, HALF, 3.6)) {
            return inside(level, x, y, z, far);
        }
        if (y >= 0 && within(far, y, HALF + 1.5, 5.1)) {
            return wall(x, y, z, far);
        }
        if (y == -1 && far < HALF + 1.5) {
            return (far < 0.8 ? ModBlocks.NACRE : ModBlocks.NACRE_FLOOR).get().defaultBlockState();
        }
        if (t >= 16.5 && t <= room.start + 2 && s < 3.1 && y >= -1 && y <= 4) {
            return (y == -1 ? ModBlocks.NACRE_FLOOR : ModBlocks.NACRE).get().defaultBlockState();
        }
        return null;
    }

    private static BlockState air() {
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    /** Cuánto se caminó por el medio, para repartir las costillas y las luces. */
    private static double along(int x, int z) {
        return z > TURN ? FROM - z : FROM - TURN + Math.atan2(-(z - TURN), x - (LINE - BEND)) * BEND;
    }

    private static BlockState wall(int x, int y, int z, double far) {
        double step = Math.floorMod((int) Math.round(along(x, z)), 3);
        if (far < 1.0 && y > 4) {
            return (step == 1 ? ModBlocks.NACRE_LAMP : ModBlocks.NACRE_RIB).get().defaultBlockState();
        }
        return (step == 2 || y == 0 ? ModBlocks.NACRE_RIB : y == 3 && step == 1 ? ModBlocks.NACRE_LAMP : ModBlocks.NACRE).get().defaultBlockState();
    }

    private static BlockState inside(int level, int x, int y, int z, double far) {
        if (y <= 1 && far > 2.0) {
            BlockPos here = new BlockPos(x, 1, z);
            if (here.equals(BOARD)) {
                return y == 0 ? ModBlocks.COLLECTION_BOARD.get().defaultBlockState() : air();
            }
            if (cases(level).contains(here)) {
                return (y == 0 ? ModBlocks.NACRE_RIB : ModBlocks.SHOWCASE).get().defaultBlockState();
            }
        }
        return air();
    }

    private static final BlockPos BOARD = new BlockPos(LINE + 3, 1, FROM - 1);
    private static final List<List<BlockPos>> CASES = List.of(List.of(), place(1), place(2));

    /** Dónde va cada vitrina en ese nivel. */
    static List<BlockPos> cases(int level) {
        return CASES.get(Math.clamp(level, 0, 2));
    }

    private static List<BlockPos> place(int level) {
        List<BlockPos> all = new ArrayList<>();
        for (int z = FROM - 1; z >= TURN; z -= 3) {
            for (int side = -3; side <= 3; side += 6) {
                BlockPos pos = new BlockPos(LINE + side, 1, z);
                if (!pos.equals(BOARD)) {
                    all.add(pos);
                }
            }
        }
        if (level >= 2) {
            for (int angle = 20; angle <= 170; angle += 15) {
                for (int side = -3; side <= 3; side += 6) {
                    // Por adentro de la vuelta hay menos lugar.
                    if (side > 0 || angle % 30 == 20) {
                        double turn = Math.toRadians(angle);
                        all.add(new BlockPos(LINE - BEND + (int) Math.round(Math.cos(turn) * (BEND + side)), 1, TURN - (int) Math.round(Math.sin(turn) * (BEND + side))));
                    }
                }
            }
        }
        return List.copyOf(all);
    }

    public static BlockPos board(BlockPos center) {
        return center.offset(BOARD).below();
    }

    /** Lo que hay a la vista en las vitrinas de esa base. */
    public static Set<Item> shown(Level level, BlockPos center) {
        Set<Item> shown = new HashSet<>();
        for (BlockPos pos : cases(2)) {
            if (level.getBlockEntity(center.offset(pos)) instanceof ShowcaseBlockEntity showcase) {
                ItemStack stack = showcase.shown();
                if (!stack.isEmpty()) {
                    shown.add(stack.getItem());
                }
            }
        }
        return shown;
    }

    private Gallery() {
    }
}
