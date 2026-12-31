package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraTerrain;
import io.github.yol17.finalera.world.ReliefTerrain;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El relieve que hizo el agua: que los ríos lleguen al mar, que se pueda caminar y que en el mundo quede igual que en la cuenta. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class AguaTests {
    private static final int WIDE = 900;
    private static final int LONG = 4600;
    private static final int X0 = -450;
    private static final int Z0 = -1300;

    @GameTest(template = "prueba_vacia", batch = "agua", timeoutTicks = 6000)
    public static void seCruzaCaminandoYNadaSeVuelca(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            for (long seed : new long[] {4, 91, 2026}) {
                long start = System.nanoTime();
                Relief relief = new Relief(era == Era.QUEMADO, seed);
                long built = (System.nanoTime() - start) / 1000000;
                int[] feet = new int[WIDE * LONG];
                int[] water = new int[WIDE * LONG];
                boolean[] land = new boolean[WIDE * LONG];
                int most = 0;
                int first = -1;
                int last = 0;
                for (int j = 0; j < LONG; j++) {
                    int dry = 0;
                    for (int i = 0; i < WIDE; i++) {
                        Spot spot = relief.at(X0 + i, Z0 + j);
                        int at = j * WIDE + i;
                        feet[at] = spot.feet();
                        water[at] = spot.water;
                        land[at] = spot.coast > 0.0;
                        dry += land[at] ? 1 : 0;
                        most = Math.max(most, feet[at]);
                    }
                    if (dry > WIDE / 2) {
                        first = first < 0 ? j : first;
                        last = j;
                    }
                }
                int spilled = 0;
                boolean[] seen = new boolean[WIDE * LONG];
                ArrayDeque<Integer> next = new ArrayDeque<>();
                for (int i = 0; i < WIDE; i++) {
                    int at = (first + 60) * WIDE + i;
                    if (water[at] - feet[at] <= 1) {
                        seen[at] = true;
                        next.add(at);
                    }
                }
                int reached = 0;
                while (!next.isEmpty()) {
                    int at = next.poll();
                    reached = Math.max(reached, at / WIDE);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        int i = at % WIDE + side.getStepX();
                        int j = at / WIDE + side.getStepZ();
                        int to = j * WIDE + i;
                        if (i < 0 || i >= WIDE || j < first || j > last || seen[to] || water[to] > 0 && water[to] - feet[to] > 1 || Math.abs(feet[to] - feet[at]) > 1) {
                            continue;
                        }
                        seen[to] = true;
                        next.add(to);
                    }
                }
                int dry = 0;
                int walked = 0;
                for (int j = Math.max(1, first); j < Math.min(LONG - 1, last); j++) {
                    for (int i = 1; i < WIDE - 1; i++) {
                        int at = j * WIDE + i;
                        if (water[at] == 0 && land[at]) {
                            dry++;
                            walked += seen[at] ? 1 : 0;
                        }
                        for (int to : new int[] {at + 1, at - 1, at + WIDE, at - WIDE}) {
                            if (water[at] > 0 && water[to] == 0 && feet[to] < water[at]) {
                                spilled++;
                                break;
                            }
                        }
                    }
                }
                double share = 100.0 * walked / dry;
                System.out.println("AGUA " + era.millions + " semilla " + seed + ": " + built + " ms, cumbre " + most + ", tierra de " + (Z0 + first) + " a " + (Z0 + last) + ", caminando hasta " + (Z0 + reached) + ", " + (int) share + "% accesible, se vuelcan " + spilled);
                if (spilled > 0 || reached < last || share < 90.0 || most < 185 || most > 252) {
                    wrong.add(era.millions + "/" + seed + ": se vuelcan " + spilled + ", llega a " + (Z0 + reached) + " de " + (Z0 + last) + ", " + share + "%, cumbre " + most);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** Un cuadrado de chunks en la montaña, otro en la llanura y otro en la costa: mismo suelo, misma agua, nada en el aire. */
    @GameTest(template = "prueba_vacia", batch = "agua_mundo", timeoutTicks = 6000)
    public static void elMundoQuedaComoLaCuenta(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            Relief relief = ReliefTerrain.of(past);
            helper.assertTrue(relief != null, "No tiene el relieve nuevo");
            for (String name : List.of("montaña", "llanura", "costa")) {
                BlockPos spot = look(relief, name);
                int size = 48;
                int columns = 0;
                int off = 0;
                int dry = 0;
                int steps = 0;
                int eased = 0;
                int floating = 0;
                String where = "";
                long start = System.nanoTime();
                for (int x = -size - 16; x <= size + 16; x += 16) {
                    for (int z = -size - 16; z <= size + 16; z += 16) {
                        past.getChunk(spot.offset(x, 0, z));
                    }
                }
                long took = (System.nanoTime() - start) / 1000000;
                for (int x = spot.getX() - size; x < spot.getX() + size; x++) {
                    for (int z = spot.getZ() - size; z < spot.getZ() + size; z++) {
                        Spot here = relief.at(x, z);
                        int feet = here.feet();
                        columns++;
                        BlockPos at = new BlockPos(x, feet, z);
                        if (here.water > feet && !past.getFluidState(at.atY(here.water - 1)).is(net.minecraft.tags.FluidTags.WATER) && past.isEmptyBlock(at.atY(here.water - 1))) {
                            dry++;
                            where = " seco en " + at.toShortString();
                        }
                        // Arriba del suelo de la cuenta no puede quedar tierra ni roca: solo plantas, troncos y piedras sueltas.
                        for (int y = feet + 1; y < feet + 30; y++) {
                            BlockState state = past.getBlockState(at.atY(y));
                            if ((state.is(net.minecraft.tags.BlockTags.DIRT) || state.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || state.is(net.minecraft.tags.BlockTags.SAND)) && past.isEmptyBlock(at.atY(y - 1))) {
                                floating++;
                                where = " flota " + state.getBlock() + " en " + at.atY(y).toShortString();
                                break;
                            }
                        }
                        if (here.firm && !built(past, at) && !past.getBlockState(at.below()).blocksMotion() && !pond(past, at)) {
                            off++;
                            where = " hueco en " + at.toShortString();
                            for (int y = 2; y > -6; y--) {
                                where += " " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(past.getBlockState(at.above(y)).getBlock()).getPath();
                            }
                            where += " " + past.getBiome(at).unwrapKey().get().location().getPath();
                        }
                        if (here.water == 0 && here.base < 74.0) {
                            for (Direction side : Direction.Plane.HORIZONTAL) {
                                if (relief.at(x + side.getStepX(), z + side.getStepZ()).feet() == feet + 1) {
                                    steps++;
                                    eased += past.getBlockState(at).getBlock() instanceof io.github.yol17.finalera.block.GroundLayerBlock ? 1 : 0;
                                    break;
                                }
                            }
                        }
                    }
                }
                System.out.println("AGUA mundo " + era.millions + " " + name + " en " + spot.toShortString() + ": " + columns + " columnas, huecos " + off + ", ríos secos " + dry + ", flotando " + floating + ", escalones " + steps + " suavizados " + eased + ", " + took + " ms" + where);
                if (off > columns / 200 || dry > 0 || floating > 0) {
                    wrong.add(era.millions + " " + name + ": huecos " + off + ", secos " + dry + ", flotando " + floating + where);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    /** Las lagunitas sueltas del pantano ahuecan el suelo, pero tienen agua. */
    private static boolean pond(ServerLevel past, BlockPos at) {
        for (int y = 1; y < 6; y++) {
            if (!past.getFluidState(at.below(y)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Ahí hay un campo de titanes o la boca de una cueva: el suelo lo hacen ellos. */
    private static boolean built(ServerLevel past, BlockPos at) {
        return io.github.yol17.finalera.world.TitanSites.fields(past).stream().anyMatch(field -> field.far(at.getX(), at.getZ()) < field.end() + 6.0 || field.trail(at.getX(), at.getZ()) < 8.0)
                || io.github.yol17.finalera.world.CaveSites.touching(past, at.getX() & ~15, at.getZ() & ~15).stream().anyMatch(site -> site.mouth.distSqr(at) < 40.0 * 40.0 || site.open(at.getX(), at.getY() - 1, at.getZ()));
    }

    private static BlockPos look(Relief relief, String name) {
        for (int i = 0; i < 40000; i++) {
            int x = (int) (Math.cos(i * 2.4) * Math.sqrt(i) * 14.0);
            int z = (int) (Math.sin(i * 2.4) * Math.sqrt(i) * 14.0);
            Spot spot = relief.at(x, z);
            if (switch (name) {
                case "montaña" -> spot.water > 105 && spot.river < 0.0;
                case "llanura" -> spot.river < 0.0 && spot.wide > 9.0 && spot.base < 65.5 && spot.coast > 300.0;
                default -> Math.abs(spot.coast - 20.0) < 8.0;
            }) {
                return new BlockPos(x, 80, z);
            }
        }
        return BlockPos.ZERO;
    }

    /** Lo mismo que hoy, medido con el relieve viejo y con el nuevo. Vuelca también el mapa viejo, para comparar. */
    @GameTest(template = "prueba_vacia", batch = "agua_tiempo", timeoutTicks = 12000)
    public static void generarNoTardaMuchoMas(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        double[] took = new double[2];
        for (int round = 0; round < 6; round++) {
            boolean old = round % 2 == 0;
            if (old) {
                EraTerrain.applyOld(past, Era.PANTANO);
            } else {
                EraTerrain.apply(past, Era.PANTANO);
                ReliefTerrain.of(past);
            }
            if (round == 0) {
                map(past, "viejo");
            }
            int x0 = 60000 + round * 2000;
            long start = System.nanoTime();
            int count = 0;
            // Un corte que pasa por la costa, la llanura y la montaña.
            for (int cz = -140; cz < 140; cz += 14) {
                for (int cx = 0; cx < 3; cx++) {
                    for (int dz = 0; dz < 3; dz++) {
                        past.getChunk((x0 >> 4) + cx, cz + dz);
                        count++;
                    }
                }
            }
            // La primera vuelta de cada uno calienta.
            if (round > 1) {
                took[old ? 0 : 1] += (System.nanoTime() - start) / 1.0E6 / count / 2.0;
            }
        }
        map(past, "nuevo");
        System.out.printf("AGUA tiempo por chunk: antes %.1f ms, ahora %.1f ms%n", took[0], took[1]);
        helper.assertTrue(took[1] < took[0] * 1.6, "Generar un chunk pasó de " + took[0] + " a " + took[1] + " ms");
        helper.succeed();
    }

    private static void map(ServerLevel past, String name) {
        for (int z = -2700; z <= 3400; z += 50) {
            StringBuilder line = new StringBuilder();
            for (int x = -2400; x <= 2400; x += 50) {
                int height = past.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState());
                line.append(String.format("%02x", Math.clamp(height, 0, 255)));
            }
            System.out.println("AGUAMAPA " + name + " " + z + " " + line);
        }
        StringBuilder cut = new StringBuilder();
        for (int z = -1100; z <= 3400; z += 3) {
            cut.append(String.format("%02x", Math.clamp(past.getChunkSource().getGenerator().getBaseHeight(300, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState()), 0, 255)));
        }
        System.out.println("AGUACORTE " + name + " " + cut);
    }
}
