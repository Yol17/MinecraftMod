package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/** Osamenta de un gigante, con hallazgos para el pincel alrededor. */
public class CarcassFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "archaeology/carcass"));

    public CarcassFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos start = context.origin();
        Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = along.getClockWise();
        int length = 9 + random.nextInt(4);
        for (int i = 0; i <= length; i += 3) {
            BlockPos check = start.relative(along, i);
            int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, check.getX(), check.getZ());
            if (Math.abs(height - start.getY()) > 1 || !level.getFluidState(check.atY(height - 1)).isEmpty()) {
                return false;
            }
        }
        BlockState spine = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along.getAxis());
        BlockState across = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis());
        BlockState up = Blocks.BONE_BLOCK.defaultBlockState();
        for (int i = 0; i < length; i++) {
            BlockPos pos = start.relative(along, i);
            boolean ribs = i >= 3 && i <= length - 3;
            // El lomo asoma arriba de las costillas y se hunde hacia la cola.
            bone(level, pos.above(ribs ? 2 : i < 3 ? 1 : 0), spine, random, 12);
            if (ribs && i % 2 == 1) {
                for (int s = -1; s <= 1; s += 2) {
                    bone(level, pos.relative(side, s).above(2), across, random, 9);
                    bone(level, pos.relative(side, s * 2).above(1), up, random, 6);
                    bone(level, pos.relative(side, s * 2), up, random, 5);
                }
            }
        }
        // Cráneo.
        BlockPos skull = start.relative(along, -1);
        bone(level, skull, spine, random, 100);
        bone(level, skull.above(), spine, random, 100);
        bone(level, skull.relative(along, -1), spine, random, 100);
        int finds = 3 + random.nextInt(3);
        for (int i = 0; i < finds; i++) {
            BlockPos spot = start.relative(along, random.nextInt(length)).relative(side, random.nextInt(5) - 2);
            BlockPos ground = spot.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX(), spot.getZ()) - 1);
            if (level.getBlockState(ground).is(Blocks.BONE_BLOCK)) {
                ground = spot.atY(start.getY() - 1);
            }
            bury(level, ground, random);
        }
        return true;
    }

    /** Deja un hallazgo para el pincel en ese bloque. */
    static void bury(WorldGenLevel level, BlockPos ground, RandomSource random) {
        boolean sandy = level.getBlockState(ground).is(BlockTags.SAND) || level.getBlockState(ground).is(Blocks.SANDSTONE);
        level.setBlock(ground, (sandy ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL).defaultBlockState(), 2);
        if (!level.getBlockState(ground.below()).isSolid()) {
            level.setBlock(ground.below(), Blocks.STONE.defaultBlockState(), 2);
        }
        if (level.getBlockEntity(ground) instanceof BrushableBlockEntity find) {
            find.setLootTable(LOOT, random.nextLong());
        }
    }

    /** Falta alguna pieza de vez en cuando: una de cada "missing". */
    private static void bone(WorldGenLevel level, BlockPos pos, BlockState state, RandomSource random, int missing) {
        if (random.nextInt(missing) != 0 && (level.isEmptyBlock(pos) || level.getBlockState(pos).canBeReplaced())) {
            level.setBlock(pos, state, 2);
        }
    }
}
