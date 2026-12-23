package io.github.yol17.finalera.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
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
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                // Dos escalas sumadas: manchas grandes con el borde deshilachado.
                double noise = Biome.BIOME_INFO_NOISE.getValue(x / 26.0, z / 26.0, false) * 0.8
                        + Biome.BIOME_INFO_NOISE.getValue(x / 7.0 + 300.0, z / 7.0, false) * 0.3;
                pos.set(x, floor, z);
                Holder<Biome> biome = level.getBiome(pos.atY(Math.max(top, 63)));
                if (floor < top) {
                    if (isSoil(level.getBlockState(pos))) {
                        level.setBlock(pos, bed(noise), 2);
                    }
                    dropPlants(level, pos);
                    continue;
                }
                double shore = noise + (random.nextDouble() - 0.5) * 0.3;
                if (floor <= 62 + random.nextInt(2) && shore < 0.45 && isSoil(level.getBlockState(pos))) {
                    // Barro solo en contacto con el agua; el resto es arena o tierra, con el borde mezclado.
                    level.setBlock(pos, (shore > 0.05 ? floor <= 62 ? Blocks.MUD : Blocks.COARSE_DIRT : Blocks.SAND).defaultBlockState(), 2);
                    if (shore <= 0.05) {
                        fill(level, pos.below(), 2, Blocks.SAND.defaultBlockState());
                    }
                } else if (biome.is(ModBiomes.WET_FOREST) && floor > 116 + noise * 14 + random.nextInt(5)) {
                    BlockState rock = noise > 0.35 ? Blocks.ANDESITE.defaultBlockState() : noise < -0.4 ? Blocks.TUFF.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    // Queda tierra en los huecos, donde se agarran las plantas.
                    if (random.nextInt(7) != 0) {
                        fill(level, pos, 4, rock);
                    } else if (isSoil(level.getBlockState(pos))) {
                        level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                    }
                } else if (isSoil(level.getBlockState(pos))) {
                    BlockState ground = ground(biome, noise, random);
                    level.setBlock(pos, ground, 2);
                    if (biome.is(ModBiomes.RED_PLAIN)) {
                        for (int depth = 1; depth < 5; depth++) {
                            BlockPos below = pos.below(depth);
                            if (isSoil(level.getBlockState(below))) {
                                level.setBlock(below, strata(below.getY()), 2);
                            }
                        }
                    }
                }
                dropPlants(level, new BlockPos(x, floor, z));
            }
        }
        return true;
    }

    /** Un chunk vecino pudo plantar acá antes de que cambiara el suelo: saca lo que ya no tiene dónde crecer. */
    private static void dropPlants(WorldGenLevel level, BlockPos ground) {
        for (int i = 1; i <= 2; i++) {
            BlockPos above = ground.above(i);
            BlockState plant = level.getBlockState(above);
            if (plant.getBlock() instanceof BushBlock && !plant.canSurvive(level, above)) {
                level.setBlock(above, plant.getFluidState().createLegacyBlock(), 2);
            }
        }
    }

    private static boolean isSoil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL);
    }

    private static void fill(WorldGenLevel level, BlockPos top, int depth, BlockState state) {
        for (int i = 0; i < depth; i++) {
            if (isSoil(level.getBlockState(top.below(i)))) {
                level.setBlock(top.below(i), state, 2);
            }
        }
    }

    /** Fondo del agua. */
    private static BlockState bed(double noise) {
        return (noise > 0.4 ? Blocks.CLAY : noise > 0.0 ? Blocks.SAND : noise > -0.4 ? Blocks.MUD : Blocks.GRAVEL).defaultBlockState();
    }

    /** Capas de arcilla que se ven en los barrancos. */
    private static BlockState strata(int y) {
        return switch (Math.floorMod(y, 7)) {
            case 0 -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
            case 1, 2 -> Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            case 4 -> Blocks.RED_TERRACOTTA.defaultBlockState();
            default -> Blocks.TERRACOTTA.defaultBlockState();
        };
    }

    private static BlockState ground(Holder<Biome> biome, double noise, RandomSource random) {
        double patch = noise + (random.nextDouble() - 0.5) * 0.3;
        if (biome.is(ModBiomes.RED_PLAIN)) {
            return (patch < -0.45 ? Blocks.TERRACOTTA : patch < -0.2 ? Blocks.RED_SAND : patch < -0.06 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK)
                    .defaultBlockState();
        }
        if (biome.is(ModBiomes.WET_FOREST)) {
            return (patch > 0.32 ? Blocks.MOSS_BLOCK : patch > -0.05 ? Blocks.GRASS_BLOCK : patch > -0.55 ? Blocks.PODZOL : Blocks.COARSE_DIRT)
                    .defaultBlockState();
        }
        return (patch < -0.45 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
    }
}
