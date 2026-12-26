package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.CrinoidBlock;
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

/** Pradera de lirios de mar; a veces sobre un montículo de caliza con esponjas, como los arrecifes de entonces. */
public class SeaGardenFeature extends Feature<NoneFeatureConfiguration> {
    public SeaGardenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = context.origin();
        if (depth(level, floor(level, center.getX(), center.getZ())) < 5) {
            return false;
        }
        boolean reef = random.nextInt(3) == 0;
        int reach = 4 + random.nextInt(3);
        if (reef) {
            mound(level, random, center, reach);
        }
        int placed = 0;
        for (int i = 0; i < reach * 14; i++) {
            BlockPos pos = floor(level, center.getX() + random.nextInt(reach * 2 + 1) - reach, center.getZ() + random.nextInt(reach * 2 + 1) - reach);
            int room = depth(level, pos);
            if (room < 3 || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                continue;
            }
            if (reef && random.nextInt(14) == 0) {
                level.setBlock(pos, Blocks.WET_SPONGE.defaultBlockState(), 2);
                continue;
            }
            int tall = Math.min(room - 1, 1 + random.nextInt(random.nextInt(4) == 0 ? 5 : 3));
            for (int y = 0; y < tall; y++) {
                level.setBlock(pos.above(y), ModBlocks.CRINOID.get().defaultBlockState().setValue(CrinoidBlock.WATERLOGGED, true).setValue(CrinoidBlock.CROWN, y == tall - 1), 2);
            }
            placed++;
        }
        return placed > 0;
    }

    private static void mound(WorldGenLevel level, RandomSource random, BlockPos center, int reach) {
        double tall = 2.0 + random.nextDouble() * 2.5;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double far = Math.sqrt(dx * dx + dz * dz) / (reach + 0.5);
                int rise = (int) Math.round(tall * (1.0 - far * far) + random.nextDouble() * 0.6 - 0.3);
                BlockPos pos = floor(level, center.getX() + dx, center.getZ() + dz);
                rise = Math.min(rise, depth(level, pos) - 4);
                for (int y = -1; y < rise; y++) {
                    int pick = random.nextInt(10);
                    BlockState stone = (pick < 5 ? Blocks.CALCITE : pick < 8 ? Blocks.DIORITE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
                    level.setBlock(pos.above(y), stone, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static BlockPos floor(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
        // Los lirios ya puestos no son suelo, pero el mapa de alturas puede contarlos.
        while (level.getBlockState(pos.below()).is(ModBlocks.CRINOID.get())) {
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
