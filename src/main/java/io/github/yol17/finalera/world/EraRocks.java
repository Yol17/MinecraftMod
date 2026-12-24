package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Las formas de piedra que hacen reconocible a una época desde lejos. */
public final class EraRocks {
    private static int top(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        BlockState old = level.getBlockState(pos);
        if (old.isAir() || old.canBeReplaced() || old.getBlock() instanceof net.minecraft.world.level.block.BushBlock) {
            level.setBlock(pos, state, 2);
        }
    }

    /** Hongos de piedra, como los de Ischigualasto: la capa dura de arriba protege a la blanda de abajo. */
    public static class Hoodoo extends Feature<NoneFeatureConfiguration> {
        public Hoodoo() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            for (int i = 1 + random.nextInt(2); i > 0; i--) {
                int x = context.origin().getX() + random.nextInt(15) - 7;
                int z = context.origin().getZ() + random.nextInt(15) - 7;
                int floor = top(level, x, z);
                if (floor < 63 || !isOpen(level, x, floor, z) || !level.getFluidState(new BlockPos(x, floor + 1, z)).isEmpty()) {
                    continue;
                }
                int height = 3 + random.nextInt(6);
                double wide = 0.8 + random.nextDouble() * 1.1;
                for (int y = -3; y <= height + 2; y++) {
                    boolean cap = y > height;
                    // Más angosto en el medio.
                    double radius = cap ? wide + 1.5 - (y - height - 1) * 0.7 : wide + 0.7 * Math.pow(Math.abs(y - height * 0.6) / height, 2.0);
                    int reach = (int) Math.ceil(radius);
                    for (int dx = -reach; dx <= reach; dx++) {
                        for (int dz = -reach; dz <= reach; dz++) {
                            if (dx * dx + dz * dz <= radius * radius + 0.3) {
                                put(level, new BlockPos(x + dx, floor + y, z + dz), cap ? Blocks.BROWN_TERRACOTTA.defaultBlockState() : PastSurfaceFeature.ashStrata(floor + y));
                            }
                        }
                    }
                }
            }
            return true;
        }
    }

    /** En lo llano y lejos de otro: si no, se montan unos arriba de otros. */
    private static boolean isOpen(WorldGenLevel level, int x, int floor, int z) {
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dz = -8; dz <= 8; dz += 2) {
                int y = top(level, x + dx, z + dz);
                if (level.getBlockState(new BlockPos(x + dx, y, z + dz)).is(Blocks.BROWN_TERRACOTTA)
                        || Math.max(Math.abs(dx), Math.abs(dz)) <= 4 && Math.abs(y - floor) > 2) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Bochas: piedras casi redondas que quedan cuando el viento se lleva lo de alrededor. */
    public static class Spheres extends Feature<NoneFeatureConfiguration> {
        public Spheres() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            RandomSource random = context.random();
            for (int i = 4 + random.nextInt(6); i > 0; i--) {
                int x = context.origin().getX() + random.nextInt(13) - 6;
                int z = context.origin().getZ() + random.nextInt(13) - 6;
                BlockPos center = new BlockPos(x, top(context.level(), x, z) + 1, z);
                if (!context.level().getFluidState(center).isEmpty()) {
                    continue;
                }
                put(context.level(), center, Blocks.STONE.defaultBlockState());
                if (random.nextInt(4) == 0) {
                    for (Direction side : Direction.values()) {
                        put(context.level(), center.above().relative(side), Blocks.STONE.defaultBlockState());
                    }
                    put(context.level(), center.above(), Blocks.STONE.defaultBlockState());
                }
            }
            return true;
        }
    }

    /** Lava vieja que al enfriarse se partió en columnas. */
    public static class BasaltColumns extends Feature<NoneFeatureConfiguration> {
        public BasaltColumns() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            int radius = 3 + random.nextInt(4);
            int tall = 3 + random.nextInt(6);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.hypot(dx, dz) / radius;
                    if (distance > 1.0) {
                        continue;
                    }
                    int x = context.origin().getX() + dx;
                    int z = context.origin().getZ() + dz;
                    int floor = top(level, x, z);
                    int height = (int) Math.round(tall * (1.0 - distance * distance)) + random.nextInt(3) - 1;
                    BlockState column = (random.nextInt(9) == 0 ? Blocks.SMOOTH_BASALT.defaultBlockState()
                            : Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                    for (int y = -2; y <= height; y++) {
                        BlockPos pos = new BlockPos(x, floor + y, z);
                        if (y <= 0 && height > 0) {
                            level.setBlock(pos, column, 2);
                        } else {
                            put(level, pos, column);
                        }
                    }
                }
            }
            return true;
        }
    }

    /** Pozo de agua caliente con el borde de azufre. */
    public static class HotSpring extends Feature<NoneFeatureConfiguration> {
        public HotSpring() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockPos origin = LagoonFeature.flattest(level, context.origin(), 5);
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    int y = top(level, origin.getX() + dx, origin.getZ() + dz);
                    if (!level.getFluidState(new BlockPos(origin.getX() + dx, y + 1, origin.getZ() + dz)).isEmpty()) {
                        return false;
                    }
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
            }
            if (high - low > 5) {
                return false;
            }
            double radius = 2.3 + random.nextDouble() * 1.6;
            double phase = random.nextDouble() * 6.28;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double distance = Math.hypot(dx, dz) / (radius * (1.0 + 0.18 * Math.sin(Math.atan2(dz, dx) * 3.0 + phase)));
                    if (distance > 1.7) {
                        continue;
                    }
                    BlockPos surface = new BlockPos(origin.getX() + dx, low, origin.getZ() + dz);
                    int above = top(level, surface.getX(), surface.getZ());
                    int keep = distance <= 1.0 ? low : low + (int) ((distance - 1.0) * 7.0);
                    for (int y = Math.max(above, low) + 2; y > Math.min(above, keep) || y > low && distance <= 1.0; y--) {
                        level.setBlock(surface.atY(y), Blocks.AIR.defaultBlockState(), 2);
                    }
                    if (distance <= 1.0) {
                        int depth = distance < 0.6 ? 2 : 1;
                        for (int i = 0; i < depth; i++) {
                            level.setBlock(surface.below(i), Blocks.WATER.defaultBlockState(), 2);
                        }
                        level.setBlock(surface.below(depth), (depth == 2 && random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.CALCITE).defaultBlockState(), 2);
                    } else {
                        Block rim = distance < 1.35 || random.nextBoolean() ? ModBlocks.SULFUR.get() : random.nextBoolean() ? Blocks.CALCITE : Blocks.TUFF;
                        level.setBlock(surface.atY(Math.min(above, keep)), rim.defaultBlockState(), 2);
                        level.setBlock(surface.atY(Math.min(above, keep) - 1), Blocks.CALCITE.defaultBlockState(), 2);
                    }
                }
            }
            return true;
        }
    }

    private EraRocks() {
    }
}
