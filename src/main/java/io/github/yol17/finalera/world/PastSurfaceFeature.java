package io.github.yol17.finalera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Cambia el suelo de cada chunk según el bioma, sin tocar la forma del terreno. */
public class PastSurfaceFeature extends Feature<NoneFeatureConfiguration> {
    public PastSurfaceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int startX = context.origin().getX() & ~15;
        int startZ = context.origin().getZ() & ~15;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                pos.set(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z);
                BlockState current = level.getBlockState(pos);
                if (!current.getFluidState().isEmpty() || current.isAir()) {
                    continue;
                }
                double noise = Biome.BIOME_INFO_NOISE.getValue(x / 24.0, z / 24.0, false);
                Holder<Biome> biome = level.getBiome(pos);
                if (biome.is(ModBiomes.HIGHLANDS) && pos.getY() > 112 + noise * 14 + random.nextInt(4)) {
                    BlockState rock = noise > 0.35 ? Blocks.ANDESITE.defaultBlockState() : noise < -0.4 ? Blocks.TUFF.defaultBlockState()
                            : random.nextInt(6) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    for (int depth = 0; depth < 4; depth++) {
                        if (level.getBlockState(pos).is(BlockTags.DIRT)) {
                            level.setBlock(pos, rock.is(Blocks.GRAVEL) && depth > 0 ? Blocks.STONE.defaultBlockState() : rock, 2);
                        }
                        pos.move(0, -1, 0);
                    }
                } else if (current.is(BlockTags.DIRT)) {
                    level.setBlock(pos, ground(biome, noise, random), 2);
                }
            }
        }
        return true;
    }

    private static BlockState ground(Holder<Biome> biome, double noise, RandomSource random) {
        if (biome.is(ModBiomes.DRY_PLAINS)) {
            // Manchones grandes de tierra pelada, con el borde apenas irregular.
            double patch = noise + (random.nextDouble() - 0.5) * 0.12;
            if (patch < -0.55) {
                return Blocks.GRAVEL.defaultBlockState();
            }
            return patch < -0.12 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (noise > 0.3) {
            return Blocks.MOSS_BLOCK.defaultBlockState();
        }
        return noise < -0.5 || random.nextInt(14) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState();
    }
}
