package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.CrinoidBlock;
import io.github.yol17.finalera.block.SeabedBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * El fondo del mar del Carbonífero. Según el lugar es un arrecife de algas y esponjas, un banco de conchas o una pradera
 * de lirios de mar. Donde ya no llega la luz no hay algas ni arrecifes.
 */
public class SeaGardenFeature extends Feature<NoneFeatureConfiguration> {
    /** Hasta qué profundidad crecen las algas. */
    private static final int LIGHT = 26;
    /** Desde acá casi no queda oxígeno: solo esponjas y algún lirio. */
    private static final int ABYSS = 34;

    public SeaGardenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = context.origin();
        BlockPos floor = floor(level, center.getX(), center.getZ());
        if (depth(level, floor) < 3) {
            return false;
        }
        int down = level.getSeaLevel() - floor.getY();
        boolean dark = down > LIGHT;
        boolean abyss = down > ABYSS;
        // Cada fondo ocupa una zona entera, con el borde mezclado: un arrecife, una pradera de lirios o un banco de conchas.
        double zone = Dunes.noise(center.getX() / 44.0 + 230.0, center.getZ() / 44.0) + (random.nextDouble() - 0.5) * 0.5;
        boolean reef = !dark && zone > 0.22 && down > 5;
        boolean shells = !reef && zone < -0.18;
        int reach = reef ? 5 + random.nextInt(4) : 4 + random.nextInt(3);
        if (reef) {
            mound(level, random, center, reach);
        }
        int placed = 0;
        for (int i = 0; i < reach * (reef ? 22 : abyss ? 3 : dark ? 7 : shells ? 13 : 19); i++) {
            BlockPos pos = floor(level, center.getX() + random.nextInt(reach * 2 + 1) - reach, center.getZ() + random.nextInt(reach * 2 + 1) - reach);
            int room = depth(level, pos);
            if (room < 2 || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                continue;
            }
            Block small = reef ? onReef(random) : abyss ? random.nextInt(4) > 0 ? ModBlocks.GLASS_SPONGE.get() : null : dark && random.nextInt(3) == 0 ? ModBlocks.GLASS_SPONGE.get()
                    : shells ? onShells(random) : random.nextInt(9) == 0 ? ModBlocks.BRACHIOPODS.get() : null;
            if (small != null) {
                level.setBlock(pos, small.defaultBlockState().setValue(SeabedBlock.WATERLOGGED, true), 2);
            } else {
                double kind = Dunes.noise(pos.getX() / 21.0 + 610.0, pos.getZ() / 21.0) + (random.nextDouble() - 0.5) * 0.25;
                int tone = kind > 0.38 ? 1 : kind < -0.42 ? 2 : 0;
                int tall = Math.min(room - 1, 1 + random.nextInt(random.nextInt(4) == 0 ? 5 : 3));
                for (int y = 0; y < tall; y++) {
                    level.setBlock(pos.above(y), ModBlocks.CRINOID.get().defaultBlockState().setValue(CrinoidBlock.WATERLOGGED, true).setValue(CrinoidBlock.CROWN, y == tall - 1).setValue(CrinoidBlock.TONE, tone), 2);
                }
            }
            placed++;
        }
        return placed > 0;
    }

    /** Nulo quiere decir lirio. En estos arrecifes mandaban las algas: los corales eran pocos y vivían sueltos. */
    private static Block onReef(RandomSource random) {
        int pick = random.nextInt(20);
        return pick < 10 ? ModBlocks.PHYLLOID_ALGAE.get() : pick < 12 ? ModBlocks.SYRINGOPORA.get() : pick < 13 ? ModBlocks.HORN_CORAL.get() : pick < 16 ? ModBlocks.BRYOZOAN.get() : pick < 17 ? ModBlocks.SEA_URCHIN.get()
                : pick < 18 ? ModBlocks.BRACHIOPODS.get() : null;
    }

    private static Block onShells(RandomSource random) {
        int pick = random.nextInt(20);
        return pick < 10 ? ModBlocks.BRACHIOPODS.get() : pick < 13 ? ModBlocks.HORN_CORAL.get() : pick < 16 ? ModBlocks.SEA_URCHIN.get() : pick < 17 ? ModBlocks.SYRINGOPORA.get() : pick < 19 ? ModBlocks.BRYOZOAN.get() : null;
    }

    /** Un montículo de caliza con esponjas de piedra. Deja siempre agua arriba para nadar. */
    private static void mound(WorldGenLevel level, RandomSource random, BlockPos center, int reach) {
        double tall = 2.5 + random.nextDouble() * 4.0;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.sqrt(dx * dx + dz * dz) / (reach + 0.5);
                BlockPos pos = floor(level, center.getX() + dx, center.getZ() + dz);
                int rise = Math.min((int) Math.round(tall * (1.0 - far * far) + random.nextDouble() * 0.8 - 0.4), depth(level, pos) - 4);
                for (int y = -1; y < rise; y++) {
                    int pick = random.nextInt(12);
                    BlockState stone = (pick < 8 ? ModBlocks.FUSULINID_LIMESTONE.get() : pick < 11 ? ModBlocks.CHAETETID.get() : Blocks.CALCITE).defaultBlockState();
                    level.setBlock(pos.above(y), stone, Block.UPDATE_CLIENTS);
                }
                // Alguna esponja asoma en columna.
                if (rise > 0 && depth(level, pos.above(rise)) > 5 && random.nextInt(16) == 0) {
                    for (int y = 0; y < 1 + random.nextInt(2); y++) {
                        level.setBlock(pos.above(rise + y), ModBlocks.CHAETETID.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static BlockPos floor(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
        // Lo que ya está plantado no es suelo, pero el mapa de alturas puede contarlo.
        while (level.getBlockState(pos.below()).getBlock() instanceof CrinoidBlock || level.getBlockState(pos.below()).getBlock() instanceof SeabedBlock) {
            pos = pos.below();
        }
        return pos;
    }

    private static int depth(WorldGenLevel level, BlockPos pos) {
        int water = 0;
        while (water < 12 && level.getBlockState(pos.above(water)).is(Blocks.WATER)) {
            water++;
        }
        return water;
    }
}
