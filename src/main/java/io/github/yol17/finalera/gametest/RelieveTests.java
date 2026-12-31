package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraTerrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class RelieveTests {
    private static final int SIDE = 40;
    private static final int STEP = 64;

    private static int[] map(ServerLevel level, RandomState noise) {
        int[] heights = new int[SIDE * SIDE];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = level.getChunkSource().getGenerator().getBaseHeight((i % SIDE - SIDE / 2) * STEP, (i / SIDE - SIDE / 2) * STEP,
                    Heightmap.Types.OCEAN_FLOOR_WG, level, noise);
        }
        return heights;
    }

    /** En las mismas coordenadas, cada época tiene otra altura. */
    @GameTest(template = "prueba_vacia", batch = "relieve", timeoutTicks = 12000)
    public static void cadaEpocaTieneSuRelieve(GameTestHelper helper) {
        List<int[]> maps = new ArrayList<>();
        List<String> names = new ArrayList<>();
        ServerLevel first = PasadoTests.past(helper, Era.PANTANO);
        // El presente: la semilla del mundo sin tocar, que es la que usaban todas.
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) first.getChunkSource().getGenerator();
        maps.add(map(first, RandomState.create(generator.generatorSettings().value(), first.registryAccess().lookupOrThrow(Registries.NOISE), first.getSeed())));
        names.add("hoy");
        for (Era era : Era.values()) {
            ServerLevel past = PasadoTests.past(helper, era);
            maps.add(map(past, past.getChunkSource().randomState()));
            names.add(String.valueOf(era.millions));
        }
        for (int a = 0; a < maps.size(); a++) {
            StringBuilder line = new StringBuilder("RELIEVE " + names.get(a) + " ");
            for (int height : maps.get(a)) {
                line.append((char) ('0' + Math.clamp((height - 20) / 3, 0, 70)));
            }
            System.out.println(line);
            for (int b = 0; b < a; b++) {
                int same = 0;
                for (int i = 0; i < SIDE * SIDE; i++) {
                    same += maps.get(a)[i] == maps.get(b)[i] ? 1 : 0;
                }
                helper.assertTrue(same < SIDE * SIDE / 5, names.get(a) + " y " + names.get(b) + " tienen el mismo relieve: " + same);
            }
        }
        helper.succeed();
    }

    /** Lo ya explorado antes de este cambio conserva su relieve. */
    @GameTest(template = "prueba_vacia", batch = "relieve")
    public static void loExploradoNoCambia(GameTestHelper helper) throws java.io.IOException {
        java.nio.file.Path folder = java.nio.file.Files.createTempDirectory("relieve");
        java.nio.file.Files.createDirectories(folder.resolve("vieja/region"));
        java.nio.file.Files.writeString(folder.resolve("vieja/region/r.0.0.mca"), "");
        helper.assertFalse(EraTerrain.isFresh(folder.resolve("vieja")), "Cambió el relieve de una época explorada");
        helper.assertTrue(EraTerrain.isFresh(folder.resolve("nueva")), "Una época sin explorar no recibió relieve propio");
        java.nio.file.Files.createDirectories(folder.resolve("nueva/region"));
        java.nio.file.Files.writeString(folder.resolve("nueva/region/r.0.0.mca"), "");
        helper.assertTrue(EraTerrain.isFresh(folder.resolve("nueva")), "Al volver a abrir el mundo se perdió el relieve propio");
        helper.succeed();
    }

    /** Los mundos que ya se exploraron con la primera forma de los ríos no pueden cambiar ni un bloque. */
    @GameTest(template = "prueba_vacia", timeoutTicks = 2000)
    public static void laPrimeraFormaNoCambia(GameTestHelper helper) {
        long[] known = {5172985223950940564L, 5263298411814613705L};
        for (int era = 0; era < 2; era++) {
            io.github.yol17.finalera.world.relief.Relief relief = new io.github.yol17.finalera.world.relief.Relief(era == 1, 7L, true);
            long sum = 0;
            for (int x = -3000; x < 3000; x += 37) {
                for (int z = -1500; z < 3500; z += 31) {
                    io.github.yol17.finalera.world.relief.Spot spot = relief.at(x, z);
                    sum = sum * 31 + spot.feet() * 400L + spot.water;
                }
            }
            helper.assertTrue(sum == known[era], "Cambió la primera forma del relieve: " + sum);
        }
        helper.succeed();
    }
}
