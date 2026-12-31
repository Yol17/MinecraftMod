package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Raro: huesos tapados por la turba, con un hueco chico donde creció vivianita. Ahí nunca llegó la luz, así que sigue transparente
 * hasta que alguien la destapa.
 */
public class BuriedBonesFeature extends Feature<NoneFeatureConfiguration> {
    public BuriedBonesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        for (TitanField field : TitanSites.fields(context.level().getLevel())) {
            if (field.far(context.origin().getX(), context.origin().getZ()) < field.end() + 8.0) {
                return false;
            }
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        // Unos cuantos intentos bien adentro del chunk: la turba está en manchones.
        for (int i = 0; i < 12; i++) {
            int x = (context.origin().getX() & ~15) + 4 + random.nextInt(8);
            int z = (context.origin().getZ() & ~15) + 4 + random.nextInt(8);
            BlockPos top = new BlockPos(x, CaveRoof.ground(level, x, z), z);
            if (level.getBlockState(top).is(ModBlocks.PEAT.get()) && bury(level, random, top)) {
                return true;
            }
        }
        return false;
    }

    /** {@code top} es el bloque de turba de arriba de todo. No hace nada si alguna pared quedaría abierta o con agua. */
    public static boolean bury(WorldGenLevel level, RandomSource random, BlockPos top) {
        int cover = 2 + random.nextInt(2);
        int length = 2 + random.nextInt(2);
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos start = top.below(cover);
        for (int i = -1; i <= length; i++) {
            for (int side = -1; side <= 1; side++) {
                for (int y = -1; y <= cover; y++) {
                    BlockPos pos = start.relative(way, i).relative(way.getClockWise(), side).above(y);
                    boolean inside = i >= 0 && i < length && side == 0;
                    // Las esquinas no importan, y arriba de todo solo tiene que estar tapado el hueco.
                    if ((inside || y < cover) && !level.getBlockState(pos).isSolidRender(level, pos)) {
                        return false;
                    }
                }
            }
        }
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
        int crystal = random.nextInt(length);
        for (int i = 0; i < length; i++) {
            BlockPos hollow = start.relative(way, i);
            for (int y = 1; y <= cover; y++) {
                level.setBlock(hollow.above(y), ModBlocks.PEAT.get().defaultBlockState(), 2);
            }
            level.setBlock(hollow.below(), bone, 2);
            boolean grows = i == crystal || random.nextInt(3) == 0;
            level.setBlock(hollow, grows ? ModBlocks.VIVIANITE.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        return true;
    }
}
