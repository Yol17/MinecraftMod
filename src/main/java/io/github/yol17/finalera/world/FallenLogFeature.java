package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Tronco caído cubierto de musgo. */
public class FallenLogFeature extends Feature<NoneFeatureConfiguration> {
    public FallenLogFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        net.minecraft.world.level.block.Block log = level.getBiome(context.origin()).is(ModBiomes.COAL_SWAMP) || level.getBiome(context.origin()).is(ModBiomes.LAST_REFUGE) ? ModBlocks.LEPIDODENDRON_LOG.get()
                : ModBiomes.isRange(level.getBiome(context.origin())) ? ModBlocks.CORDAITES_LOG.get()
                : level.getBiome(context.origin()).is(ModBiomes.BURNT_UPLAND) ? ModBlocks.CHARRED_LOG.get()
                : level.getBiome(context.origin()).is(ModBiomes.POLAR_FOREST) ? ModBlocks.PODOCARP_LOG.get()
                : level.getBiome(context.origin()).is(ModBiomes.FERN_SAVANNA) ? ModBlocks.SEQUOIA_LOG.get() : ModBlocks.ARAUCARIA_LOG.get();
        // En la cordillera de hace 305 millones de años, dos de cada tres están huecos: ahí vive el Archaeothyris.
        if (level.getBiome(context.origin()).is(ModBiomes.PANGEA_RANGE_305) && random.nextInt(3) > 0) {
            log = ModBlocks.HOLLOW_LOG.get();
        }
        int length = 4 + random.nextInt(4);
        // En una ladera solo entra a lo largo: se prueba para los cuatro lados.
        for (int turn = 0; turn < 4 && !fits(level, context.origin(), side, length); turn++) {
            side = side.getClockWise();
            if (turn == 3) {
                return false;
            }
        }
        for (int i = 0; i < length; i++) {
            BlockPos pos = context.origin().relative(side, i);
            level.setBlock(pos, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis()), 2);
            if (random.nextInt(3) == 0 && level.isEmptyBlock(pos.above())) {
                level.setBlock(pos.above(), Blocks.MOSS_CARPET.defaultBlockState(), 2);
            }
        }
        return true;
    }

    private static boolean fits(WorldGenLevel level, BlockPos start, Direction side, int length) {
        for (int i = 0; i < length; i++) {
            BlockPos pos = start.relative(side, i);
            if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty() || !level.getBlockState(pos.below()).isSolid()) {
                return false;
            }
        }
        return true;
    }
}
