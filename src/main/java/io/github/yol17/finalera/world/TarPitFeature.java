package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Pozo de brea: chico, playo en los bordes y con huesos de los que no salieron. */
public class TarPitFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 8;

    public TarPitFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        double radiusX = 2.8 + random.nextDouble() * 2.4;
        double radiusZ = 2.8 + random.nextDouble() * 2.4;
        BlockPos origin = LagoonFeature.flattest(level, context.origin(), 5);
        double phase = random.nextDouble() * Math.PI * 2.0;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                if (distance(dx, dz, radiusX, radiusZ, phase) < 1.4) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX() + dx, origin.getZ() + dz) - 1;
                    if (!level.getFluidState(new BlockPos(origin.getX() + dx, top, origin.getZ() + dz)).isEmpty()) {
                        return false;
                    }
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                }
            }
        }
        if (high - low > 6 || low < 64) {
            return false;
        }
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double distance = distance(dx, dz, radiusX, radiusZ, phase);
                if (distance >= 1.4) {
                    continue;
                }
                BlockPos surface = new BlockPos(origin.getX() + dx, low, origin.getZ() + dz);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, surface.getX(), surface.getZ()) - 1;
                if (distance < 1.0) {
                    for (int y = top; y > low; y--) {
                        level.setBlock(surface.atY(y), Blocks.AIR.defaultBlockState(), 2);
                    }
                    int depth = distance < 0.6 ? 2 : 1;
                    for (int i = 0; i < depth; i++) {
                        level.setBlock(surface.below(i), ModBlocks.TAR.get().defaultBlockState(), 2);
                    }
                    level.setBlock(surface.below(depth), Blocks.CLAY.defaultBlockState(), 2);
                    if (distance > 0.45 && random.nextInt(9) == 0) {
                        // Huesos que asoman.
                        for (int i = -1; i <= random.nextInt(2); i++) {
                            level.setBlock(surface.above(i + 1), Blocks.BONE_BLOCK.defaultBlockState(), 2);
                        }
                    }
                } else {
                    int shore = Math.min(top, low + (int) ((distance - 1.0) * 12.0));
                    for (int y = top; y > shore; y--) {
                        level.setBlock(surface.atY(y), Blocks.AIR.defaultBlockState(), 2);
                    }
                    level.setBlock(surface.atY(shore), (random.nextInt(3) == 0 ? Blocks.MUD : Blocks.COARSE_DIRT).defaultBlockState(), 2);
                    if (random.nextInt(12) == 0) {
                        CarcassFeature.bury(level, surface.atY(shore), random);
                    }
                }
            }
        }
        return true;
    }

    private static double distance(int dx, int dz, double radiusX, double radiusZ, double phase) {
        double wobble = 1.0 + 0.15 * Math.sin(Math.atan2(dz, dx) * 3.0 + phase);
        return Math.sqrt(dx * dx / (radiusX * radiusX) + dz * dz / (radiusZ * radiusZ)) / wobble;
    }
}
