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
import io.github.yol17.finalera.world.ModBiomes;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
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
    private static ServerLevel past(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel existing = server.getLevel(ModBiomes.PAST);
        if (existing != null) {
            return existing;
        }
        try (Reader reader = new InputStreamReader(PasadoTests.class.getResourceAsStream("/data/finalera/dimension/past.json"))) {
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
                    new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), ModBiomes.PAST, stem, quiet, false,
                    BiomeManager.obfuscateSeed(server.overworld().getSeed()), List.of(), false, null);
            server.forgeGetWorldMap().put(ModBiomes.PAST, past);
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

            DimensionTransition trip = RiftTravel.through(level, player, skeleton.riftPos());
            helper.assertTrue(trip.newLevel() == past(helper), "No lleva al pasado");
            BlockPos exit = RiftLinks.get(level.getServer()).past(skeleton.riftPos());
            helper.assertTrue(past(helper).getBlockState(exit).is(ModBlocks.RIFT.get()), "No hay grieta de vuelta");
            helper.assertTrue(trip.pos().distanceTo(exit.getCenter()) < 12.0, "Aparece lejos de la grieta");
            helper.assertTrue(Math.abs(exit.getX() - skull.getX()) <= 104 && Math.abs(exit.getZ() - skull.getZ()) <= 104, "Otro lugar");

            level.setBlockAndUpdate(skull, Blocks.AIR.defaultBlockState());
            helper.assertFalse(level.getBlockState(skeleton.riftPos()).is(ModBlocks.RIFT.get()), "Sin cráneo tendría que cerrarse");
            DimensionTransition back = RiftTravel.through(past(helper), player, exit);
            helper.assertTrue(back.newLevel() == level && back.pos().distanceTo(skeleton.riftPos().getCenter()) < 12.0,
                    "La vuelta no depende del esqueleto");
        }
        helper.succeed();
    }

    private record Count(int logs, int leaves, int ground, int water, int plants, int modern) {
    }

    private static Count count(ServerLevel past, BlockPos center, int radius) {
        int logs = 0;
        int leaves = 0;
        int ground = 0;
        int water = 0;
        int plants = 0;
        int modern = 0;
        for (int x = center.getX() - radius; x < center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z < center.getZ() + radius; z++) {
                int top = past.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                for (int y = top; y > top - 30; y--) {
                    BlockState state = past.getBlockState(new BlockPos(x, y, z));
                    if (state.is(ModBlocks.ARAUCARIA_LOG.get())) logs++;
                    if (state.is(ModBlocks.ARAUCARIA_LEAVES.get())) leaves++;
                    if (state.is(Blocks.PODZOL) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.COARSE_DIRT)) ground++;
                    if (state.is(Blocks.WATER)) water++;
                    if (state.is(ModBlocks.CYCAD.get()) || state.is(ModBlocks.HORSETAIL.get()) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)) plants++;
                    if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.OAK_LOG) || state.is(Blocks.DANDELION)) modern++;
                }
            }
        }
        return new Count(logs, leaves, ground, water, plants, modern);
    }

    @GameTest(template = "prueba_vacia", batch = "biomas", timeoutTicks = 4000)
    public static void losCuatroBiomasSeGeneran(GameTestHelper helper) throws Exception {
        ServerLevel past = past(helper);
        for (ResourceKey<Biome> key : List.of(ModBiomes.ARAUCARIA_FOREST, ModBiomes.DRY_PLAINS, ModBiomes.HIGHLANDS, ModBiomes.KAWAS_SEA)) {
            Pair<BlockPos, Holder<Biome>> found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64);
            helper.assertTrue(found != null, "No aparece " + key.location());
            BlockPos center = found.getFirst();
            // Un poco hacia adentro, para no medir el borde del bioma.
            for (int[] step : new int[][] {{96, 0}, {-96, 0}, {0, 96}, {0, -96}}) {
                BlockPos moved = center.offset(step[0], 0, step[1]);
                if (past.getBiome(moved).is(key) && past.getBiome(moved.offset(step[0] / 2, 0, step[1] / 2)).is(key)) {
                    center = moved;
                    break;
                }
            }
            Count count = count(past, center, 40);
            int dinosaurs = past.getEntitiesOfClass(Dinosaur.class, new AABB(center).inflate(64.0, 200.0, 64.0)).size();
            System.out.println("BIOMA " + key.location().getPath() + " " + center.toShortString() + " " + count + " dinosaurios=" + dinosaurs);
            helper.assertTrue(count.modern == 0, "Hay plantas modernas en " + key.location());
            if (key == ModBiomes.ARAUCARIA_FOREST) {
                helper.assertTrue(count.logs > 100 && count.leaves > 500, "Pocas araucarias: " + count);
                helper.assertTrue(count.ground > 2000 && count.plants > 50, "Suelo o plantas: " + count);
            }
            if (key == ModBiomes.ARAUCARIA_FOREST) {
                BlockPos lagoon = findLagoon(past, center);
                helper.assertTrue(lagoon != null, "No hay ninguna laguna en el bosque");
                System.out.println("BIOMA laguna " + lagoon.toShortString());
                center = lagoon;
            }
            dump(past, center, key.location().getPath(), key == ModBiomes.ARAUCARIA_FOREST ? 32 : 24);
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
