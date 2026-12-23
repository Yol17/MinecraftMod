package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Araucaria: tronco alto y pelado con copa en forma de paraguas. Las jóvenes son cónicas. */
public class AraucariaFeature extends Feature<NoneFeatureConfiguration> {
    public AraucariaFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos base = context.origin();
        if (!level.getBlockState(base.below()).is(BlockTags.DIRT) || !level.getFluidState(base).isEmpty()) {
            return false;
        }
        boolean young = random.nextInt(4) == 0;
        int height = young ? 6 + random.nextInt(4) : 13 + random.nextInt(9);
        for (int y = 0; y <= height + 2; y++) {
            BlockState state = level.getBlockState(base.above(y));
            if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES)) {
                return false;
            }
        }
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leaves = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            log(level, base.above(y), Direction.Axis.Y, logs);
        }
        BlockPos top = base.above(height);
        if (young) {
            for (int i = 0; i < height - 1; i++) {
                disc(top.below(i), i % 2 == 0 ? Math.min(3, 1 + i / 2) : Math.min(2, i / 2), 0, random, leaves);
            }
            leaves.add(top.above());
        } else {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int i = 1; i <= 3; i++) {
                    log(level, top.below().relative(side, i), side.getAxis(), logs);
                }
            }
            disc(top.above(), 2, 0, random, leaves);
            disc(top, 4, 0, random, leaves);
            disc(top.below(), 5, 0, random, leaves);
            disc(top.below(2), 5, 3, random, leaves);
            // Algunas ramas sueltas más abajo.
            for (int y = height - 5; y > height * 0.55; y -= 2 + random.nextInt(2)) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int length = 2 + random.nextInt(2);
                for (int i = 1; i <= length; i++) {
                    log(level, base.above(y).relative(side, i), side.getAxis(), logs);
                }
                BlockPos tip = base.above(y).relative(side, length);
                disc(tip, 2, 0, random, leaves);
                disc(tip.above(), 1, 0, random, leaves);
            }
        }
        for (BlockPos pos : leaves) {
            int distance = Integer.MAX_VALUE;
            for (BlockPos log : logs) {
                distance = Math.min(distance, log.distManhattan(pos));
            }
            // Más lejos que esto, el juego las haría caer.
            if (distance <= 6 && level.isEmptyBlock(pos)) {
                level.setBlock(pos, ModBlocks.ARAUCARIA_LEAVES.get().defaultBlockState()
                        .setValue(LeavesBlock.DISTANCE, Math.max(1, distance)), 2);
            }
        }
        return true;
    }

    private static void log(WorldGenLevel level, BlockPos pos, Direction.Axis axis, List<BlockPos> logs) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES)) {
            level.setBlock(pos, ModBlocks.ARAUCARIA_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
            logs.add(pos);
        }
    }

    private static void disc(BlockPos center, int radius, int hole, RandomSource random, List<BlockPos> leaves) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int distance = dx * dx + dz * dz;
                boolean edge = distance > (radius - 1) * (radius - 1);
                if (distance <= radius * radius + 1 && distance >= hole * hole && (!edge || random.nextInt(4) > 0)) {
                    leaves.add(center.offset(dx, 0, dz));
                }
            }
        }
    }
}
