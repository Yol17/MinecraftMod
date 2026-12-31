package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Las rocas del Carbonífero: las capas repetidas de la cuenca, los pliegues de la cordillera y el fondo del mar según la hondura. */
public final class BasinRocks {
    private static final int DEEPEST = 22;
    private static final int CYCLE = 16;

    /** El pantano, el mar playo que lo tapaba y lo que quedó cinco millones de años después. */
    static boolean isBasin(Holder<Biome> biome) {
        return biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH) || biome.is(ModBiomes.COAL_LAGOON) || biome.is(ModBiomes.CRINOID_SEA)
                || biome.is(ModBiomes.BURNT_UPLAND) || biome.is(ModBiomes.LAST_REFUGE) || biome.is(ModBiomes.TIDAL_SHORE);
    }

    /** Cuánto suben o bajan las capas en ese lugar. */
    static int sway(int x, int z) {
        return (int) Math.round(Dunes.noise(x / 110.0 + 60.0, z / 110.0) * 4.0 + Dunes.noise(x / 31.0, z / 31.0 + 60.0));
    }

    /**
     * Ciclotemas. Cada vuelta cuenta lo mismo: ríos (arenisca), pantano (arcilla y carbón), mar hondo sin oxígeno (lutita negra)
     * y mar claro (caliza). Pasaba cada vez que crecía y se achicaba el hielo del sur.
     */
    static void layers(WorldGenLevel level, Holder<Biome> biome, int x, int top, int z, RandomSource random) {
        int sway = sway(x, z);
        boolean seam = Dunes.noise(x / 24.0 - 800.0, z / 24.0) > -0.25;
        // Donde la veta se prendió fuego, la roca de arriba se coció como un ladrillo.
        boolean baked = seam && biome.is(ModBiomes.BURNT_UPLAND) && Dunes.noise(x / 46.0 + 1500.0, z / 46.0) + Dunes.noise(x / 9.0, z / 9.0 + 1500.0) * 0.2 > 0.42;
        long seed = level.getSeed();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top; y >= DEEPEST; y--) {
            int step = Math.floorMod(y + sway, CYCLE);
            BlockState rock = baked && step > 7 && step < 13 ? ModBlocks.CLINKER.get().defaultBlockState() : switch (step) {
                case 0, 1, 2 -> Blocks.SANDSTONE.defaultBlockState();
                case 6 -> Blocks.CLAY.defaultBlockState();
                case 7 -> seam && random.nextInt(5) < 2 ? (random.nextInt(16) == 0 ? ModBlocks.PYRITE_ORE.get() : Blocks.COAL_ORE).defaultBlockState() : shale(seed, x, y, z);
                case 8, 9 -> shale(seed, x, y, z);
                case 10, 11 -> ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState();
                default -> null;
            };
            if (rock != null && level.getBlockState(pos.set(x, y, z)).is(Blocks.STONE)) {
                level.setBlock(pos, rock, 2);
            }
        }
    }

    /**
     * Lutita, con bochas de siderita sueltas. Se juntan en manchones, porque crecían donde el barro tenía más hierro, pero cada una
     * cae donde quiere: sin filas ni dibujos.
     */
    public static BlockState shale(long seed, int x, int y, int z) {
        long roll = net.minecraft.util.Mth.getSeed(x, y, z) ^ seed;
        roll = (roll ^ roll >>> 29) * 0x9E3779B97F4A7C15L;
        roll = (roll ^ roll >>> 31) * 0xBF58476D1CE4E5B9L;
        double rich = Dunes.noise(x / 11.0 + y * 0.35 + 2300.0, z / 11.0 - y * 0.2);
        double chance = rich > 0.3 ? 0.10 : 0.004;
        return ((roll >>> 11) * 0x1.0p-53 < chance ? ModBlocks.SIDERITE_NODULE : ModBlocks.BLACK_SHALE).get().defaultBlockState();
    }

    /** Las mismas vetas de la cuenca, dobladas y apretadas hasta volverse antracita. Siguen el pliegue de la roca. */
    static void anthracite(WorldGenLevel level, int x, int top, int z, RandomSource random) {
        if (Dunes.noise(x / 21.0 + 1900.0, z / 21.0) < 0.35) {
            return;
        }
        double bend = bend(x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Math.min(top, 170); y >= 0; y--) {
            if (Math.floorMod((int) Math.floor(y * 0.8 + bend), 30) == 9 && random.nextInt(5) < 3 && level.getBlockState(pos.set(x, y, z)).is(Blocks.STONE)) {
                level.setBlock(pos, (random.nextInt(18) == 0 ? ModBlocks.IRIDESCENT_ANTHRACITE : ModBlocks.ANTHRACITE_ORE).get().defaultBlockState(), 2);
            }
        }
    }

    static double bend(int x, int z) {
        return Math.sin(z / 17.0 + Dunes.noise(x / 90.0, z / 90.0 + 700.0) * 2.5) * 9.0 + Dunes.noise(x / 40.0 + 700.0, z / 40.0) * 4.0;
    }

    /** En la cordillera las capas no están acostadas: el choque las dobló. */
    static BlockState folded(int x, int y, int z) {
        double fold = y * 0.8 + bend(x, z);
        return (switch (Math.floorMod((int) Math.floor(fold), 15)) {
            case 0, 1, 2 -> Blocks.TUFF;
            case 5 -> Blocks.CALCITE;
            case 6, 7 -> Blocks.ANDESITE;
            case 11, 12 -> Blocks.GRANITE;
            default -> Blocks.STONE;
        }).defaultBlockState();
    }

    /** En el relieve nuevo son bancos gruesos, inclinados todos para el mismo lado y con pliegues anchos: los empujó el choque. */
    static BlockState folded(int x, int y, int z, double spine) {
        double dip = y * 0.75 + spine * 0.62 + x * 0.17 + Dunes.noise(x / 95.0, z / 95.0 + 40.0) * 24.0 + Dunes.noise(x / 31.0 + 9.0, z / 31.0) * 4.0;
        // El límite entre un banco y otro no es una raya.
        double at = dip + (Math.floorMod(x * 31 + y * 17 + z * 57, 7) - 3) * 0.35;
        double part = at * 1.3 - Math.floor(at * 1.3 / 58.0) * 58.0;
        // Las vetas de cuarzo y calcita aparecen y se cortan.
        if (part > 27.0 && part < 28.4 && Dunes.noise(x / 13.0 + 70.0, z / 13.0 + y / 9.0) > 0.12) {
            return Blocks.CALCITE.defaultBlockState();
        }
        return (part < 11.0 ? Blocks.TUFF : part < 24.0 ? Blocks.STONE : part < 34.0 ? Blocks.ANDESITE : part < 47.0 ? Blocks.STONE : part < 51.0 ? Blocks.GRANITE : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
    }

    /** Viste la roca que asoma, también en las paredes. */
    static void fold(WorldGenLevel level, BlockPos top, int depth) {
        for (int i = 0; i < depth; i++) {
            BlockPos pos = top.below(i);
            BlockState old = level.getBlockState(pos);
            if (PastSurfaceFeature.isSoil(old) || old.is(Blocks.STONE)) {
                level.setBlock(pos, folded(pos.getX(), pos.getY(), pos.getZ()), 2);
            }
        }
    }

    /** Mar adentro el fondo sigue bajando. Devuelve la altura nueva del suelo. */
    static int trench(WorldGenLevel level, int x, int floor, int z) {
        Climate.Sampler climate = level.getLevel().getChunkSource().randomState().sampler();
        double offshore = -climate.continentalness().compute(new DensityFunction.SinglePointContext(x, 0, z));
        double open = Mth.clamp((offshore - 0.60) / 0.22, 0.0, 1.0);
        int cut = (int) Math.round(open * open * (3.0 - 2.0 * open) * (13.0 + Dunes.noise(x / 75.0 + 5.0, z / 75.0) * 7.0 + Dunes.noise(x / 19.0, z / 19.0 + 5.0) * 1.5));
        if (cut <= 0) {
            return floor;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = floor; y > floor - cut; y--) {
            level.setBlock(pos.set(x, y, z), Blocks.WATER.defaultBlockState(), 2);
        }
        // Tapa las cuevas que quedaron justo abajo.
        for (int y = floor - cut; y > floor - cut - 4; y--) {
            if (!level.getBlockState(pos.set(x, y, z)).isSolid()) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
        }
        return floor - cut;
    }

    /** Cuanto más hondo, más fino y más oscuro: arena de cal, banco de conchas, barro y, donde ya no hay oxígeno, lutita negra. */
    static BlockState seabed(Holder<Biome> biome, int x, int z, int depth, double noise) {
        double broad = Dunes.noise(x / 58.0 + 410.0, z / 58.0) + noise * 0.3;
        if (biome.is(ModBiomes.COAL_LAGOON)) {
            return (broad > 0.45 ? ModBlocks.PEAT.get() : broad > -0.35 ? Blocks.MUD : Blocks.CLAY).defaultBlockState();
        }
        double deep = depth + broad * 4.0;
        if (deep < 9.0) {
            return (broad > 0.3 ? ModBlocks.FUSULINID_LIMESTONE.get() : Blocks.SAND).defaultBlockState();
        }
        if (deep < 21.0) {
            return (broad > 0.1 ? ModBlocks.FUSULINID_LIMESTONE.get() : broad > -0.5 ? Blocks.SAND : Blocks.CLAY).defaultBlockState();
        }
        if (deep < 31.0) {
            return (broad > 0.45 ? Blocks.GRAVEL : Blocks.CLAY).defaultBlockState();
        }
        return (broad < -0.55 ? Blocks.MUD : ModBlocks.BLACK_SHALE.get()).defaultBlockState();
    }

    private BasinRocks() {
    }
}
