package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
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

/** Cambia el suelo de cada chunk según el bioma. Solo agrega las dunas y los charcos: el resto del relieve no lo toca. */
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
        io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level.getLevel());
        if (relief != null) {
            ReliefGround.place(level, relief, startX, startZ, random);
            return true;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Dunes dunes = new Dunes(level, startX, startZ);
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                // Dos escalas sumadas: manchas grandes con el borde deshilachado.
                double noise = Biome.BIOME_INFO_NOISE.getValue(x / 26.0, z / 26.0, false) * 0.8
                        + Biome.BIOME_INFO_NOISE.getValue(x / 7.0 + 300.0, z / 7.0, false) * 0.3;
                pos.set(x, floor, z);
                Holder<Biome> biome = level.getBiome(pos.atY(Math.max(top, 63)));
                ledges(level, pos.immutable(), biome, noise, random);
                if (BasinRocks.isBasin(biome)) {
                    BasinRocks.layers(level, biome, x, Math.max(floor, top) - 1, z, random);
                } else if (ModBiomes.isRange(biome)) {
                    BasinRocks.anthracite(level, x, floor - 1, z, random);
                }
                if (floor < top) {
                    if (biome.is(ModBiomes.PANTHALASSA) || biome.is(ModBiomes.CRINOID_SEA) || biome.is(ModBiomes.COAL_LAGOON)) {
                        int deep = biome.is(ModBiomes.PANTHALASSA) ? BasinRocks.trench(level, x, floor, z) : floor;
                        BlockState bed = BasinRocks.seabed(biome, x, z, level.getSeaLevel() - 1 - deep, noise);
                        for (int depth = 0; depth < 3; depth++) {
                            BlockState old = level.getBlockState(pos.set(x, deep - depth, z));
                            if (isSoil(old) || old.is(BlockTags.BASE_STONE_OVERWORLD) || depth == 0 && old.isSolid()) {
                                level.setBlock(pos, bed, 2);
                            }
                        }
                        pos.set(x, deep, z);
                    } else if (isSoil(level.getBlockState(pos))) {
                        level.setBlock(pos, bed(noise), 2);
                    }
                    dropPlants(level, pos);
                    continue;
                }
                int dune = dunes.height(x, z, x - startX, z - startZ, floor, level.getSeaLevel());
                if (dune > 0 || biome.is(ModBiomes.KOKORKOM)) {
                    desert(level, pos, dune, noise, random);
                    continue;
                }
                if (biome.is(ModBiomes.CALAMITES_MARSH) && marsh(level, pos)) {
                    continue;
                }
                if ((biome.is(ModBiomes.WET_FOREST) || biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.KAWAS_COAST)) && flood(level, pos, biome.is(ModBiomes.KAWAS_COAST), biome.is(ModBiomes.COAL_SWAMP))) {
                    continue;
                }
                if (biome.is(ModBiomes.KAWAS_COAST) && floor <= 65 + noise * 3.0 && !isMarsh(x, z) && isSoil(level.getBlockState(pos))) {
                    beach(level, pos, noise, random);
                    dropPlants(level, new BlockPos(x, floor, z));
                    continue;
                }
                // Más arriba de los bosques queda la roca pelada, con tierra solo en los huecos.
                if (ModBiomes.isRange(biome) && (floor > 128 + noise * 16.0 + random.nextInt(4) || isSteep(level, x, floor, z))) {
                    if (floor < 168 + noise * 10.0 && random.nextInt(9) == 0 && isSoil(level.getBlockState(pos))) {
                        level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                        BasinRocks.fold(level, pos.below().immutable(), 11);
                    } else {
                        BasinRocks.fold(level, pos.immutable(), 12);
                    }
                    dropPlants(level, new BlockPos(x, floor, z));
                    continue;
                }
                double shore = noise + (random.nextDouble() - 0.5) * 0.3;
                if (floor <= 62 + random.nextInt(2) && shore < 0.45 && isSoil(level.getBlockState(pos))) {
                    // Barro solo en contacto con el agua; el resto es arena o tierra, con el borde mezclado.
                    // En el bosque inundable no hay arena: la orilla es de barro y musgo.
                    boolean swamp = biome.is(ModBiomes.WET_FOREST) || biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH) || biome.is(ModBiomes.LAST_REFUGE) || ModBiomes.isRange(biome);
                    level.setBlock(pos, (shore > 0.05 ? floor <= 62 ? Blocks.MUD : Blocks.COARSE_DIRT : !swamp ? Blocks.SAND : floor <= 62 ? Blocks.MUD : Blocks.MOSS_BLOCK)
                            .defaultBlockState(), 2);
                    if (shore <= 0.05 && !swamp) {
                        fill(level, pos.below(), 2, Blocks.SAND.defaultBlockState());
                    }
                } else if ((biome.is(ModBiomes.WET_FOREST) || biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.POLAR_FOREST) || biome.is(ModBiomes.KAWAS_FOREST)) && floor > 116 + noise * 14 + random.nextInt(5)) {
                    BlockState rock = noise > 0.35 ? Blocks.ANDESITE.defaultBlockState() : noise < -0.4 ? Blocks.TUFF.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    // Queda tierra en los huecos, donde se agarran las plantas.
                    if (random.nextInt(7) != 0) {
                        fill(level, pos, 4, rock);
                    } else if (isSoil(level.getBlockState(pos))) {
                        level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                    }
                } else if (isSoil(level.getBlockState(pos))) {
                    BlockState ground = biome.is(ModBiomes.BURNT_UPLAND) && EraTrees.burnt(x, z) ? burnt(noise, random)
                            : biome.is(ModBiomes.BURNT_UPLAND) && EraTrees.island(x, z) ? island(noise, random)
                            : biome.is(ModBiomes.COAL_SWAMP) ? swamp(x, z, noise, random) : ground(biome, noise, random);
                    level.setBlock(pos, ground, 2);
                    if (biome.is(ModBiomes.ASH_VALLEY) || biome.is(ModBiomes.FERN_SAVANNA)) {
                        // Se ve en los barrancos.
                        for (int depth = 1; depth < 9; depth++) {
                            BlockPos below = pos.below(depth);
                            BlockState old = level.getBlockState(below);
                            if (isSoil(old) || old.is(BlockTags.BASE_STONE_OVERWORLD)) {
                                level.setBlock(below, biome.is(ModBiomes.ASH_VALLEY) ? ashStrata(below.getY()) : clayStrata(below.getY()), 2);
                            }
                        }
                    }
                    if (ground.is(ModBlocks.GYPSUM.get())) {
                        fill(level, pos.below().immutable(), 2, ground);
                    }
                    if (ground.is(ModBlocks.PEAT.get())) {
                        fill(level, pos.below().immutable(), 2, ground);
                    }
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

    /** Una ladera donde la tierra no se sostiene. */
    private static boolean isSteep(WorldGenLevel level, int x, int floor, int z) {
        int drop = 0;
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            drop = Math.max(drop, floor + 1 - level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x + side.getStepX() * 2, z + side.getStepZ() * 2));
        }
        return drop > 4;
    }

    /** Turba negra donde el agua se queda; tierra con musgo en los bordes de los ríos, que son más altos. */
    private static BlockState swamp(int x, int z, double noise, RandomSource random) {
        double wet = EraTrees.mire(x, z) + noise * 0.2 + (random.nextDouble() - 0.5) * 0.12;
        return (wet > 0.42 ? ModBlocks.PEAT.get() : wet > 0.12 ? Blocks.MUD : wet > -0.12 ? Blocks.MOSS_BLOCK : wet > -0.45 ? Blocks.PODZOL : Blocks.MOSS_BLOCK).defaultBlockState();
    }

    /** Debajo de los aleros el juego deja pasto común: también ahí va el suelo de la época. */
    private static void ledges(WorldGenLevel level, BlockPos surface, Holder<Biome> biome, double noise, RandomSource random) {
        // En la cordillera hay aleros mucho más altos.
        int reach = ModBiomes.isRange(biome) ? Math.max(32, surface.getY() - 58) : 32;
        for (int depth = 2; depth < reach; depth++) {
            BlockPos below = surface.below(depth);
            if (level.getBlockState(below).is(Blocks.GRASS_BLOCK)) {
                level.setBlock(below, biome.is(ModBiomes.KOKORKOM) ? Blocks.SANDSTONE.defaultBlockState() : ground(biome, noise, random), 2);
                dropPlants(level, below);
            }
        }
    }

    /** Arena sobre arenisca. Entre duna y duna asoman la roca y las piedritas que el viento no se lleva. */
    private static void desert(WorldGenLevel level, BlockPos ground, int dune, double noise, RandomSource random) {
        BlockPos base = ground.immutable();
        double patch = noise + (random.nextDouble() - 0.5) * 0.25;
        for (int depth = 0; depth < 7; depth++) {
            BlockPos pos = base.below(depth);
            BlockState state = level.getBlockState(pos);
            if (isSoil(state) || state.is(BlockTags.BASE_STONE_OVERWORLD)) {
                boolean bare = dune == 0 && (patch > 0.42 || patch < -0.5);
                level.setBlock(pos, (depth < 3 && !bare ? Blocks.SAND : depth == 0 && patch < 0.0 ? Blocks.GRAVEL : Blocks.SANDSTONE).defaultBlockState(), 2);
            }
        }
        for (int i = 1; i <= dune; i++) {
            BlockPos pos = base.above(i);
            if (level.getBlockState(pos).canBeReplaced() || level.getBlockState(pos).getBlock() instanceof BushBlock) {
                level.setBlock(pos, Blocks.SAND.defaultBlockState(), 2);
            }
        }
        dropPlants(level, base.above(dune));
    }

    /** El cañaveral: agua hasta la rodilla, islotes de barro y canales más hondos por donde se puede ir en bote. */
    private static boolean marsh(WorldGenLevel level, BlockPos ground) {
        int water = level.getSeaLevel() - 1;
        int above = ground.getY() - water;
        if (above < 0 || above > 7 || !isSoil(level.getBlockState(ground))) {
            return false;
        }
        BlockState cover = level.getBlockState(ground.above());
        if (!cover.isAir() && !(cover.getBlock() instanceof BushBlock)) {
            return false;
        }
        int x = ground.getX();
        int z = ground.getZ();
        double channel = Math.abs(Dunes.noise(x / 38.0 + 40.0, z / 38.0));
        boolean islet = channel > 0.16 && Dunes.noise(x / 9.0 + 900.0, z / 9.0) + Dunes.noise(x / 4.0, z / 4.0 + 900.0) * 0.3 > 0.5;
        int bed = islet ? water + 1 : water - (channel < 0.07 ? 3 : channel < 0.11 ? 2 : 1);
        BlockPos base = ground.immutable();
        for (int y = ground.getY() + 1; y > bed; y--) {
            level.setBlock(base.atY(y), (y > water ? Blocks.AIR : Blocks.WATER).defaultBlockState(), 2);
        }
        BlockState soil = islet && Dunes.noise(x / 5.0, z / 5.0) > 0.0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.MUD.defaultBlockState();
        level.setBlock(base.atY(bed), soil, 2);
        // Una cueva justo abajo vaciaría el agua.
        if (!level.getBlockState(base.atY(bed - 1)).isSolid()) {
            level.setBlock(base.atY(bed - 1), Blocks.MUD.defaultBlockState(), 2);
        }
        return true;
    }

    /** En las zonas bajas el agua queda a ras del suelo, en charcos de un bloque. */
    private static boolean flood(WorldGenLevel level, BlockPos ground, boolean coast, boolean swamp) {
        int water = level.getSeaLevel() - 1;
        int above = ground.getY() - water;
        if (above < 1 || above > (swamp ? 3 : 2) || coast && !isMarsh(ground.getX(), ground.getZ()) || !isSoil(level.getBlockState(ground))) {
            return false;
        }
        double puddle = Dunes.noise(ground.getX() / 13.0 + 500.0, ground.getZ() / 13.0) + Dunes.noise(ground.getX() / 5.0, ground.getZ() / 5.0 + 500.0) * 0.25;
        if (puddle < above * (swamp ? 0.3 : 0.45) - (swamp ? 0.5 : 0.55)) {
            return false;
        }
        BlockState cover = level.getBlockState(ground.above());
        if (!cover.isAir() && !(cover.getBlock() instanceof BushBlock)) {
            return false;
        }
        BlockPos bed = ground.atY(water - 1).immutable();
        if (!level.getBlockState(bed).isSolid()) {
            return false;
        }
        for (int y = ground.getY() + 1; y > water; y--) {
            level.setBlock(bed.atY(y), Blocks.AIR.defaultBlockState(), 2);
        }
        level.setBlock(bed.above(), Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(bed, Blocks.MUD.defaultBlockState(), 2);
        return true;
    }

    /** La costa alterna playas y marismas. */
    private static boolean isMarsh(int x, int z) {
        return Dunes.noise(x / 95.0 + 200.0, z / 95.0) > -0.05;
    }

    /** Arena con bancos de conchillas. */
    private static void beach(WorldGenLevel level, BlockPos ground, double noise, RandomSource random) {
        double patch = noise + (random.nextDouble() - 0.5) * 0.35;
        fill(level, ground.immutable(), 4, Blocks.SAND.defaultBlockState());
        if (patch > 0.3) {
            fill(level, ground.immutable(), 2, ModBlocks.COQUINA.get().defaultBlockState());
        }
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

    static boolean isSoil(BlockState state) {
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

    /** Lo último que queda del pantano. */
    private static BlockState island(double noise, RandomSource random) {
        double patch = noise + (random.nextDouble() - 0.5) * 0.4;
        return (patch > 0.3 ? Blocks.MOSS_BLOCK : patch > 0.0 ? Blocks.PODZOL : patch > -0.35 ? Blocks.MUD : Blocks.ROOTED_DIRT).defaultBlockState();
    }

    /** Ceniza y tierra negra, con algún brote. */
    private static BlockState burnt(double noise, RandomSource random) {
        double patch = noise + (random.nextDouble() - 0.5) * 0.5;
        return (patch > 0.45 ? Blocks.MOSS_BLOCK : patch > -0.05 ? ModBlocks.ASH.get() : patch > -0.4 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState();
    }

    /** Grises, blancos y violetas, como en el Valle de la Luna. */
    static BlockState ashStrata(int y) {
        return (switch (Math.floorMod(y, 11)) {
            case 0, 1 -> Blocks.CALCITE;
            case 4 -> Blocks.CYAN_TERRACOTTA;
            case 7 -> Blocks.LIGHT_GRAY_TERRACOTTA;
            default -> ModBlocks.ASH.get();
        }).defaultBlockState();
    }

    /** Arcillas de colores del oeste de Norteamérica. */
    private static BlockState clayStrata(int y) {
        return (switch (Math.floorMod(y, 9)) {
            case 0, 1 -> Blocks.LIGHT_GRAY_TERRACOTTA;
            case 3 -> Blocks.PINK_TERRACOTTA;
            case 4 -> Blocks.RED_TERRACOTTA;
            case 6 -> Blocks.GREEN_TERRACOTTA;
            default -> Blocks.WHITE_TERRACOTTA;
        }).defaultBlockState();
    }

    private static BlockState ground(Holder<Biome> biome, double noise, RandomSource random) {
        double patch = noise + (random.nextDouble() - 0.5) * 0.3;
        if (biome.is(ModBiomes.RED_PLAIN)) {
            return (patch < -0.45 ? Blocks.TERRACOTTA : patch < -0.2 ? Blocks.RED_SAND : patch < -0.06 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK)
                    .defaultBlockState();
        }
        if (biome.is(ModBiomes.BURNT_UPLAND)) {
            // Barro de pantano seco. Faltaban unos 240 millones de años para el pasto.
            return (patch > 0.5 ? Blocks.PODZOL : patch > 0.28 ? Blocks.COARSE_DIRT : patch > -0.3 ? Blocks.PACKED_MUD : patch > -0.5 ? Blocks.MUD : Blocks.COARSE_DIRT)
                    .defaultBlockState();
        }
        if (biome.is(ModBiomes.ASH_VALLEY)) {
            return (patch > 0.12 ? Blocks.GRASS_BLOCK : patch > -0.05 ? Blocks.COARSE_DIRT : patch > -0.45 ? ModBlocks.ASH.get() : patch > -0.6 ? Blocks.CYAN_TERRACOTTA
                    : Blocks.CALCITE).defaultBlockState();
        }
        if (biome.is(ModBiomes.GYPSUM_FLATS)) {
            return (patch > 0.38 ? ModBlocks.GYPSUM.get() : patch > 0.22 ? Blocks.WHITE_TERRACOTTA : patch > -0.05 ? Blocks.TERRACOTTA : patch > -0.3 ? Blocks.RED_SAND
                    : patch > -0.4 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
        }
        if (biome.is(ModBiomes.POLAR_FOREST)) {
            return (patch > 0.4 ? Blocks.MOSS_BLOCK : patch > -0.1 ? Blocks.PODZOL : patch > -0.55 ? Blocks.GRASS_BLOCK : Blocks.COARSE_DIRT).defaultBlockState();
        }
        if (biome.is(ModBiomes.FERN_SAVANNA)) {
            return (patch < -0.6 ? Blocks.COARSE_DIRT : patch > 0.62 ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
        }
        if (ModBiomes.isRange(biome)) {
            return (patch > 0.45 ? Blocks.MOSS_BLOCK : patch > -0.1 ? Blocks.PODZOL : patch > -0.45 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT).defaultBlockState();
        }
        if (biome.is(ModBiomes.LAST_REFUGE)) {
            return (patch > 0.3 ? Blocks.MOSS_BLOCK : patch > -0.05 ? Blocks.PODZOL : patch > -0.5 ? Blocks.ROOTED_DIRT : Blocks.MUD).defaultBlockState();
        }
        if (biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH)) {
            return patch < -0.38 ? ModBlocks.PEAT.get().defaultBlockState()
                    : (patch > 0.28 ? Blocks.MOSS_BLOCK : patch > 0.0 ? Blocks.MUD : patch > -0.2 ? Blocks.PODZOL : Blocks.MOSS_BLOCK).defaultBlockState();
        }
        if (biome.is(ModBiomes.KAWAS_COAST)) {
            return (patch > 0.5 ? Blocks.MOSS_BLOCK : patch < -0.6 ? Blocks.SAND : patch < -0.45 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
        }
        if (biome.is(ModBiomes.WET_FOREST) || biome.is(ModBiomes.KAWAS_FOREST)) {
            return (patch > 0.32 ? Blocks.MOSS_BLOCK : patch > -0.05 ? Blocks.GRASS_BLOCK : patch > -0.55 ? Blocks.PODZOL : Blocks.COARSE_DIRT)
                    .defaultBlockState();
        }
        if (biome.is(ModBiomes.CRINOID_SEA) || biome.is(ModBiomes.PANTHALASSA) || biome.is(ModBiomes.COAL_LAGOON)) {
            return (patch < -0.3 ? Blocks.COARSE_DIRT : patch > 0.3 ? Blocks.PODZOL : Blocks.MOSS_BLOCK).defaultBlockState();
        }
        return (patch < -0.45 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
    }
}
