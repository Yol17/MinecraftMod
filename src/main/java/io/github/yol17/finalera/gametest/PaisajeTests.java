package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El mapa del Carbonífero y lo que crece en él. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class PaisajeTests {
    private static final int STEP = 100;
    private static final int HALF = 26;

    /** Del sur al norte: cordillera, pantano, mar playo y océano. Vuelca además el mapa, para poder dibujarlo. */
    @GameTest(template = "prueba_vacia", batch = "mapa", timeoutTicks = 12000)
    public static void elMapaSigueElCorteDeLaEpoca(GameTestHelper helper) {
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            Map<String, double[]> where = new TreeMap<>();
            int highest = 0;
            for (int row = -HALF; row <= HALF; row++) {
                StringBuilder letters = new StringBuilder();
                StringBuilder heights = new StringBuilder();
                for (int column = -HALF; column <= HALF; column++) {
                    int x = column * STEP;
                    int z = row * STEP;
                    Holder<Biome> biome = past.getNoiseBiome(x >> 2, 20, z >> 2);
                    int index = -1;
                    for (int i = 0; i < era.biomes.size(); i++) {
                        index = biome.is(era.biomes.get(i)) ? i : index;
                    }
                    letters.append((char) ('a' + index));
                    int height = past.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState());
                    heights.append((char) ('0' + Math.clamp((height - 20) / 4, 0, 70)));
                    highest = Math.max(highest, height);
                    // De z = 1300 para el norte hay un corte completo.
                    if (z <= 2300 && z >= -2500) {
                        double[] sum = where.computeIfAbsent(index < 0 ? "?" : era.biomes.get(index).location().getPath(), name -> new double[3]);
                        sum[0]++;
                        sum[1] += z;
                        sum[2] += height;
                    }
                }
                System.out.println("BIOMA mapa " + era.millions + " " + (char) ('A' + row + HALF) + " " + letters + " " + heights);
            }
            StringBuilder report = new StringBuilder();
            where.forEach((name, sum) -> report.append(name).append(": ").append((int) sum[0]).append(" lugares, z ").append((int) (sum[1] / sum[0])).append(", alto ").append((int) (sum[2] / sum[0])).append("; "));
            System.out.println("BIOMA corte " + era.millions + " " + report + "lo más alto " + highest);
            double range = place(where, era == Era.PANTANO ? ModBiomes.PANGEA_RANGE : ModBiomes.PANGEA_RANGE_305);
            double land = place(where, era.biomes.getFirst());
            double shallow = place(where, ModBiomes.CRINOID_SEA);
            helper.assertTrue(range > land && land > shallow && shallow > place(where, ModBiomes.PANTHALASSA), "El mapa está desordenado: " + report);
            helper.assertTrue(highest > 150, "La cordillera quedó baja: " + highest);
        }
        helper.succeed();
    }

    private static double place(Map<String, double[]> where, ResourceKey<Biome> key) {
        double[] sum = where.get(key.location().getPath());
        return sum == null ? Double.NaN : sum[1] / sum[0];
    }

    private static Map<Block, Integer> count(ServerLevel past, BlockPos center, ResourceKey<Biome> key, int reach, int bottom) {
        Map<Block, Integer> blocks = new HashMap<>();
        for (int x = center.getX() - reach; x < center.getX() + reach; x++) {
            for (int z = center.getZ() - reach; z < center.getZ() + reach; z++) {
                int top = past.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                if (!past.getBiome(new BlockPos(x, Math.max(64, top), z)).is(key)) {
                    continue;
                }
                blocks.merge(Blocks.AIR, 1, Integer::sum);
                for (int y = top; y > bottom; y--) {
                    Block block = past.getBlockState(new BlockPos(x, y, z)).getBlock();
                    if (block != Blocks.AIR) {
                        blocks.merge(block, 1, Integer::sum);
                    }
                }
            }
        }
        return blocks;
    }

    private static void check(GameTestHelper helper, String name, Map<Block, Integer> count, int least, Block... wanted) {
        StringBuilder report = new StringBuilder("BIOMA paisaje " + name + ": columnas " + count.get(Blocks.AIR));
        count.entrySet().stream().sorted(Map.Entry.<Block, Integer>comparingByValue().reversed()).limit(45)
                .forEach(entry -> report.append(' ').append(BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath()).append('=').append(entry.getValue()));
        System.out.println(report);
        for (Block block : wanted) {
            helper.assertTrue(count.getOrDefault(block, 0) >= least, "Falta " + block + " en " + name + ": " + report);
        }
    }

    @GameTest(template = "prueba_vacia", batch = "paisaje1", timeoutTicks = 12000)
    public static void elPantanoTieneLianasTocones(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        Map<Block, Integer> count = count(past, center, ModBiomes.COAL_SWAMP, 80, 24);
        check(helper, "coal_swamp " + center.toShortString(), count, 20, ModBlocks.MARIOPTERIS.get(), ModBlocks.SPHENOPHYLLUM.get(), ModBlocks.SIGILLARIA_LOG.get(), ModBlocks.CORDAITES_LOG.get(),
                ModBlocks.LEPIDODENDRON_LOG.get(), ModBlocks.PEAT.get(), ModBlocks.BLACK_SHALE.get(), ModBlocks.FUSULINID_LIMESTONE.get(), Blocks.SANDSTONE, Blocks.COAL_ORE);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "paisaje2", timeoutTicks = 12000)
    public static void laCordilleraTieneBosqueYRoca(GameTestHelper helper) {
        // Es la misma en las dos paradas, aunque sean dos biomas.
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ResourceKey<Biome> range = era == Era.PANTANO ? ModBiomes.PANGEA_RANGE : ModBiomes.PANGEA_RANGE_305;
            ServerLevel past = PasadoTests.past(helper, era);
            // Lejos del borde: en el límite se meten las copas del pantano.
            BlockPos center = PasadoTests.find(helper, past, range);
            for (int far = 320; far > 0; far -= 64) {
                if (past.getNoiseBiome(center.getX() >> 2, 20, center.getZ() + far + 96 >> 2).is(range) && past.getNoiseBiome(center.getX() >> 2, 20, center.getZ() + far - 160 >> 2).is(range)) {
                    center = center.south(far);
                    break;
                }
            }
            Map<Block, Integer> count = count(past, center, range, 96, 62);
            check(helper, range.location().getPath() + " " + center.toShortString(), count, 40, ModBlocks.CORDAITES_LOG.get(), ModBlocks.WALCHIA_LOG.get(), Blocks.TUFF, Blocks.GRANITE, Blocks.ANDESITE);
            helper.assertTrue(count.getOrDefault(ModBlocks.LEPIDODENDRON_LOG.get(), 0) < 30 && count.getOrDefault(Blocks.GRASS_BLOCK, 0) < 40, "Árboles de pantano o pasto en la montaña");
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "paisaje3", timeoutTicks = 12000)
    public static void elFondoCambiaConLaHondura(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        Map<Integer, Map<String, Integer>> beds = new TreeMap<>();
        Map<String, Integer> life = new TreeMap<>();
        for (ResourceKey<Biome> key : List.of(ModBiomes.CRINOID_SEA, ModBiomes.PANTHALASSA)) {
            BlockPos center = PasadoTests.find(helper, past, key);
            // Hacia el norte, que es mar adentro.
            for (int step = 0; step < 3; step++) {
                for (int x = center.getX() - 32; x < center.getX() + 32; x++) {
                    for (int z = center.getZ() - 32 - step * 110; z < center.getZ() + 32 - step * 110; z++) {
                        int top = past.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
                        if (top >= past.getSeaLevel() - 2) {
                            continue;
                        }
                        beds.computeIfAbsent((past.getSeaLevel() - top) / 8 * 8, depth -> new TreeMap<>()).merge(BuiltInRegistries.BLOCK.getKey(past.getBlockState(new BlockPos(x, top, z)).getBlock()).getPath(), 1, Integer::sum);
                        for (int y = top; y < top + 3; y++) {
                            life.merge(BuiltInRegistries.BLOCK.getKey(past.getBlockState(new BlockPos(x, y, z)).getBlock()).getPath(), 1, Integer::sum);
                        }
                    }
                }
            }
        }
        System.out.println("BIOMA paisaje fondo por hondura " + beds);
        System.out.println("BIOMA paisaje fondo vida " + life);
        helper.assertTrue(beds.keySet().stream().mapToInt(depth -> depth).max().orElse(0) >= 32, "No hay fondo hondo: " + beds.keySet());
        helper.assertTrue(life.getOrDefault("glass_sponge", 0) > 5 && life.getOrDefault("syringopora", 0) > 5, "Faltan esponjas o corales de tubos: " + life);
        helper.succeed();
    }
}
