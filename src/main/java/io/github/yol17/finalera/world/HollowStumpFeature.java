package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Tocón hueco. La corteza del árbol de escamas aguantaba más que el centro: en Joggins, Canadá, aparecieron reptiles adentro de varios. */
public class HollowStumpFeature extends Feature<NoneFeatureConfiguration> {
    public HollowStumpFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos base = context.origin();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = base.offset(dx, 0, dz);
                if (!level.getBlockState(pos.below()).is(BlockTags.DIRT) || !level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()) {
                    return false;
                }
            }
        }
        Direction door = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int tall = 3 + random.nextInt(3);
        BlockState bark = ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                boolean open = dx == door.getStepX() && dz == door.getStepZ();
                int height = tall - random.nextInt(3);
                for (int y = open ? 2 : 0; y < height; y++) {
                    if (level.getBlockState(base.offset(dx, y, dz)).canBeReplaced()) {
                        level.setBlock(base.offset(dx, y, dz), bark, 2);
                    }
                }
            }
        }
        level.setBlock(base.below(), Blocks.MUD.defaultBlockState(), 2);
        level.setBlock(base, (random.nextInt(3) == 0 ? ModBlocks.EXUVIA.get() : random.nextBoolean() ? Blocks.FERN : ModBlocks.CLUBMOSS.get()).defaultBlockState(), 2);
        return true;
    }
}
