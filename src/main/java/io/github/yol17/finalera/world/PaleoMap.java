package io.github.yol17.finalera.world;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * El mapa del Carbonífero. En vez de costas y montañas al azar, repite el corte de la Euramérica de esa época: al sur la
 * cordillera que levantó el choque de los continentes; al pie, la cuenca donde se acumulaba la turba; más al norte los deltas,
 * el mar playo que tapaba el continente y, al final, el océano. Está comprimido a escala de juego y se repite cada tantos
 * bloques, para que se pueda recorrer desde cualquier lado.
 */
public final class PaleoMap {
    /** Bloques de una cordillera a la siguiente. */
    public static final int PERIOD = 4200;
    /** A qué distancia al norte de la cordillera queda el cero del mundo: en pleno pantano. */
    private static final double ORIGIN = 1050.0;

    /** Distancia hacia el norte desde la cordillera, continentalidad y erosión, en la escala que usa el juego. */
    private static final double[][] WET = {
            {0, 0.72, -0.82}, {200, 0.60, -0.62}, {400, 0.38, -0.12}, {600, 0.20, 0.38}, {800, 0.12, 0.56}, {1400, 0.07, 0.60}, {1640, -0.06, 0.66},
            {1760, -0.20, 0.58}, {1900, -0.29, 0.5}, {2050, -0.38, 0.45}, {2420, -0.46, 0.4}, {2620, -0.62, 0.3}, {2900, -0.86, 0.2}, {3180, -0.80, 0.2},
            {3380, -0.52, 0.3}, {3500, -0.30, 0.45}, {3600, -0.14, 0.52}, {3740, 0.10, 0.5}, {3880, 0.34, 0.1}, {4020, 0.58, -0.5}, {PERIOD, 0.72, -0.82}};
    /** Cinco millones de años después: el mismo corte, con el mar más retirado y la cuenca seca y ondulada. */
    private static final double[][] DRY = {
            {0, 0.72, -0.78}, {200, 0.60, -0.58}, {400, 0.38, -0.12}, {600, 0.24, 0.2}, {800, 0.18, 0.30}, {1400, 0.14, 0.34}, {1700, 0.08, 0.36},
            {1880, -0.08, 0.4}, {2020, -0.24, 0.42}, {2200, -0.36, 0.42}, {2480, -0.45, 0.4}, {2680, -0.62, 0.3}, {2920, -0.84, 0.2}, {3140, -0.80, 0.2},
            {3340, -0.50, 0.3}, {3460, -0.26, 0.42}, {3560, -0.06, 0.42}, {3720, 0.16, 0.36}, {3880, 0.36, 0.05}, {4020, 0.58, -0.5}, {PERIOD, 0.72, -0.78}};

    private final double[][] section;
    private final double shiftX;
    private final double shiftZ;

    private PaleoMap(Era era, long seed) {
        section = era == Era.PANTANO ? WET : DRY;
        shiftX = Math.floorMod(seed, 4096L);
        shiftZ = Math.floorMod(seed >> 16, 4096L);
    }

    public static boolean covers(Era era) {
        return era == Era.PANTANO || era == Era.QUEMADO;
    }

    /** Cuántos bloques al norte de la cordillera está ese lugar, de 0 a PERIOD. La línea no es recta: ondula. */
    double north(double x, double z) {
        double bend = Dunes.noise(x / 1500.0 + shiftX, z / 2600.0 + shiftZ) * 260.0 + Dunes.noise(x / 420.0 + shiftZ, z / 700.0 + shiftX) * 160.0;
        double along = (ORIGIN - z + bend) % PERIOD;
        return along < 0.0 ? along + PERIOD : along;
    }

    private double read(double x, double z, int column) {
        double at = north(x, z);
        int i = 1;
        while (i < section.length - 1 && section[i][0] < at) {
            i++;
        }
        double[] from = section[i - 1];
        double[] to = section[i];
        double t = Mth.clamp((at - from[0]) / (to[0] - from[0]), 0.0, 1.0);
        return Mth.lerp(t, from[column], to[column]);
    }

    /** Los mismos ajustes de siempre, con la continentalidad, la erosión y los ríos acomodados al mapa. */
    static NoiseGeneratorSettings redraw(NoiseGeneratorSettings old, Era era, long seed) {
        PaleoMap map = new PaleoMap(era, seed);
        return new NoiseGeneratorSettings(old.noiseSettings(), old.defaultBlock(), old.defaultFluid(), old.noiseRouter().mapAll(new Painter(map)), old.surfaceRule(),
                old.spawnTarget(), old.seaLevel(), old.disableMobGeneration(), old.aquifersEnabled(), old.oreVeinsEnabled(), old.useLegacyRandomSource());
    }

    /** Sin las vetas gigantes de hierro: en el Carbonífero el hierro sale de la siderita. Las de cobre quedan. */
    static NoiseGeneratorSettings withoutIron(NoiseGeneratorSettings old) {
        NoiseRouter r = old.noiseRouter();
        // Valores negativos de este ruido son hierro, y positivos, cobre.
        NoiseRouter router = new NoiseRouter(r.barrierNoise(), r.fluidLevelFloodednessNoise(), r.fluidLevelSpreadNoise(), r.lavaNoise(), r.temperature(), r.vegetation(), r.continents(), r.erosion(),
                r.depth(), r.ridges(), r.initialDensityWithoutJaggedness(), r.finalDensity(), DensityFunctions.max(r.veinToggle(), DensityFunctions.zero()), r.veinRidged(), r.veinGap());
        return new NoiseGeneratorSettings(old.noiseSettings(), old.defaultBlock(), old.defaultFluid(), router, old.surfaceRule(),
                old.spawnTarget(), old.seaLevel(), old.disableMobGeneration(), old.aquifersEnabled(), old.oreVeinsEnabled(), old.useLegacyRandomSource());
    }

    /** Cuánto se achican las cavernas al azar del juego. Con uno no queda ninguna. */
    public static final double CALM = 1.0;

    /** Las cavernas gigantes salen de un solo ruido: subiéndolo quedan menos y más chicas. Los túneles son otros ruidos y no cambian. */
    public static NoiseGeneratorSettings calmCaverns(NoiseGeneratorSettings old, double amount) {
        return new NoiseGeneratorSettings(old.noiseSettings(), old.defaultBlock(), old.defaultFluid(), old.noiseRouter().mapAll(new Calmer(amount)), old.surfaceRule(),
                old.spawnTarget(), old.seaLevel(), old.disableMobGeneration(), old.aquifersEnabled(), old.oreVeinsEnabled(), old.useLegacyRandomSource());
    }

    private static final class Calmer implements DensityFunction.Visitor {
        private final double amount;
        private boolean cavern;

        Calmer(double amount) {
            this.amount = amount;
        }

        @Override
        public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder holder) {
            cavern = Painter.is(holder, Noises.CAVE_CHEESE);
            return holder;
        }

        @Override
        public DensityFunction apply(DensityFunction function) {
            boolean here = cavern;
            cavern = false;
            return here ? DensityFunctions.add(function, DensityFunctions.constant(amount)) : function;
        }
    }

    private enum Layer { CONTINENTS, EROSION, RIDGES }

    /** Recorre la receta del relieve. El juego avisa qué ruido va a usar justo antes de entregar la función que lo usa. */
    private static final class Painter implements DensityFunction.Visitor {
        private final PaleoMap map;
        private Layer next;

        Painter(PaleoMap map) {
            this.map = map;
        }

        @Override
        public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder holder) {
            next = is(holder, Noises.CONTINENTALNESS) ? Layer.CONTINENTS : is(holder, Noises.EROSION) ? Layer.EROSION : is(holder, Noises.RIDGE) ? Layer.RIDGES : null;
            return holder;
        }

        private static boolean is(DensityFunction.NoiseHolder holder, ResourceKey<NormalNoise.NoiseParameters> key) {
            Holder<NormalNoise.NoiseParameters> data = holder.noiseData();
            return data.is(key);
        }

        @Override
        public DensityFunction apply(DensityFunction function) {
            Layer layer = next;
            next = null;
            return layer == null ? function : new Painted(function, map, layer);
        }
    }

    private record Painted(DensityFunction base, PaleoMap map, Layer layer) implements DensityFunction {
        @Override
        public double compute(FunctionContext context) {
            int x = context.blockX();
            int z = context.blockZ();
            return switch (layer) {
                case CONTINENTS -> map.read(x, z, 1) + base.compute(context) * 0.2;
                case EROSION -> map.read(x, z, 2) + base.compute(context) * 0.24;
                // Los valles se estiran de sur a norte: los ríos bajan de la cordillera al mar.
                case RIDGES -> base.compute(new SinglePointContext(x, context.blockY(), (int) Math.round(z * 0.45)));
            };
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Painted(base.mapAll(visitor), map, layer));
        }

        @Override
        public double minValue() {
            return -2.5;
        }

        @Override
        public double maxValue() {
            return 2.5;
        }

        /** Nunca se guarda: se arma de nuevo cada vez que se abre el mundo. */
        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return base.codec();
        }
    }
}
