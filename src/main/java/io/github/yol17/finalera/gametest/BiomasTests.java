package io.github.yol17.finalera.gametest;

import com.mojang.datafixers.util.Pair;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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

/** El segundo bioma de cada parada. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class BiomasTests {
    /** Cuenta los bloques del suelo para arriba, solo en las columnas del bioma. En "air" queda cuántas columnas fueron. */
    private static Map<Block, Integer> survey(GameTestHelper helper, ServerLevel past, ResourceKey<Biome> key) {
        Pair<BlockPos, Holder<Biome>> found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 64, 0), 6400, 32, 64);
        helper.assertTrue(found != null, "No aparece " + key.location());
        BlockPos center = found.getFirst();
        Map<Block, Integer> count = new HashMap<>();
        Map<Integer, Integer> heights = new java.util.TreeMap<>();
        for (int x = center.getX() - 64; x < center.getX() + 64; x += 2) {
            for (int z = center.getZ() - 64; z < center.getZ() + 64; z += 2) {
                past.getChunk(x >> 4, z >> 4);
                int floor = past.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                if (!past.getBiome(new BlockPos(x, Math.max(63, floor), z)).is(key)) {
                    continue;
                }
                count.merge(Blocks.AIR, 1, Integer::sum);
                heights.merge(floor - 63, 1, Integer::sum);
                int top = past.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y >= Math.max(56, top - 40); y--) {
                    Block block = past.getBlockState(new BlockPos(x, y, z)).getBlock();
                    if (block != Blocks.AIR) {
                        count.merge(block, 1, Integer::sum);
                    }
                }
            }
        }
        System.out.println("BIOMA a " + key.location().getPath() + " en " + center.toShortString() + ": columnas " + count.get(Blocks.AIR) + ", agua " + count.get(Blocks.WATER)
                + ", calamites " + count.get(ModBlocks.CALAMITES.get()) + ", helechos arbóreos " + count.get(ModBlocks.PSARONIUS_TRUNK.get()) + ", musgo " + count.get(Blocks.MOSS_BLOCK) + ", barro " + count.get(Blocks.MUD) + ", alturas " + heights);
        return count;
    }

    @GameTest(template = "prueba_vacia", batch = "canaveral", timeoutTicks = 6000)
    public static void elCanaveralEstaInundado(GameTestHelper helper) {
        Map<Block, Integer> count = survey(helper, PasadoTests.past(helper, Era.PANTANO), ModBiomes.CALAMITES_MARSH);
        int columns = count.getOrDefault(Blocks.AIR, 0);
        helper.assertTrue(columns > 300, "Bioma chico: " + columns);
        helper.assertTrue(count.getOrDefault(Blocks.WATER, 0) > columns * 0.5, "Poca agua");
        helper.assertTrue(count.getOrDefault(ModBlocks.CALAMITES.get(), 0) > columns * 0.4, "Pocas calamites");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "refugio", timeoutTicks = 6000)
    public static void elRefugioEsVerde(GameTestHelper helper) {
        Map<Block, Integer> count = survey(helper, PasadoTests.past(helper, Era.QUEMADO), ModBiomes.LAST_REFUGE);
        int columns = count.getOrDefault(Blocks.AIR, 0);
        helper.assertTrue(columns > 200, "Bioma chico: " + columns);
        helper.assertTrue(count.getOrDefault(ModBlocks.PSARONIUS_TRUNK.get(), 0) > 10 && count.getOrDefault(Blocks.MOSS_BLOCK, 0) > 10, "Refugio pelado");
        helper.succeed();
    }
}
