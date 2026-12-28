package io.github.yol17.finalera.world;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Palmeras o helechos altos, finos, en grupitos de una a tres, todas de distinta altura. */
public class PalmFeature extends Feature<NoneFeatureConfiguration> {
    private final Supplier<? extends Block> trunk;
    private final Supplier<? extends Block> crown;

    public PalmFeature(Supplier<? extends Block> trunk, Supplier<? extends Block> crown) {
        super(NoneFeatureConfiguration.CODEC);
        this.trunk = trunk;
        this.crown = crown;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        if (!EraTrees.canLiveIn(context.level(), context.origin())) {
            return false;
        }
        RandomSource random = context.random();
        int palms = 1 + random.nextInt(3);
        boolean placed = grow(context.level(), context.origin(), 6 + random.nextInt(5));
        for (int i = 1; i < palms; i++) {
            int side = random.nextInt(4);
            int far = 2 + random.nextInt(2);
            int off = random.nextInt(3) - 1;
            BlockPos near = context.origin().offset(side == 0 ? far : side == 1 ? -far : off, 0, side == 2 ? far : side == 3 ? -far : off);
            near = near.atY(context.level().getHeight(Heightmap.Types.OCEAN_FLOOR, near.getX(), near.getZ()));
            placed |= grow(context.level(), near, 3 + random.nextInt(5));
        }
        return placed;
    }

    private boolean grow(WorldGenLevel level, BlockPos base, int height) {
        BlockState soil = level.getBlockState(base.below());
        if (!(soil.is(BlockTags.DIRT) || soil.is(BlockTags.SAND)) || !level.getFluidState(base).isEmpty()) {
            return false;
        }
        for (int y = 0; y <= height; y++) {
            if (!level.getBlockState(base.above(y)).canBeReplaced()) {
                return false;
            }
        }
        for (int y = 0; y < height; y++) {
            level.setBlock(base.above(y), trunk.get().defaultBlockState(), 2);
        }
        level.setBlock(base.above(height), crown.get().defaultBlockState(), 2);
        return true;
    }
}
