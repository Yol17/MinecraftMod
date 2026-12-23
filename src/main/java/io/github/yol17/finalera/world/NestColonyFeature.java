package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Colonia de nidos de titanosaurio, como la de Auca Mahuevo. */
public class NestColonyFeature extends Feature<NoneFeatureConfiguration> {
    public NestColonyFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int placed = 0;
        for (int i = 0; i < 14 && placed < 8; i++) {
            BlockPos nest = HerdFeature.ground(level, context.origin().offset(random.nextInt(19) - 9, 0, random.nextInt(19) - 9));
            if (nest != null && level.isEmptyBlock(nest) && !level.getBlockState(nest.north()).is(ModBlocks.NEST.get())) {
                level.setBlock(nest, ModBlocks.NEST.get().defaultBlockState().setValue(NestBlock.SPECIES, Species.PATAGOTITAN)
                        .setValue(NestBlock.EGGS, random.nextInt(4)), 2);
                placed++;
            }
        }
        return placed > 0;
    }
}
