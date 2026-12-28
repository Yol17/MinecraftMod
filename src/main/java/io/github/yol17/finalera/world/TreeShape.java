package io.github.yol17.finalera.world;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Base de los árboles: junta troncos y hojas, y descarta las hojas que el juego haría caer. */
public abstract class TreeShape extends Feature<NoneFeatureConfiguration> {
    private final Supplier<? extends Block> log;
    /** Con corteza en todas las caras: en las ramas no se ve el corte. */
    private final Supplier<? extends Block> wood;
    private final Supplier<? extends Block> leaves;

    protected TreeShape(Supplier<? extends Block> log, Supplier<? extends Block> wood, Supplier<? extends Block> leaves) {
        super(NoneFeatureConfiguration.CODEC);
        this.log = log;
        this.wood = wood;
        this.leaves = leaves;
    }

    /** Un árbol en construcción. */
    protected final class Plan {
        final WorldGenLevel level;
        final RandomSource random;
        final BlockPos base;
        final List<BlockPos> logs = new ArrayList<>();
        final List<BlockPos> foliage = new ArrayList<>();

        Plan(WorldGenLevel level, RandomSource random, BlockPos base) {
            this.level = level;
            this.random = random;
            this.base = base;
        }

        void log(BlockPos pos, Direction.Axis axis) {
            put(pos, axis, log.get());
        }

        private void put(BlockPos pos, Direction.Axis axis, Block block) {
            if (replaceable(level.getBlockState(pos))) {
                level.setBlock(pos, block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
                logs.add(pos.immutable());
            }
        }

        void root(BlockPos pos) {
            put(pos, Direction.Axis.Y, wood.get());
        }

        void trunk(int height) {
            for (int y = 0; y < height; y++) {
                log(base.above(y), Direction.Axis.Y);
            }
        }

        void leaf(BlockPos pos) {
            foliage.add(pos.immutable());
        }

        /** Penacho ovalado con el borde desparejo. */
        void clump(BlockPos center, double radius, double height) {
            int r = (int) Math.ceil(radius);
            int h = (int) Math.ceil(height);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -h; dy <= h; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        double distance = (dx * dx + dz * dz) / (radius * radius) + dy * dy / (height * height);
                        if (distance <= 1.0 && (distance < 0.55 || random.nextInt(4) > 0)) {
                            leaf(center.offset(dx, dy, dz));
                        }
                    }
                }
            }
        }

        /** Las cuatro raíces acostadas de los árboles de escamas: cada una se abre en dos y sigue el suelo. */
        void stigmaria(double turn, int length) {
            for (int i = 0; i < 4; i++) {
                double angle = turn + i * Math.PI / 2.0;
                BlockPos fork = crawl(base, angle, 2);
                crawl(fork, angle - 0.55, length - 2);
                crawl(fork, angle + 0.55, length - 2);
            }
        }

        private BlockPos crawl(BlockPos from, double angle, int length) {
            BlockPos last = from;
            for (int i = 1; i <= length; i++) {
                BlockPos step = from.offset((int) Math.round(Math.cos(angle) * i), 0, (int) Math.round(Math.sin(angle) * i)).atY(last.getY() + 1);
                int tries = 0;
                while (tries < 3 && replaceable(level.getBlockState(step.below())) && level.getFluidState(step.below()).isEmpty()) {
                    step = step.below();
                    tries++;
                }
                if (tries == 0 && !replaceable(level.getBlockState(step)) || !level.getBlockState(step.below()).isSolid()) {
                    return last;
                }
                put(step, Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z, wood.get());
                last = step;
            }
            return last;
        }

        /** Una enredadera de un costado del tronco. */
        void vine(int from, int to, boolean wide) {
            Direction side = wide ? random.nextBoolean() ? Direction.NORTH : Direction.WEST : Direction.Plane.HORIZONTAL.getRandomDirection(random);
            Direction other = side.getClockWise();
            for (int y = from + random.nextInt(3); y < to; y++) {
                hang(base.above(y).relative(side), side.getOpposite());
                if (!wide && y % 5 < 3) {
                    hang(base.above(y).relative(other), other.getOpposite());
                }
            }
        }

        private void hang(BlockPos pos, Direction support) {
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.relative(support)).isFaceSturdy(level, pos.relative(support), support.getOpposite())) {
                level.setBlock(pos, io.github.yol17.finalera.registry.ModBlocks.MARIOPTERIS.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(support), true), 2);
            }
        }

        /** Rama recta que sube al final. Devuelve la punta. */
        BlockPos branch(BlockPos from, double angle, int length, int rise) {
            BlockPos last = from;
            for (int i = 1; i <= length; i++) {
                int lift = i > length - rise ? i - (length - rise) : 0;
                BlockPos next = from.offset((int) Math.round(Math.cos(angle) * i), lift, (int) Math.round(Math.sin(angle) * i));
                Direction.Axis axis = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z;
                put(next, axis, wood.get());
                leaf(next.above());
                last = next;
            }
            return last;
        }
    }

    private static boolean replaceable(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES);
    }

    protected abstract int height(RandomSource random);

    protected abstract void grow(Plan plan, int height);

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        WorldGenLevel level = context.level();
        BlockPos base = context.origin();
        BlockState soil = level.getBlockState(base.below());
        if (!(soil.is(BlockTags.DIRT) || soil.is(BlockTags.SAND) || soil.is(BlockTags.TERRACOTTA) || soil.is(net.minecraft.world.level.block.Blocks.PACKED_MUD)) || !level.getFluidState(base).isEmpty()) {
            return false;
        }
        int height = height(context.random());
        for (int y = 0; y <= height + 1; y++) {
            if (!replaceable(level.getBlockState(base.above(y)))) {
                return false;
            }
        }
        // Lugar para que las copas no se fundan en una sola masa.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i <= 2; i++) {
                if (level.getBlockState(base.relative(side, i).above(2)).is(BlockTags.LOGS)) {
                    return false;
                }
            }
        }
        Plan plan = new Plan(level, context.random(), base);
        grow(plan, height);
        // La distancia se mide de hoja en hoja, igual que hace el juego para decidir cuáles se caen.
        Set<BlockPos> pending = new HashSet<>(plan.foliage);
        List<BlockPos> edge = plan.logs;
        for (int distance = 1; distance <= 6 && !edge.isEmpty(); distance++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos from : edge) {
                for (Direction side : Direction.values()) {
                    BlockPos pos = from.relative(side);
                    if (pending.remove(pos) && level.isEmptyBlock(pos)) {
                        level.setBlock(pos, leaves.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, distance), 2);
                        next.add(pos);
                    }
                }
            }
            edge = next;
        }
        return true;
    }
}
