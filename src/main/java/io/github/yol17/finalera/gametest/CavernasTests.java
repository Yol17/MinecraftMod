package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.CaveSite;
import io.github.yol17.finalera.world.CaveSites;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraTerrain;
import io.github.yol17.finalera.world.PaleoMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Censo de las cavernas gigantes: cuántas hay, de qué tamaño y de qué tipo. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CavernasTests {
    /** El corte entero del mapa, de la cordillera al océano, en cubos de cuatro bloques. */
    private static final int STEP = 4;
    private static final int WIDE = 192;
    private static final int LONG = 1050;
    private static final int TALL = 40;
    private static final int LOW = -58;
    private static final int X0 = -384;
    private static final int Z0 = 1050 - PaleoMap.PERIOD;

    /** Una caverna: lo que se puede recorrer con una caja libre de 20 x 12 x 20 bloques. */
    record Cavern(int volume, int long_, int tall, int y, String kind, String where) {
    }

    private static int at(int x, int y, int z) {
        return (x * LONG + z) * TALL + y;
    }

    /** Lo hueco bajo tierra, con aire o con agua. Arma solo la roca de cada chunk, sin ponerlo en el mundo. */
    private static boolean[] hollow(ServerLevel past, RandomState state) {
        boolean[] open = new boolean[WIDE * LONG * TALL];
        var generator = past.getChunkSource().getGenerator();
        // Sin estructuras: así no hace falta tocar los chunks de verdad.
        StructureManager none = new StructureManager(past, past.getServer().getWorldData().worldGenOptions(), null) {
            @Override
            public List<StructureStart> startsForStructure(ChunkPos pos, Predicate<Structure> predicate) {
                return List.of();
            }
        };
        List<ChunkPos> all = new ArrayList<>();
        for (int cx = X0 >> 4; cx <= X0 + WIDE * STEP - 1 >> 4; cx++) {
            for (int cz = Z0 >> 4; cz <= Z0 + LONG * STEP - 1 >> 4; cz++) {
                all.add(new ChunkPos(cx, cz));
            }
        }
        for (int from = 0; from < all.size(); from += 64) {
            all.subList(from, Math.min(all.size(), from + 64)).stream()
                    .map(pos -> generator.fillFromNoise(Blender.empty(), state, none, new ProtoChunk(pos, UpgradeData.EMPTY, past, past.registryAccess().registryOrThrow(Registries.BIOME), null)))
                    .toList().forEach(ready -> read(ready.join(), open));
        }
        return open;
    }

    private static void read(ChunkAccess chunk, boolean[] open) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bx = chunk.getPos().getMinBlockX(); bx <= chunk.getPos().getMaxBlockX(); bx++) {
            for (int bz = chunk.getPos().getMinBlockZ(); bz <= chunk.getPos().getMaxBlockZ(); bz++) {
                int x = bx - X0;
                int z = bz - Z0;
                if (x < 0 || z < 0 || x % STEP != 0 || z % STEP != 0 || x / STEP >= WIDE || z / STEP >= LONG) {
                    continue;
                }
                boolean covered = false;
                for (int y = 200; y >= LOW; y--) {
                    BlockState block = chunk.getBlockState(pos.set(bx, y, bz));
                    boolean solid = !block.isAir() && block.getFluidState().isEmpty();
                    covered |= solid;
                    if ((y - LOW) % STEP == 0 && (y - LOW) / STEP < TALL) {
                        open[at(x / STEP, (y - LOW) / STEP, z / STEP)] = covered && !solid;
                    }
                }
            }
        }
    }

    private static List<CaveSite> dig(ServerLevel past, boolean[] open) {
        java.util.Set<CaveSite> sites = new java.util.LinkedHashSet<>();
        for (int cx = X0; cx < X0 + WIDE * STEP; cx += 16) {
            for (int cz = Z0; cz < Z0 + LONG * STEP; cz += 16) {
                sites.addAll(CaveSites.touching(past, cx, cz));
            }
        }
        for (CaveSite site : sites) {
            int reach = site.kind.reach / STEP + 1;
            int cx = Math.floorDiv(site.mouth.getX() - X0, STEP);
            int cz = Math.floorDiv(site.mouth.getZ() - Z0, STEP);
            for (int x = Math.max(0, cx - reach); x <= Math.min(WIDE - 1, cx + reach); x++) {
                for (int z = Math.max(0, cz - reach); z <= Math.min(LONG - 1, cz + reach); z++) {
                    for (int y = 0; y < TALL; y++) {
                        if (LOW + y * STEP < site.mouth.getY() + 1 || site.kind.isCavern()) {
                            open[at(x, y, z)] |= site.open(X0 + x * STEP, LOW + y * STEP, Z0 + z * STEP);
                        }
                    }
                }
            }
        }
        return new ArrayList<>(sites);
    }

    /** Achica o agranda a lo largo de un eje. */
    private static boolean[] pass(boolean[] from, int axis, int half, boolean grow) {
        boolean[] to = new boolean[from.length];
        IntStream.range(0, WIDE).parallel().forEach(x -> {
            for (int z = 0; z < LONG; z++) {
                for (int y = 0; y < TALL; y++) {
                    boolean all = true;
                    boolean any = false;
                    for (int d = -half; d <= half; d++) {
                        int px = axis == 0 ? x + d : x;
                        int py = axis == 1 ? y + d : y;
                        int pz = axis == 2 ? z + d : z;
                        boolean value = px >= 0 && px < WIDE && py >= 0 && py < TALL && pz >= 0 && pz < LONG && from[at(px, py, pz)];
                        all &= value;
                        any |= value;
                    }
                    to[at(x, y, z)] = grow ? any : all;
                }
            }
        });
        return to;
    }

    static List<Cavern> census(boolean[] open, List<CaveSite> sites) {
        boolean[] big = open;
        for (boolean grow : new boolean[] {false, true}) {
            big = pass(pass(pass(big, 0, 2, grow), 1, 1, grow), 2, 2, grow);
        }
        List<Cavern> found = new ArrayList<>();
        int[] queue = new int[big.length];
        for (int start = 0; start < big.length; start++) {
            if (!big[start]) {
                continue;
            }
            int head = 0;
            int tail = 0;
            queue[tail++] = start;
            big[start] = false;
            int[] min = {9999, 9999, 9999};
            int[] max = {-1, -1, -1};
            while (head < tail) {
                int cell = queue[head++];
                int y = cell % TALL;
                int z = cell / TALL % LONG;
                int x = cell / TALL / LONG;
                int[] here = {x, y, z};
                for (int i = 0; i < 3; i++) {
                    min[i] = Math.min(min[i], here[i]);
                    max[i] = Math.max(max[i], here[i]);
                }
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    int nz = z + d[2];
                    if (nx >= 0 && nx < WIDE && ny >= 0 && ny < TALL && nz >= 0 && nz < LONG && big[at(nx, ny, nz)]) {
                        big[at(nx, ny, nz)] = false;
                        queue[tail++] = at(nx, ny, nz);
                    }
                }
            }
            String kind = "NINGUNO";
            for (CaveSite site : sites) {
                int x = Math.floorDiv(site.heart.getX() - X0, STEP);
                int y = Math.floorDiv(site.heart.getY() - LOW, STEP);
                int z = Math.floorDiv(site.heart.getZ() - Z0, STEP);
                if (site.kind.isCavern() && x >= min[0] - 2 && x <= max[0] + 2 && y >= min[1] - 2 && y <= max[1] + 2 && z >= min[2] - 2 && z <= max[2] + 2) {
                    kind = site.kind.name();
                }
            }
            found.add(new Cavern(tail * STEP * STEP * STEP, Math.max(max[0] - min[0], max[2] - min[2]) * STEP + STEP, (max[1] - min[1] + 1) * STEP, LOW + (min[1] + max[1]) / 2 * STEP, kind,
                    (X0 + (min[0] + max[0]) / 2 * STEP) + " " + (LOW + (min[1] + max[1]) / 2 * STEP) + " " + (Z0 + (min[2] + max[2]) / 2 * STEP)));
        }
        return found;
    }

    private static void report(String title, List<Cavern> found) {
        int[] volumes = found.stream().mapToInt(Cavern::volume).sorted().toArray();
        double area = WIDE * STEP * (double) LONG * STEP / 1.0e6;
        System.out.println(String.format(Locale.ROOT, "BIOMA cavernas %s: %d (%.1f por km2); volumen total %d; mediana %d; mayor %d; de mas de 20000: %d; de mas de 60000: %d", title, volumes.length, volumes.length / area,
                Arrays.stream(volumes).asLongStream().sum(), volumes.length == 0 ? 0 : volumes[volumes.length / 2], volumes.length == 0 ? 0 : volumes[volumes.length - 1],
                Arrays.stream(volumes).filter(v -> v > 20000).count(), Arrays.stream(volumes).filter(v -> v > 60000).count()));
        Map<String, List<Cavern>> kinds = new TreeMap<>();
        found.forEach(cavern -> kinds.computeIfAbsent(cavern.kind, k -> new ArrayList<>()).add(cavern));
        kinds.forEach((kind, list) -> System.out.println(String.format(Locale.ROOT, "BIOMA cavernas %s   %s: %d; volumen %d a %d (medio %.0f); largo medio %.0f, mayor %d; alto medio %.0f, mayor %d; altura media y=%.0f", title, kind, list.size(),
                list.stream().mapToInt(Cavern::volume).min().orElse(0), list.stream().mapToInt(Cavern::volume).max().orElse(0), list.stream().mapToInt(Cavern::volume).average().orElse(0),
                list.stream().mapToInt(Cavern::long_).average().orElse(0), list.stream().mapToInt(Cavern::long_).max().orElse(0), list.stream().mapToInt(Cavern::tall).average().orElse(0), list.stream().mapToInt(Cavern::tall).max().orElse(0),
                list.stream().mapToInt(Cavern::y).average().orElse(0))));
    }

    @GameTest(template = "prueba_vacia", batch = "cavernas_310", timeoutTicks = 24000)
    public static void censo310(GameTestHelper helper) {
        measure(helper, Era.PANTANO, 0.0);
    }

    @GameTest(template = "prueba_vacia", batch = "cavernas_305", timeoutTicks = 24000)
    public static void censo305(GameTestHelper helper) {
        measure(helper, Era.QUEMADO, 0.0);
    }

    private static void measure(GameTestHelper helper, Era era, double... others) {
        ServerLevel past = PasadoTests.past(helper, era);
        long start = System.nanoTime();
        int before = 0;
        for (double amount : others) {
            boolean[] natural = hollow(past, EraTerrain.withCaverns(past, era, amount));
            long hollow = 0;
            for (boolean cell : natural) {
                hollow += cell ? 1 : 0;
            }
            List<Cavern> found = census(natural, List.of());
            System.out.println("BIOMA cavernas " + era + " con " + amount + ": hueco total " + hollow * 64);
            report(era + " con " + amount, found);
            before = amount == 0.0 ? found.size() : before;
        }
        boolean[] now = hollow(past, past.getChunkSource().randomState());
        report(era + " ahora sin las nuestras", census(now, List.of()));
        List<CaveSite> sites = dig(past, now);
        long hollow = 0;
        for (boolean cell : now) {
            hollow += cell ? 1 : 0;
        }
        List<Cavern> found = census(now, sites);
        System.out.println("BIOMA cavernas " + era + " ahora: hueco total " + hollow * 64 + "; sitios " + sites.stream().collect(java.util.stream.Collectors.groupingBy(site -> site.kind, TreeMap::new, java.util.stream.Collectors.counting())));
        report(era + " ahora", found);
        found.stream().filter(cavern -> cavern.kind.equals("NINGUNO")).sorted(java.util.Comparator.comparingInt(Cavern::volume).reversed()).limit(6)
                .forEach(cavern -> System.out.println("BIOMA cavernas " + era + " sin tipo: " + cavern));
        System.out.println("BIOMA cavernas " + era + ": el censo tardó " + (System.nanoTime() - start) / 1000000 + " ms");
        helper.assertTrue(found.size() * 2 <= before, "Siguen siendo muchas: " + found.size() + " de " + before);
        helper.succeed();
    }

    /** Cada tipo existe de verdad en el mundo generado: el hueco está donde dice la cuenta, y no se inunda. */
    @GameTest(template = "prueba_vacia", batch = "cavernas_tipos", timeoutTicks = 24000)
    public static void lasCuatroSeAbren(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        for (CaveSite.Kind kind : CaveSite.Kind.values()) {
            if (!kind.isCavern()) {
                continue;
            }
            CaveSite site = CaveSites.nearest(past, kind, BlockPos.ZERO, 3000);
            helper.assertTrue(site != null, "No hay ninguna caverna " + kind);
            int air = 0;
            int water = 0;
            int filled = 0;
            for (BlockPos pos : BlockPos.betweenClosed(site.heart.offset(-kind.reach, -18, -kind.reach), site.heart.offset(kind.reach, 17, kind.reach))) {
                if (site.open(pos.getX(), pos.getY(), pos.getZ())) {
                    var state = past.getChunk(pos).getBlockState(pos);
                    if (!state.getFluidState().isEmpty()) {
                        water++;
                    } else if (state.blocksMotion()) {
                        filled++;
                    } else {
                        air++;
                    }
                }
            }
            System.out.println("BIOMA caverna " + site + ": aire " + air + ", agua " + water + ", tapado " + filled);
            helper.assertTrue(air > 9000 && filled * 6 < air, kind + " no quedó abierta: " + air + " y tapado " + filled);
            helper.assertTrue(kind == CaveSite.Kind.LAKE ? water > 3000 : water * 12 < air, kind + " tiene mal el agua: " + water);
        }
        helper.succeed();
    }
}
