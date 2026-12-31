package io.github.yol17.finalera.world;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;

/** Le pasa al juego el relieve de {@link Relief}: la altura exacta de cada columna y qué bioma va en cada lugar. Las cuevas siguen siendo las del juego. */
public final class ReliefTerrain {
    private record Key(boolean dry, long seed, boolean first) {
    }

    /** La cuenta tarda unos segundos: se hace en otro hilo y se guarda, porque sirve para todo el mundo. */
    private static final Map<Key, CompletableFuture<Relief>> READY = Collections.synchronizedMap(new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, CompletableFuture<Relief>> eldest) {
            return size() > 6;
        }
    });
    private static final Map<RandomState, CompletableFuture<Relief>> KNOWN = Collections.synchronizedMap(new WeakHashMap<>());

    public static CompletableFuture<Relief> prepare(Era era, long seed) {
        return prepare(era, seed, false);
    }

    /** "first" es la primera forma de este relieve: la guardan los mundos que ya se exploraron con ella. */
    public static CompletableFuture<Relief> prepare(Era era, long seed, boolean first) {
        return READY.computeIfAbsent(new Key(era == Era.QUEMADO, seed, first), key -> CompletableFuture.supplyAsync(() -> new Relief(key.dry, key.seed, key.first)));
    }

    static void remember(RandomState state, CompletableFuture<Relief> relief) {
        KNOWN.put(state, relief);
    }

    /** El relieve de ese mundo, o nulo si es de una época sin relieve propio o que ya estaba explorada con el viejo. */
    public static Relief of(ServerLevel level) {
        CompletableFuture<Relief> relief = KNOWN.get(level.getChunkSource().randomState());
        return relief == null ? null : relief.join();
    }

    // --- los biomas ---

    enum Place { ABYSS, SEA, LAGOON, SHORE, FOREST, WET, RANGE }

    static Place place(Relief relief, int x, int z) {
        Spot spot = relief.at(x, z);
        double rag = relief.noise(x, z, 37.0, 301);
        if (spot.coast < 0.0) {
            return spot.zone == Spot.Zone.DEEP_SEA ? Place.ABYSS : !relief.isDry() && spot.shore == Spot.Shore.MUD && spot.coast > -170.0 + rag * 30.0 ? Place.LAGOON : Place.SEA;
        }
        if (spot.beach > 0.5) {
            return Place.SHORE;
        }
        if (spot.base > 80.0 + rag * 5.0) {
            return Place.RANGE;
        }
        // En la sequía, lo verde queda pegado a los ríos.
        boolean wet = relief.isDry() ? spot.river < 24.0 + rag * 14.0 && spot.wide > 3.5 || spot.wet > 0.62 : spot.reedy;
        return wet ? Place.WET : Place.FOREST;
    }

    private enum Read { CONTINENTS, EROSION, HUMIDITY, WEIRDNESS, SOFT, SOLID, GUARD, NEAR }

    /** Números que caen en el medio de cada casillero de la tabla de biomas (EPOCAS, en generar_recursos.py). */
    private static double climate(Relief relief, Read read, int x, int z) {
        Place place = place(relief, x, z);
        return switch (read) {
            case CONTINENTS -> switch (place) {
                case ABYSS -> -0.56;
                case SEA -> -0.42;
                case LAGOON -> -0.25;
                case SHORE -> 1.97;
                case FOREST -> relief.isDry() ? -0.1 : 0.1;
                case WET -> 0.1;
                case RANGE -> 0.8;
            };
            case EROSION -> place == Place.WET && !relief.isDry() ? 0.8 : 0.0;
            case WEIRDNESS -> place == Place.FOREST ? -0.5 : 0.0;
            default -> place == Place.WET ? 0.5 : place == Place.FOREST ? -0.5 : 0.0;
        };
    }

    // --- la receta del juego ---

    static NoiseGeneratorSettings redraw(NoiseGeneratorSettings old, CompletableFuture<Relief> relief) {
        NoiseRouter r = old.noiseRouter();
        DensityFunction none = DensityFunctions.zero();
        DensityFunction caves = r.finalDensity().mapAll(new Swapper(DensityFunctions.flatCache(new Ground(relief, Read.SOFT))));
        DensityFunction solid = DensityFunctions.min(new Ground(relief, Read.SOLID), DensityFunctions.add(caves, new Ground(relief, Read.GUARD)));
        NoiseRouter router = new NoiseRouter(r.barrierNoise(), r.fluidLevelFloodednessNoise(), r.fluidLevelSpreadNoise(), r.lavaNoise(), none, flat(relief, Read.HUMIDITY),
                flat(relief, Read.CONTINENTS), flat(relief, Read.EROSION), none, flat(relief, Read.WEIRDNESS), new Ground(relief, Read.NEAR), solid, r.veinToggle(), r.veinRidged(), r.veinGap());
        return new NoiseGeneratorSettings(old.noiseSettings(), old.defaultBlock(), old.defaultFluid(), router, old.surfaceRule(),
                old.spawnTarget(), old.seaLevel(), old.disableMobGeneration(), old.aquifersEnabled(), old.oreVeinsEnabled(), old.useLegacyRandomSource());
    }

    private static DensityFunction flat(CompletableFuture<Relief> relief, Read read) {
        return DensityFunctions.flatCache(new Ground(relief, read));
    }

    /**
     * Las cuevas del juego preguntan qué tan adentro de la tierra están. Esa respuesta es una suma: la forma del terreno más un ruido en tres
     * dimensiones. El juego recorre la receta de adentro hacia afuera, así que después de ese ruido y de su envoltorio viene la suma, y ahí se la cambia.
     */
    private static final class Swapper implements DensityFunction.Visitor {
        private final DensityFunction height;
        private int left;

        Swapper(DensityFunction height) {
            this.height = height;
        }

        @Override
        public DensityFunction apply(DensityFunction function) {
            if (function instanceof BlendedNoise) {
                left = 2;
                return DensityFunctions.zero();
            }
            if (left > 0 && --left == 0) {
                // Más adentro, número más grande; el suelo de verdad lo pone la altura exacta.
                return DensityFunctions.add(height, DensityFunctions.yClampedGradient(-64, 320, 64 * 0.16, -320 * 0.16));
            }
            return function;
        }
    }

    private record Ground(CompletableFuture<Relief> relief, Read read) implements DensityFunction.SimpleFunction {
        @Override
        public double compute(FunctionContext context) {
            Relief map = relief.join();
            int x = context.blockX();
            int z = context.blockZ();
            return switch (read) {
                case SOFT -> (map.at(x, z).height + 5.0) * 0.16;
                case SOLID -> context.blockY() < map.at(x, z).feet() ? 1.0 : -1.0;
                case GUARD -> {
                    Spot spot = map.at(x, z);
                    // Una cueva nunca queda con un techo finito ni socava una ladera: cuanto más empinado, más adentro empieza.
                    double cover = spot.firm ? 14.0 : (map.isFirst() ? 9.0 : 15.0) + Math.min(map.isFirst() ? 30.0 : 34.0, spot.slope * (map.isFirst() ? 18.0 : 26.0));
                    yield context.blockY() > spot.feet() - cover ? 8.0 : 0.0;
                }
                case NEAR -> (map.at(x, z).height - context.blockY()) * 0.1;
                default -> climate(map, read, x, z);
            };
        }

        @Override
        public double minValue() {
            return -64.0;
        }

        @Override
        public double maxValue() {
            return 64.0;
        }

        /** Nunca se guarda: se arma de nuevo cada vez que se abre el mundo. */
        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return KeyDispatchDataCodec.of(MapCodec.unit(this));
        }
    }

    private ReliefTerrain() {
    }
}
