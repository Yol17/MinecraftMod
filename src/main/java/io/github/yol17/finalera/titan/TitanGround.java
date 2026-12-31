package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.TestTree;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Un campo de prueba: un disco de turba en el aire, con troncos, para probar una pelea sin buscar el lugar de verdad. */
public final class TitanGround {
    public static final int RADIUS = 34;
    private static final int RIM = RADIUS + 5;
    private static final int TALL = 10;
    private static final int DEEP = 8;
    public static final int LAGOON = 12;
    public static final int FLOOD = 20;

    /** Lo arma y lo anota. "center" es el lugar vacío justo arriba del piso. */
    public static TitanArenas.Site build(ServerLevel level, TitanKind titan, BlockPos center) {
        if (titan == TitanKind.MEGANEURA) {
            TitanArenas all = TitanArenas.get(level);
            TitanArenas.Site site = all.add(TestTree.raise(level, center));
            all.setTest(site);
            return site;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -RIM; dx <= RIM; dx++) {
            for (int dz = -RIM; dz <= RIM; dz++) {
                int far = dx * dx + dz * dz;
                if (far > RIM * RIM) {
                    continue;
                }
                for (int down = 1; down <= 3; down++) {
                    set(level, pos.setWithOffset(center, dx, -down, dz), ModBlocks.PEAT.get().defaultBlockState());
                }
                // Un borde para no caerse. Es solo del campo de prueba.
                for (int up = 0; far > (RIM - 1) * (RIM - 1) && up < TALL; up++) {
                    set(level, pos.setWithOffset(center, dx, up, dz), (up < 2 ? Blocks.PACKED_MUD : Blocks.BARRIER).defaultBlockState());
                }
            }
        }
        if (titan == TitanKind.PHOLIDERPETON) {
            return lagoon(level, center);
        }
        List<BlockPos> trees = trees(center);
        for (BlockPos tree : trees) {
            for (BlockPos log : BlockPos.betweenClosed(tree, tree.offset(2, TALL - 1, 2))) {
                set(level, log, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
            }
            // Una raíz de cada lado, para poder treparse.
            for (BlockPos root : List.of(tree.offset(1, 0, -1), tree.offset(1, 0, 3), tree.offset(-1, 0, 1), tree.offset(3, 0, 1))) {
                set(level, root, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
            }
        }
        TitanArenas all = TitanArenas.get(level);
        TitanArenas.Site site = all.add(TitanArena.at(titan, center, RADIUS).with(TitanArena.TREE, trees));
        all.setTest(site);
        return site;
    }

    /** Una laguna de barro, un anillo un escalón más abajo que se puede inundar, y cuatro lomitas que quedan secas. */
    private static TitanArenas.Site lagoon(ServerLevel level, BlockPos center) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState clay = Blocks.MUD.defaultBlockState();
        int wide = FLOOD + 1;
        for (int dx = -wide; dx <= wide; dx++) {
            for (int dz = -wide; dz <= wide; dz++) {
                double far = Math.sqrt(dx * dx + dz * dz);
                boolean pool = far <= LAGOON;
                boolean hill = Math.min(Math.abs(dx), Math.abs(dz)) <= 1 && Math.max(Math.abs(dx), Math.abs(dz)) >= 15 && Math.max(Math.abs(dx), Math.abs(dz)) <= 17;
                for (int down = 1; down <= DEEP - 1 && far <= wide; down++) {
                    set(level, pos.setWithOffset(center, dx, -down, dz), pool && down <= 6 ? ModBlocks.SWAMP_MUD.get().defaultBlockState()
                            : !pool && far <= FLOOD && down == 1 && !hill ? Blocks.AIR.defaultBlockState() : clay);
                }
                if (hill) {
                    set(level, pos.setWithOffset(center, dx, 0, dz), clay);
                }
            }
        }
        TitanArena arena = TitanArena.at(TitanKind.PHOLIDERPETON, center, RADIUS);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0;
            arena = arena.with(TitanArena.SHORE, center.offset((int) Math.round(Math.cos(angle) * LAGOON), 0, (int) Math.round(Math.sin(angle) * LAGOON)))
                    .with(TitanArena.FLOOD, center.offset((int) Math.round(Math.cos(angle) * FLOOD), 0, (int) Math.round(Math.sin(angle) * FLOOD)));
        }
        TitanArenas all = TitanArenas.get(level);
        TitanArenas.Site site = all.add(arena);
        all.setTest(site);
        return site;
    }

    /** La esquina de abajo de cada tronco: cuatro cerca y cuatro lejos. */
    public static List<BlockPos> trees(BlockPos center) {
        List<BlockPos> trees = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4.0;
            int far = i % 2 == 0 ? 18 : 27;
            trees.add(center.offset((int) Math.round(Math.cos(angle) * far) - 1, 0, (int) Math.round(Math.sin(angle) * far) - 1));
        }
        return trees;
    }

    /** Si no hay nada en todo ese lugar. */
    public static boolean isFree(ServerLevel level, TitanKind titan, BlockPos center) {
        int rim = rim(titan);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-rim, -DEEP, -rim), center.offset(rim, tall(titan), rim))) {
            if (!level.isEmptyBlock(pos)) {
                return false;
            }
        }
        return true;
    }

    /** Lo borra entero. Solo se arma donde no había nada, así que no se lleva nada más. */
    public static void clear(ServerLevel level, TitanArenas.Site site) {
        if (site.guard() != null && level.getEntity(site.guard()) instanceof Titan titan) {
            titan.discard();
        }
        BlockPos center = site.arena().center();
        int rim = rim(site.arena().titan());
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-rim, -DEEP, -rim), center.offset(rim, tall(site.arena().titan()) + 2, rim))) {
            if (!level.isEmptyBlock(pos)) {
                set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
        TitanArenas.get(level).remove(site);
    }

    private static int rim(TitanKind titan) {
        return titan == TitanKind.MEGANEURA ? TestTree.GROUND : RIM;
    }

    /** Cuánto ocupa para arriba. */
    public static int tall(TitanKind titan) {
        return titan == TitanKind.MEGANEURA ? TestTree.TALL : TALL;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2 | 16);
    }

    private TitanGround() {
    }
}
