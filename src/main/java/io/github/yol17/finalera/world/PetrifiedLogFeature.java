package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Restos de un bosque más viejo que el desierto: tocones y troncos partidos, hechos piedra. */
public class PetrifiedLogFeature extends Feature<NoneFeatureConfiguration> {
    public PetrifiedLogFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockState log = ModBlocks.PETRIFIED_LOG.get().defaultBlockState();
        int pieces = 2 + random.nextInt(4);
        for (int i = 0; i < pieces; i++) {
            BlockPos spot = context.origin().offset(random.nextInt(15) - 7, 0, random.nextInt(15) - 7);
            if (random.nextInt(3) == 0) {
                BlockPos base = surface(level, spot);
                int height = 1 + random.nextInt(4);
                for (int y = -1; y < height; y++) {
                    put(level, base.above(y), log);
                }
                continue;
            }
            // Acostado, partido en pedazos y medio tapado por la arena.
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int length = 3 + random.nextInt(5);
            for (int step = 0; step < length; step++) {
                if (step > 0 && random.nextInt(5) == 0) {
                    continue;
                }
                BlockPos pos = surface(level, spot.relative(side, step));
                put(level, random.nextInt(4) == 0 ? pos.below() : pos, log.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
        return true;
    }

    private static BlockPos surface(WorldGenLevel level, BlockPos pos) {
        return pos.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()));
    }

    private static void put(WorldGenLevel level, BlockPos pos, BlockState log) {
        if (level.getFluidState(pos).isEmpty() && level.getBlockState(pos.below()).isSolid()) {
            level.setBlock(pos, log, 2);
        }
    }
}
