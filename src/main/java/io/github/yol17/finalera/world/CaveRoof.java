package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Qué es una cueva de verdad: un hueco con roca o tierra natural encima. Los mapas de alturas del juego cuentan también troncos y hojas,
 * y con ellos el aire que queda debajo de un árbol parece una cueva.
 */
public final class CaveRoof {
    /** La altura del suelo de verdad: el primer bloque de roca o tierra, bajando por entre los árboles. */
    static int ground(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
        while (pos.getY() > level.getMinBuildHeight() && !level.getBlockState(pos).is(ModTags.NATURAL_GROUND)) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    /** ¿Lo primero macizo que hay arriba es suelo natural? Atraviesa raíces, troncos, hojas, plantas y otras formaciones. */
    public static boolean covers(WorldGenLevel level, BlockPos start) {
        int most = level.getHeight(Heightmap.Types.WORLD_SURFACE, start.getX(), start.getZ());
        BlockPos.MutableBlockPos pos = start.mutable();
        while (pos.getY() < most) {
            pos.move(0, 1, 0);
            BlockState state = level.getBlockState(pos);
            if (state.is(ModTags.NATURAL_GROUND)) {
                return true;
            }
            if (state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.is(ModTags.FORMATIONS)) {
                return false;
            }
        }
        return false;
    }

    private CaveRoof() {
    }
}
