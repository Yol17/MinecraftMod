package io.github.yol17.finalera.gametest;

import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.BrushHandler;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.rift.RiftLinks;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.rift.Skeleton;
import io.github.yol17.finalera.world.Era;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class PasadoTests {
    /** El servidor de pruebas ignora las dimensiones de los mods, así que la arma con el mismo archivo que usa el juego. */
    static ServerLevel past(GameTestHelper helper, Era era) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel existing = server.getLevel(era.dimension);
        if (existing != null) {
            return existing;
        }
        try (Reader reader = new InputStreamReader(PasadoTests.class.getResourceAsStream("/data/finalera/dimension/" + era.dimension.location().getPath() + ".json"))) {
            LevelStem stem = LevelStem.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                    JsonParser.parseReader(reader)).getOrThrow();
            ChunkProgressListener quiet = new ChunkProgressListener() {
                @Override
                public void updateSpawnPos(ChunkPos center) {
                }

                @Override
                public void onStatusChange(ChunkPos pos, ChunkStatus status) {
                }

                @Override
                public void start() {
                }

                @Override
                public void stop() {
                }
            };
            ServerLevel past = new ServerLevel(server, (Executor) field("executor").get(server),
                    (LevelStorageSource.LevelStorageAccess) field("storageSource").get(server),
                    new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), era.dimension, stem, quiet, false,
                    BiomeManager.obfuscateSeed(server.overworld().getSeed()), List.of(), false, null);
            server.forgeGetWorldMap().put(era.dimension, past);
            server.markWorldsDirty();
            return past;
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException("No se pudo crear el pasado", e);
        }
    }

    private static Field field(String name) throws ReflectiveOperationException {
        Field field = MinecraftServer.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    @GameTest(template = "prueba_grande", batch = "grieta", timeoutTicks = 1200)
    public static void elEsqueletoCompletoAbreLaGrieta(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (Species species : Species.values()) {
            BlockPos skull = helper.absolutePos(new BlockPos(3, 1, 4 + species.ordinal() * 6));
            BlockState state = ModBlocks.FOSSILS.get(species).get().defaultBlockState().setValue(FossilBlock.FACING, Direction.NORTH);
            Skeleton skeleton = Skeleton.of(state.setValue(FossilBlock.BONE, FossilBone.SKULL), skull);
            for (FossilBone bone : FossilBone.values()) {
                if (bone != FossilBone.LEG) {
                    level.setBlockAndUpdate(skeleton.piece(bone), state.setValue(FossilBlock.BONE, bone).setValue(FossilBlock.COVER, 1));
                    BrushHandler.brush(level, skeleton.piece(bone));
                }
            }
            helper.assertTrue(skeleton.missing(level).equals(List.of(FossilBone.LEG)), "Falta: " + skeleton.missing(level));
            helper.assertFalse(level.getBlockState(skeleton.riftPos()).is(ModBlocks.RIFT.get()), "Se abrió incompleto");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack leg = ModItems.bone(species, FossilBone.LEG, BoneCondition.CRACKED);
            player.setItemInHand(InteractionHand.MAIN_HAND, leg);
            level.getBlockState(skull).useItemOn(leg, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(skull.getCenter(), Direction.UP, skull, false));
            helper.assertTrue(level.getBlockState(skeleton.riftPos()).is(ModBlocks.RIFT.get()), "No se abrió la grieta de " + species);

            for (Era any : Era.values()) {
                past(helper, any);
            }
            DimensionTransition trip = RiftTravel.through(level, player, skeleton.riftPos());
            Era era = Era.of(species);
            helper.assertTrue(trip.newLevel() == past(helper, era), "No lleva a la época de " + species);
            BlockPos exit = RiftLinks.get(level.getServer()).past(era, skeleton.riftPos());
            helper.assertTrue(past(helper, era).getBlockState(exit).is(ModBlocks.RIFT.get()), "No hay grieta de vuelta");
            helper.assertTrue(trip.pos().distanceTo(exit.getCenter()) < 12.0, "Aparece lejos de la grieta");
            helper.assertTrue(Math.abs(exit.getX() - skull.getX()) <= 104 && Math.abs(exit.getZ() - skull.getZ()) <= 104, "Otro lugar");

            level.setBlockAndUpdate(skull, Blocks.AIR.defaultBlockState());
            helper.assertFalse(level.getBlockState(skeleton.riftPos()).is(ModBlocks.RIFT.get()), "Sin cráneo tendría que cerrarse");
            DimensionTransition back = RiftTravel.through(past(helper, era), player, exit);
            helper.assertTrue(back.newLevel() == level && back.pos().distanceTo(skeleton.riftPos().getCenter()) < 12.0,
                    "La vuelta no depende del esqueleto");
        }
        helper.succeed();
    }

    /** Plantas y bloques que no pueden aparecer en ninguna época. */
    private static final Set<Block> MODERN = Set.of(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.OAK_LOG, Blocks.DANDELION, Blocks.LILY_PAD);
    private static final int REACH = 40;

    private static Map<Block, Integer> count(ServerLevel past, BlockPos center) {
        Map<Block, Integer> blocks = new HashMap<>();
        for (int x = center.getX() - REACH; x < center.getX() + REACH; x++) {
            for (int z = center.getZ() - REACH; z < center.getZ() + REACH; z++) {
                int top = past.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                for (int y = top + 1; y > top - 30; y--) {
                    blocks.merge(past.getBlockState(new BlockPos(x, y, z)).getBlock(), 1, Integer::sum);
                }
            }
        }
        return blocks;
    }

    private static int sum(Map<Block, Integer> count, Block... blocks) {
        int total = 0;
        for (Block block : blocks) {
            total += count.getOrDefault(block, 0);
        }
        return total;
    }

    private static final Map<Era, List<String>> BIOMES = Map.of(
            Era.COLONIA, List.of("araucaria_forest", "dry_plains", "highlands", "kawas_sea"),
            Era.AMARGA, List.of("amarga_woodland", "amarga_floodplain", "amarga_hills", "amarga_lake"),
            Era.ANACLETO, List.of("anacleto_woodland", "anacleto_red_plain", "anacleto_hills", "anacleto_lake"));

    private static BlockPos find(GameTestHelper helper, ServerLevel past, String name) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name));
        Pair<BlockPos, Holder<Biome>> found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64);
        helper.assertTrue(found != null, "No aparece " + name);
        BlockPos center = found.getFirst();
        // Un poco hacia adentro, para no medir el borde del bioma.
        for (int[] step : new int[][] {{96, 0}, {-96, 0}, {0, 96}, {0, -96}}) {
            BlockPos moved = center.offset(step[0], 0, step[1]);
            if (past.getBiome(moved).is(key) && past.getBiome(moved.offset(step[0] / 2, 0, step[1] / 2)).is(key)) {
                center = moved;
                break;
            }
        }
        if (name.endsWith("_lake") || name.endsWith("_sea")) {
            return center;
        }
        // En los biomas de tierra, un lugar sin un río grande encima.
        for (int ring = 0; ring < 12; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    BlockPos moved = center.offset(dx * 32, 0, dz * 32);
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring && past.getBiome(moved).is(key) && dry(past, moved)) {
                        return moved;
                    }
                }
            }
        }
        return center;
    }

    private static boolean dry(ServerLevel past, BlockPos center) {
        for (int x = -24; x <= 24; x += 24) {
            for (int z = -24; z <= 24; z += 24) {
                if (past.getChunkSource().getGenerator().getBaseHeight(center.getX() + x, center.getZ() + z, Heightmap.Types.OCEAN_FLOOR_WG, past,
                        past.getChunkSource().randomState()) < 65) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void biomes(GameTestHelper helper, Era era, String... drawn) throws Exception {
        ServerLevel past = past(helper, era);
        for (String name : BIOMES.get(era)) {
            BlockPos center = find(helper, past, name);
            Map<Block, Integer> count = count(past, center);
            int trees = sum(count, ModBlocks.ARAUCARIA_LOG.get(), ModBlocks.CHEIROLEPIS_LOG.get(), ModBlocks.PALM_LOG.get());
            int leaves = sum(count, ModBlocks.ARAUCARIA_LEAVES.get(), ModBlocks.CHEIROLEPIS_LEAVES.get(), ModBlocks.PALM_LEAVES.get());
            int plants = sum(count, ModBlocks.CYCAD.get(), ModBlocks.HORSETAIL.get(), ModBlocks.DRY_FERN.get(), ModBlocks.TREE_FERN.get(),
                    ModBlocks.CATTAIL.get(), Blocks.FERN, Blocks.LARGE_FERN);
            System.out.println("BIOMA " + name + " " + center.toShortString() + " troncos=" + trees + " hojas=" + leaves + " plantas=" + plants
                    + " agua=" + sum(count, Blocks.WATER) + " fondo=" + sum(count, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP_PLANT)
                    + " flotantes=" + sum(count, ModBlocks.LOTUS.get(), ModBlocks.AZOLLA.get())
                    + " resina=" + sum(count, ModBlocks.RESIN_LOG.get()) + " nidos=" + sum(count, ModBlocks.NEST.get()));
            for (Block modern : MODERN) {
                helper.assertTrue(sum(count, modern) == 0, "Hay " + modern + " en " + name);
            }
            if (era == Era.AMARGA) {
                helper.assertTrue(sum(count, ModBlocks.PALM_LOG.get(), ModBlocks.LOTUS.get(), ModBlocks.CATTAIL.get()) == 0,
                        "Plantas con flor antes de tiempo en " + name);
            }
            if (name.equals(BIOMES.get(era).get(3))) {
                helper.assertTrue(sum(count, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP_PLANT) > 30, "Fondo vacío en " + name);
            }
            if (name.equals(BIOMES.get(era).get(0)) || name.equals("araucaria_forest")) {
                if (era == Era.COLONIA) {
                    BlockPos lagoon = findLagoon(past, center);
                    helper.assertTrue(lagoon != null, "No hay ninguna laguna en el bosque");
                    center = lagoon;
                } else {
                    helper.assertTrue(trees > 60 && leaves > 300 && plants > 50, "Bosque pobre: " + name + " " + trees + " " + leaves + " " + plants);
                }
            }
            if (List.of(drawn).contains(name)) {
                dump(past, center, name, 26);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "colonia", timeoutTicks = 4000)
    public static void biomasDeLaColonia(GameTestHelper helper) throws Exception {
        biomes(helper, Era.COLONIA, "araucaria_forest", "dry_plains");
    }

    @GameTest(template = "prueba_vacia", batch = "amarga", timeoutTicks = 4000)
    public static void biomasDeLaAmarga(GameTestHelper helper) throws Exception {
        biomes(helper, Era.AMARGA, "amarga_floodplain");
    }

    @GameTest(template = "prueba_vacia", batch = "anacleto", timeoutTicks = 4000)
    public static void biomasDeAnacleto(GameTestHelper helper) throws Exception {
        biomes(helper, Era.ANACLETO, "anacleto_red_plain");
    }

    /** Recorre un cuadrado grande de cada época: están, no se mezclan y no nacen encimados. */
    @GameTest(template = "prueba_vacia", batch = "manadas", timeoutTicks = 6000)
    public static void cadaEpocaTieneSuFaunaSinAmontonarse(GameTestHelper helper) {
        for (Species species : Species.values()) {
            ServerLevel past = past(helper, Era.of(species));
            BlockPos center = find(helper, past, BIOMES.get(Era.of(species)).get(2));
            int reach = 10;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    past.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
                }
            }
            List<Dinosaur> all = past.getEntitiesOfClass(Dinosaur.class, new AABB(center).inflate(reach * 16.0, 400.0, reach * 16.0));
            double nearest = Double.MAX_VALUE;
            for (Dinosaur one : all) {
                helper.assertTrue(one.species() == species, one.species() + " no es de " + Era.of(species));
                for (Dinosaur other : all) {
                    if (one != other) {
                        nearest = Math.min(nearest, Math.sqrt(one.distanceToSqr(other)));
                    }
                }
            }
            System.out.println("BIOMA manadas de " + species + ": " + all.size() + " en 336x336, distancia menor " + nearest);
            helper.assertTrue(!all.isEmpty() && all.size() <= 40, "Cantidad de " + species + ": " + all.size());
            double least = species == Species.GASPARINISAURA ? 1.2 : species == Species.AMARGASAURUS ? 6.0 : 30.0;
            helper.assertTrue(nearest > least, species + " a " + nearest + " bloques entre sí");
        }
        helper.succeed();
    }

    /** Las lagunas se reconocen por el fondo de barro. */
    private static BlockPos findLagoon(ServerLevel past, BlockPos center) {
        for (int ring = 0; ring <= 12; ring++) {
            for (int cx = -ring; cx <= ring; cx++) {
                for (int cz = -ring; cz <= ring; cz++) {
                    if (Math.max(Math.abs(cx), Math.abs(cz)) != ring) {
                        continue;
                    }
                    BlockPos corner = center.offset(cx * 16, 0, cz * 16);
                    past.getChunk(corner);
                    int mud = 0;
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            int floor = past.getHeight(Heightmap.Types.OCEAN_FLOOR, corner.getX() + x, corner.getZ() + z) - 1;
                            BlockState state = past.getBlockState(new BlockPos(corner.getX() + x, floor, corner.getZ() + z));
                            if ((state.is(Blocks.MUD) || state.is(Blocks.CLAY)) && past.getBlockState(new BlockPos(corner.getX() + x, floor + 1, corner.getZ() + z)).is(Blocks.WATER)) {
                                mud++;
                            }
                        }
                    }
                    if (mud > 40) {
                        return corner.offset(8, 0, 8);
                    }
                }
            }
        }
        return null;
    }

    /** Vuelca un pedazo de mundo al registro para poder dibujarlo afuera del juego. */
    private static void dump(ServerLevel past, BlockPos center, String name, int radius) throws Exception {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x = -radius; x < radius; x++) {
            for (int z = -radius; z < radius; z++) {
                int ground = past.getHeight(Heightmap.Types.OCEAN_FLOOR, center.getX() + x, center.getZ() + z);
                low = Math.min(low, ground);
                high = Math.max(high, past.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX() + x, center.getZ() + z));
            }
        }
        low = Math.max(low - 2, high - 70);
        List<String> palette = new ArrayList<>(List.of("air"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream zip = new GZIPOutputStream(bytes)) {
            for (int y = low; y <= high; y++) {
                for (int z = -radius; z < radius; z++) {
                    for (int x = -radius; x < radius; x++) {
                        BlockState state = past.getBlockState(new BlockPos(center.getX() + x, y, center.getZ() + z));
                        // Lo enterrado no se ve: va todo igual para que ocupe menos.
                        boolean buried = true;
                        for (Direction side : Direction.values()) {
                            buried &= past.getBlockState(new BlockPos(center.getX() + x, y, center.getZ() + z).relative(side)).isSolid();
                        }
                        String id = state.isAir() ? "air" : buried ? "stone" : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        if (!palette.contains(id)) {
                            palette.add(id);
                        }
                        zip.write(palette.indexOf(id));
                    }
                }
            }
        }
        System.out.println("MAPA " + name + " " + radius * 2 + " " + (high - low + 1) + " " + String.join(",", palette) + " "
                + Base64.getEncoder().encodeToString(bytes.toByteArray()));
    }
}
