package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.registry.ModBlocks;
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

    /** Lo arma y lo anota. "center" es el lugar vacío justo arriba del piso. */
    public static TitanArenas.Site build(ServerLevel level, TitanKind titan, BlockPos center) {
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
        List<BlockPos> trees = trees(center);
        for (BlockPos tree : trees) {
            for (BlockPos log : BlockPos.betweenClosed(tree, tree.offset(2, TALL - 1, 2))) {
                set(level, log, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
            }
        }
        TitanArenas all = TitanArenas.get(level);
        TitanArenas.Site site = all.add(TitanArena.at(titan, center, RADIUS).with(TitanArena.TREE, trees));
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
    public static boolean isFree(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RIM, -3, -RIM), center.offset(RIM, TALL, RIM))) {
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
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RIM, -3, -RIM), center.offset(RIM, TALL + 2, RIM))) {
            if (!level.isEmptyBlock(pos)) {
                set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
        TitanArenas.get(level).remove(site);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2 | 16);
    }

    private TitanGround() {
    }
}
