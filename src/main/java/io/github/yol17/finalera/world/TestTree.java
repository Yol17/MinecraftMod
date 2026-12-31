package io.github.yol17.finalera.world;

import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** El mismo árbol de los rayos, sobre un disco de tierra en el aire: para probar la pelea sin buscar el de verdad. */
public final class TestTree {
    public static final int GROUND = 44;
    public static final int TALL = StormTree.TALL + 8;

    public static TitanArena raise(ServerLevel level, BlockPos center) {
        StormTree tree = new StormTree(new TitanSites.Spot(TitanKind.MEGANEURA, center, -Math.PI / 2.0, 305L, 0.0));
        for (int dx = -GROUND; dx <= GROUND; dx++) {
            for (int dz = -GROUND; dz <= GROUND; dz++) {
                for (int down = 1; down <= 3 && dx * dx + dz * dz <= GROUND * GROUND; down++) {
                    level.setBlock(center.offset(dx, -down, dz), Blocks.COARSE_DIRT.defaultBlockState(), 2 | 16);
                }
            }
        }
        for (int x = center.getX() - GROUND >> 4; x <= center.getX() + GROUND >> 4; x++) {
            for (int z = center.getZ() - GROUND >> 4; z <= center.getZ() + GROUND >> 4; z++) {
                tree.build(level, x << 4, z << 4);
            }
        }
        return TitanArena.at(TitanKind.MEGANEURA, center, StormTree.RADIUS).with(TitanArena.CLIMB, tree.hooks()).with(TitanArena.TIP, tree.tips())
                .with(TitanArena.PERCH, tree.decks().stream().filter(StormTree.Deck::perch).map(StormTree.Deck::feet).toList()).with(TitanArena.BRANCH, tree.mats()).with(TitanArena.HOLLOW, tree.hollows());
    }

    /** Para los árboles generados antes de que hubiera huecos. */
    public static void hollowOut(ServerLevel level, BlockPos center) {
        StormTree.hollowOut(level, center);
    }

    private TestTree() {
    }
}
