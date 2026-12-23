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

/** Laguna baja de borde irregular, con barro, colas de caballo y nenúfares. */
public class LagoonFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 13;

    public LagoonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = context.origin();
        double radiusX = 5.5 + random.nextDouble() * 4.5;
        double radiusZ = 5.5 + random.nextDouble() * 4.5;
        double phase = random.nextDouble() * Math.PI * 2.0;
        double[][] shape = new double[REACH * 2 + 1][REACH * 2 + 1];
        int[][] tops = new int[REACH * 2 + 1][REACH * 2 + 1];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double angle = Math.atan2(dz, dx);
                double wobble = 1.0 + 0.16 * Math.sin(angle * 3.0 + phase) + 0.08 * Math.sin(angle * 5.0 - phase);
                double distance = Math.sqrt(dx * dx / (radiusX * radiusX) + dz * dz / (radiusZ * radiusZ)) / wobble;
                shape[dx + REACH][dz + REACH] = distance;
                if (distance < 1.35) {
                    BlockPos top = new BlockPos(center.getX() + dx,
                            level.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX() + dx, center.getZ() + dz) - 1, center.getZ() + dz);
                    if (!level.getFluidState(top).isEmpty()) {
                        return false;
                    }
                    tops[dx + REACH][dz + REACH] = top.getY();
                    lowest = Math.min(lowest, top.getY());
                    highest = Math.max(highest, top.getY());
                }
            }
        }
        if (highest - lowest > 4 || lowest < 60) {
            return false;
        }
        int water = lowest;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double distance = shape[dx + REACH][dz + REACH];
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (distance < 1.0) {
                    int floor = water - 1 - (int) ((1.0 - distance) * 3.5);
                    for (int y = Math.max(tops[dx + REACH][dz + REACH], water); y > water; y--) {
                        level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                    for (int y = water; y > floor; y--) {
                        level.setBlock(pos.set(x, y, z), Blocks.WATER.defaultBlockState(), 2);
                    }
                    for (int y = floor; y > floor - 2; y--) {
                        level.setBlock(pos.set(x, y, z), (random.nextInt(3) == 0 ? Blocks.CLAY : Blocks.MUD).defaultBlockState(), 2);
                    }
                    if (random.nextInt(distance > 0.6 ? 6 : 14) == 0) {
                        level.setBlock(pos.set(x, water + 1, z), Blocks.LILY_PAD.defaultBlockState(), 2);
                    }
                } else if (distance < 1.35) {
                    // Orilla: tapa huecos de cuevas para que no se escape el agua.
                    for (int y = water; y > water - 5; y--) {
                        if (!level.getBlockState(pos.set(x, y, z)).isSolid()) {
                            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                        }
                    }
                    int top = tops[dx + REACH][dz + REACH];
                    if (top <= water + 1) {
                        level.setBlock(pos.set(x, top, z), (random.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : Blocks.MUD).defaultBlockState(), 2);
                        if (random.nextInt(3) == 0 && level.isEmptyBlock(pos.move(0, 1, 0))) {
                            level.setBlock(pos, ModBlocks.HORSETAIL.get().defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        return true;
    }
}
