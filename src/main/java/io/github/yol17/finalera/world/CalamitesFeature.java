package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Colas de caballo del tamaño de un árbol. Crecen juntas, como las cañas, y también con los pies en el agua. */
public class CalamitesFeature extends Feature<NoneFeatureConfiguration> {
    public CalamitesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        if (!nearWater(level, context.origin())) {
            return false;
        }
        // En el cañaveral son mucho más altas y crecen apretadas.
        boolean marsh = level.getBiome(context.origin()).is(ModBiomes.CALAMITES_MARSH);
        int stems = marsh ? 6 + random.nextInt(6) : 3 + random.nextInt(4);
        // Los canales y los claros quedan libres: por ahí se pasa y se ve.
        var relief = ReliefTerrain.of(level.getLevel());
        boolean placed = false;
        for (int i = 0; i < stems; i++) {
            BlockPos spot = context.origin().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            if (relief != null && relief.at(spot.getX(), spot.getZ()).clear) {
                continue;
            }
            placed |= grow(level, spot.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX(), spot.getZ())), marsh ? 9 + random.nextInt(12) : 4 + random.nextInt(7));
        }
        return placed;
    }

    /** Solo a la orilla: le gustaba el barro que mueven los ríos. */
    private static boolean nearWater(WorldGenLevel level, BlockPos pos) {
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = -4; dz <= 4; dz += 2) {
                for (int dy = -2; dy <= 0; dy++) {
                    if (!level.getFluidState(pos.offset(dx, dy, dz)).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean grow(WorldGenLevel level, BlockPos base, int height) {
        BlockState soil = level.getBlockState(base.below());
        // Hasta un bloque de agua, no más.
        if (!soil.is(BlockTags.DIRT) || !level.getFluidState(base.above()).isEmpty()) {
            return false;
        }
        for (int y = 0; y < height; y++) {
            if (!level.getBlockState(base.above(y)).canBeReplaced()) {
                return false;
            }
        }
        for (int y = 0; y < height; y++) {
            level.setBlock(base.above(y), ModBlocks.CALAMITES.get().defaultBlockState(), 2);
        }
        return true;
    }
}
