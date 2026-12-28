package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.CaveFillingFeature;
import io.github.yol17.finalera.world.CaveRoof;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Que ninguna cueva quede vacía, que no se amontonen animales y que generar el terreno no se vuelva lento. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CuevasComunesTests {
    private static final int FAR = 12;
    private static final List<ResourceKey<Biome>> BIOMES = List.of(ModBiomes.COAL_SWAMP, ModBiomes.CALAMITES_MARSH, ModBiomes.PANGEA_RANGE, ModBiomes.BURNT_UPLAND, ModBiomes.LAST_REFUGE, ModBiomes.PANGEA_RANGE_305);

    /** Lo que cuenta como algo para ver. El carbón y las demás menas no. */
    private static Set<Block> things() {
        return Set.of(ModBlocks.LOOSE_ROCKS.get(), ModBlocks.SEEP.get(), ModBlocks.RUST_STAIN.get(), ModBlocks.RIPPLED_SANDSTONE.get(), ModBlocks.ROOTED_CLAY.get(), ModBlocks.FERN_SHALE.get(), ModBlocks.CAST_LOG.get(),
                ModBlocks.MILKY_QUARTZ.get(), ModBlocks.FOOTPRINTS.get(), ModBlocks.STIGMARIA_ROOT.get(), ModBlocks.EXUVIA.get(), Blocks.MUD, ModBlocks.FOSSIL_NODULE.get(),
                ModBlocks.VIVIANITE.get(), ModBlocks.PYRITE_SUN.get(), ModBlocks.CAVE_PEARLS.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get(), ModBlocks.VEIN_QUARTZ.get(), ModBlocks.GYPSUM_FLOWER.get(),
                ModBlocks.STALACTITE.get(), ModBlocks.CAVE_COLUMN.get(), ModBlocks.STONE_CURTAIN.get());
    }

    /** Lugares elegidos al azar donde se puede estar parado adentro de una cueva, entre esas alturas. */
    static List<BlockPos> spots(ServerLevel past, BlockPos center, ResourceKey<Biome> key, int low, int high, int most, long seed) {
        Random random = new Random(seed);
        List<BlockPos> found = new ArrayList<>();
        for (int i = 0; i < 60000 && found.size() < most; i++) {
            BlockPos pos = new BlockPos(center.getX() + random.nextInt(112) - 56, low + random.nextInt(high - low), center.getZ() + random.nextInt(112) - 56);
            past.getChunk(pos);
            if (past.isEmptyBlock(pos.above()) && !past.getBlockState(pos).blocksMotion() && past.getFluidState(pos).isEmpty() && past.getBlockState(pos.below()).isSolid() && CaveRoof.covers(past, pos.above())
                    && past.getBiome(pos.atY(64)).is(key) && pos.getY() < past.getChunk(pos).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, pos.getX() & 15, pos.getZ() & 15) - 5) {
                found.add(pos);
            }
        }
        return found;
    }

    /** ¿Se ve ese bloque desde ahí? Prueba con cada cara que da al aire. */
    private static boolean sees(ServerLevel past, Vec3 eye, BlockPos pos) {
        for (Direction side : Direction.values()) {
            Vec3 face = Vec3.atCenterOf(pos).add(side.getStepX() * 0.45, side.getStepY() * 0.45, side.getStepZ() * 0.45);
            HitResult hit = past.clip(new ClipContext(eye, face, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS || hit instanceof net.minecraft.world.phys.BlockHitResult block && block.getBlockPos().equals(pos)) {
                return true;
            }
        }
        return false;
    }

    /** Hacia donde hay más lugar. Es para donde uno camina, y lo que va a tener en la pantalla. */
    static Vec3 ahead(ServerLevel past, Vec3 eye) {
        Vec3 best = new Vec3(1.0, 0.0, 0.0);
        double far = -1.0;
        for (int i = 0; i < 16; i++) {
            Vec3 way = new Vec3(Math.cos(i * Math.PI / 8.0), 0.0, Math.sin(i * Math.PI / 8.0));
            double reach = past.clip(new ClipContext(eye, eye.add(way.scale(20.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getLocation().distanceTo(eye);
            if (reach > far) {
                far = reach;
                best = way;
            }
        }
        return best;
    }

    /** Lo que se ve sin girar la cabeza: unos cuarenta y cinco grados para cada lado. */
    private static int inFront(ServerLevel past, BlockPos spot) {
        Vec3 eye = Vec3.atBottomCenterOf(spot).add(0.0, 1.6, 0.0);
        Vec3 way = ahead(past, eye);
        Set<Block> found = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-FAR, -FAR, -FAR), spot.offset(FAR, FAR, FAR))) {
            Block block = past.getBlockState(pos).getBlock();
            Vec3 to = Vec3.atCenterOf(pos).subtract(eye);
            if (things().contains(block) && !found.contains(block) && to.length() < FAR && to.normalize().dot(way) > 0.7 && sees(past, eye, pos)) {
                found.add(block);
            }
        }
        return found.size();
    }

    private static Set<Block> seen(ServerLevel past, BlockPos spot) {
        Vec3 eye = Vec3.atBottomCenterOf(spot).add(0.0, 1.6, 0.0);
        Set<Block> things = things();
        Set<Block> found = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-FAR, -FAR, -FAR), spot.offset(FAR, FAR, FAR))) {
            Block block = past.getBlockState(pos).getBlock();
            if (things.contains(block) && !found.contains(block) && Vec3.atCenterOf(pos).closerThan(eye, FAR) && sees(past, eye, pos)) {
                found.add(block);
            }
        }
        return found;
    }

    @GameTest(template = "prueba_vacia", batch = "cuevas_comunes", timeoutTicks = 12000)
    public static void enTodaCuevaHayAlgoParaVer(GameTestHelper helper) {
        StringBuilder poor = new StringBuilder();
        int all = 0;
        int enough = 0;
        int facing = 0;
        int blank = 0;
        for (ResourceKey<Biome> key : BIOMES) {
            ServerLevel past = PasadoTests.past(helper, Era.with(key));
            BlockPos center = PasadoTests.find(helper, past, key);
            for (int[] band : new int[][] {{-58, -20}, {-20, 0}, {0, 20}, {20, 45}, {45, 70}}) {
                List<BlockPos> spots = spots(past, center, key, band[0], band[1], 40, key.location().hashCode() + band[0]);
                int[] histogram = new int[4];
                int[] front = new int[4];
                Map<String, Integer> what = new TreeMap<>();
                BlockPos worst = null;
                for (BlockPos spot : spots) {
                    Set<Block> found = seen(past, spot);
                    histogram[Math.min(3, found.size())]++;
                    front[Math.min(3, inFront(past, spot))]++;
                    found.forEach(block -> what.merge(BuiltInRegistries.BLOCK.getKey(block).getPath(), 1, Integer::sum));
                    worst = found.size() < 3 ? spot : worst;
                }
                all += spots.size();
                blank += front[0];
                facing += front[2] + front[3];
                enough += histogram[3];
                System.out.println("BIOMA vista " + key.location().getPath() + " y " + band[0] + " a " + band[1] + ": " + spots.size() + " lugares; con 0/1/2/3+ cosas " + histogram[0] + "/" + histogram[1] + "/" + histogram[2] + "/" + histogram[3] + "; de frente " + front[0] + "/" + front[1] + "/" + front[2] + "/" + front[3]
                        + (worst == null ? "" : ", flojo en " + worst.toShortString()) + "; " + what);
                if (spots.size() >= 10 && histogram[3] < spots.size() * 0.9) {
                    poor.append(' ').append(key.location().getPath()).append(" y ").append(band[0]).append(": ").append(histogram[3]).append(" de ").append(spots.size()).append(';');
                }
            }
        }
        System.out.println("BIOMA vista total: " + enough + " de " + all + " lugares con 3 cosas o más; sin girar la cabeza, " + facing + " ven al menos 2 y " + blank + " ninguna");
        helper.assertTrue(blank < all * 0.05 && facing > all * 0.85, "Mirando para adelante se ve poco: " + facing + " de " + all + " ven dos cosas, y " + blank + " ninguna");
        helper.assertTrue(all > 500, "Muy pocos lugares para medir: " + all);
        helper.assertTrue(poor.isEmpty() && enough >= all * 0.97, "Cuevas flojas, " + enough + " de " + all + ":" + poor);
        helper.succeed();
    }

    /** Compara, en terreno recién hecho, lo que tarda el relleno con lo que tarda el chunk entero. */
    @GameTest(template = "prueba_vacia", batch = "cuevas_tiempo", timeoutTicks = 12000)
    public static void generarElTerrenoNoSeVuelveLento(GameTestHelper helper) {
        Map<EntityType<?>, Integer> born = new HashMap<>();
        for (ResourceKey<Biome> key : List.of(ModBiomes.COAL_SWAMP, ModBiomes.PANGEA_RANGE)) {
            ServerLevel past = PasadoTests.past(helper, Era.with(key));
            BlockPos center = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(-9000, 80, 0), 6400, 64, 64).getFirst();
            Consumer<EntityJoinLevelEvent> census = event -> {
                if (event.getLevel() == past && event.getEntity() instanceof net.minecraft.world.entity.Mob mob && mob.isPersistenceRequired()) {
                    born.merge(event.getEntity().getType(), 1, Integer::sum);
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, EntityJoinLevelEvent.class, census);
            born.clear();
            // Unos chunks antes, para que el código ya esté caliente.
            for (int i = 0; i < 40; i++) {
                past.getChunk((center.getX() >> 4) + 40 + i % 8, (center.getZ() >> 4) + i / 8);
            }
            long filling = CaveFillingFeature.NANOS.get();
            long chunks = CaveFillingFeature.CHUNKS.get();
            long start = System.nanoTime();
            for (int cx = 0; cx < 14; cx++) {
                for (int cz = 0; cz < 14; cz++) {
                    past.getChunk((center.getX() >> 4) + cx, (center.getZ() >> 4) + cz);
                }
            }
            NeoForge.EVENT_BUS.unregister(census);
            double total = (System.nanoTime() - start) / 1.0E6;
            long count = CaveFillingFeature.CHUNKS.get() - chunks;
            double mine = (CaveFillingFeature.NANOS.get() - filling) / 1.0E6;
            String report = String.format(java.util.Locale.ROOT, "%s: %d chunks en %.0f ms (%.1f cada uno); el relleno de cuevas %.2f ms por chunk, %.1f%% del total", key.location().getPath(), count, total, total / count, mine / count, mine * 100.0 / total);
            int animals = born.values().stream().mapToInt(Integer::intValue).sum();
            StringBuilder names = new StringBuilder();
            born.forEach((type, many) -> names.append(' ').append(EntityType.getKey(type).getPath()).append('=').append(many));
            System.out.println("BIOMA tiempo " + report + "; animales de cueva" + names);
            helper.assertTrue(count > 100, "Pocos chunks nuevos: " + count);
            helper.assertTrue(mine / total < 0.08, "El relleno de las cuevas es lento: " + report);
            helper.assertTrue(animals > 0 && animals < count / 4, "Animales de cueva: " + animals + " en " + count + " chunks");
        }
        helper.succeed();
    }

    /** Las rarezas siguen siendo raras. */
    @GameTest(template = "prueba_vacia", batch = "cuevas_raras", timeoutTicks = 12000)
    public static void loRaroSigueSiendoRaro(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        Map<Block, Integer> count = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 80, -58, center.getZ() - 80, center.getX() + 79, 70, center.getZ() + 79)) {
            past.getChunk(pos);
            count.merge(past.getBlockState(pos).getBlock(), 1, Integer::sum);
        }
        int trunks = count.getOrDefault(ModBlocks.CAST_LOG.get(), 0);
        int prints = count.getOrDefault(ModBlocks.FOOTPRINTS.get(), 0);
        int suns = count.getOrDefault(ModBlocks.PYRITE_SUN.get(), 0);
        int blue = count.getOrDefault(ModBlocks.VIVIANITE.get(), 0);
        System.out.println("BIOMA raro en 160x160: troncos de piedra " + trunks + ", huellas " + prints + ", soles " + suns + ", vivianita " + blue + ", piedras " + count.getOrDefault(ModBlocks.LOOSE_ROCKS.get(), 0)
                + ", goteras " + count.getOrDefault(ModBlocks.SEEP.get(), 0) + ", óxido " + count.getOrDefault(ModBlocks.RUST_STAIN.get(), 0) + ", raíces " + count.getOrDefault(ModBlocks.STIGMARIA_ROOT.get(), 0)
                + ", helechos " + count.getOrDefault(ModBlocks.FERN_SHALE.get(), 0) + ", ondas " + count.getOrDefault(ModBlocks.RIPPLED_SANDSTONE.get(), 0) + ", arcilla con raíces " + count.getOrDefault(ModBlocks.ROOTED_CLAY.get(), 0));
        helper.assertTrue(trunks > 0 && prints > 3, "No salen troncos o huellas: " + trunks + ", " + prints);
        // Lo mismo que antes de llenar las cuevas: salvo una veta con gas en el medio, unos pocos cada cien metros.
        helper.assertTrue(suns < 90 && blue < 120, "Dejaron de ser especiales: soles " + suns + ", vivianita " + blue);
        helper.succeed();
    }
}
