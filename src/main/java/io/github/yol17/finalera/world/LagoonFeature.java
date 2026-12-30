package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModFeatures;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
        for (TitanField field : TitanSites.fields(level.getLevel())) {
            if (field.far(context.origin().getX(), context.origin().getZ()) < 96.0 || field.trail(context.origin().getX(), context.origin().getZ()) < 28.0) {
                return false;
            }
        }
        // Las plantas con flor recién aparecen en la última época.
        boolean flowers = level.getBiome(context.origin()).is(ModBiomes.KAWAS_COAST) || level.getBiome(context.origin()).is(ModBiomes.KAWAS_FOREST);
        boolean oasis = level.getBiome(context.origin()).is(ModBiomes.KOKORKOM);
        // La azolla es del Cretácico: antes no hay nada flotando.
        boolean bare = level.getBiome(context.origin()).is(ModBiomes.COAL_SWAMP) || level.getBiome(context.origin()).is(ModBiomes.BURNT_UPLAND);
        double radiusX = oasis ? 3.5 + random.nextDouble() * 2.5 : 4.5 + random.nextDouble() * 4.5;
        double radiusZ = oasis ? 3.5 + random.nextDouble() * 2.5 : 4.5 + random.nextDouble() * 4.5;
        BlockPos center = flattest(level, context.origin(), (int) Math.ceil(Math.max(radiusX, radiusZ)));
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
        if (highest - lowest > 8 || lowest < 60) {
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
                    if (!bare && random.nextInt(distance > 0.6 ? 4 : 12) == 0) {
                        level.setBlock(pos.set(x, water + 1, z), floating(flowers, random).defaultBlockState(), 2);
                    }
                } else if (distance < 1.35) {
                    // Orilla: tapa huecos de cuevas para que no se escape el agua.
                    for (int y = water; y > water - 5; y--) {
                        if (!level.getBlockState(pos.set(x, y, z)).isSolid()) {
                            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                        }
                    }
                    int top = tops[dx + REACH][dz + REACH];
                    // La orilla sube de a poco, en vez de quedar cortada a pique.
                    int slope = water + 1 + (int) ((distance - 1.0) * 16.0);
                    if (top > slope) {
                        BlockState cover = level.getBlockState(pos.set(x, top, z));
                        for (int y = top; y > slope; y--) {
                            level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                        level.setBlock(pos.set(x, slope, z), cover, 2);
                        top = slope;
                    }
                    if (top <= water + 1) {
                        level.setBlock(pos.set(x, top, z), shore(distance, random).defaultBlockState(), 2);
                        if (random.nextInt(3) == 0 && level.isEmptyBlock(pos.move(0, 1, 0))) {
                            level.setBlock(pos, (flowers && random.nextInt(2) == 0 ? ModBlocks.CATTAIL : ModBlocks.HORSETAIL)
                                    .get().defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        if (oasis) {
            growOasis(context, center, shape, water);
        }
        return true;
    }

    /** Alrededor del agua la arena se vuelve tierra, y ahí crecen los únicos árboles del desierto. */
    private static void growOasis(FeaturePlaceContext<NoneFeatureConfiguration> context, BlockPos center, double[][] shape, int water) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double distance = shape[dx + REACH][dz + REACH] + (random.nextDouble() - 0.5) * 0.25;
                if (distance < 1.1 || distance > 2.1) {
                    continue;
                }
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
                if (top.getY() <= water + 5 && level.getBlockState(top).is(BlockTags.SAND) && level.isEmptyBlock(top.above())) {
                    level.setBlock(top, (distance > 1.8 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
                }
            }
        }
        int trees = 0;
        for (int i = 0; i < 40 && trees < 6; i++) {
            int dx = random.nextInt(REACH * 2 + 1) - REACH;
            int dz = random.nextInt(REACH * 2 + 1) - REACH;
            if (shape[dx + REACH][dz + REACH] < 1.3 || shape[dx + REACH][dz + REACH] > 2.0) {
                continue;
            }
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            BlockPos base = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
            if (level.getBlockState(base.below()).is(BlockTags.DIRT)
                    && ModFeatures.CHEIROLEPIS.get().place(NoneFeatureConfiguration.INSTANCE, level, context.chunkGenerator(), random, base)) {
                trees++;
            }
        }
    }

    private static Block floating(boolean flowers, RandomSource random) {
        return flowers && random.nextInt(3) == 0 ? ModBlocks.LOTUS.get() : ModBlocks.AZOLLA.get();
    }

    /** De barro junto al agua a musgo y tierra más afuera. */
    private static Block shore(double distance, RandomSource random) {
        double wet = distance + (random.nextDouble() - 0.5) * 0.3;
        return wet < 1.08 ? Blocks.MUD : wet < 1.2 ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK;
    }

    /** El punto más llano del chunk. */
    static BlockPos flattest(WorldGenLevel level, BlockPos origin, int radius) {
        int startX = origin.getX() & ~15;
        int startZ = origin.getZ() & ~15;
        BlockPos best = origin;
        int bestRange = Integer.MAX_VALUE;
        for (int x = startX + 1; x < startX + 16; x += 3) {
            for (int z = startZ + 1; z < startZ + 16; z += 3) {
                int low = Integer.MAX_VALUE;
                int high = Integer.MIN_VALUE;
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6.0;
                    int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x + (int) (Math.cos(angle) * radius * 1.2),
                            z + (int) (Math.sin(angle) * radius * 1.2));
                    low = Math.min(low, height);
                    high = Math.max(high, height);
                }
                if (high - low < bestRange && low > 61) {
                    bestRange = high - low;
                    best = new BlockPos(x, low, z);
                }
            }
        }
        return best;
    }
}
