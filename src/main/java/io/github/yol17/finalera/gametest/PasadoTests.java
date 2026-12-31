package io.github.yol17.finalera.gametest;

import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.BrushHandler;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.rift.RiftLinks;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.rift.Skeleton;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class PasadoTests {
    /** El servidor de pruebas ignora las dimensiones de los mods, así que la arma con el mismo archivo que usa el juego. */
    static ServerLevel past(GameTestHelper helper, Era era) {
        return world(helper, era.dimension);
    }

    static ServerLevel world(GameTestHelper helper, ResourceKey<net.minecraft.world.level.Level> dimension) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel existing = server.getLevel(dimension);
        if (existing != null) {
            return existing;
        }
        try (Reader reader = new InputStreamReader(PasadoTests.class.getResourceAsStream("/data/finalera/dimension/" + dimension.location().getPath() + ".json"))) {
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
                    new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), dimension, stem, quiet, false,
                    BiomeManager.obfuscateSeed(server.overworld().getSeed()), List.of(), false, null);
            if (Era.of(dimension) != null) {
                io.github.yol17.finalera.world.EraTerrain.apply(past, Era.of(dimension));
            }
            server.forgeGetWorldMap().put(dimension, past);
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
            BlockPos skull = helper.absolutePos(new BlockPos(2, 1, 9 + species.ordinal()));
            // Cada uno en otro bloque: la grieta recuerda a dónde llevó la primera vez.
            for (BlockPos old : BlockPos.betweenClosed(skull.offset(-1, 0, -5), skull.offset(14, 5, 5))) {
                level.setBlockAndUpdate(old, Blocks.AIR.defaultBlockState());
            }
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
            helper.assertTrue(RiftTravel.through(level, player, skeleton.riftPos()) == null, "La grieta del esqueleto no se sostiene sola");
            // Las grietas de partidas viejas siguen trayendo de vuelta.
            Era era = Era.of(species);
            BlockPos exit = RiftTravel.landing(past(helper, era), RiftTravel.home(past(helper, era), skeleton.riftPos(), era));
            helper.assertTrue(past(helper, era).getBiome(exit).is(era.biomes.getFirst()), species + " llega a " + past(helper, era).getBiome(exit).getRegisteredName());
            helper.assertTrue(past(helper, era).getFluidState(exit).isEmpty(), "Llega al agua");
            RiftLinks.get(level.getServer()).link(era, skeleton.riftPos(), exit);

            level.setBlockAndUpdate(skull, Blocks.AIR.defaultBlockState());
            helper.assertFalse(level.getBlockState(skeleton.riftPos()).is(ModBlocks.RIFT.get()), "Sin cráneo tendría que cerrarse");
            DimensionTransition back = RiftTravel.through(past(helper, era), player, exit);
            helper.assertTrue(back.newLevel() == level && back.pos().distanceTo(skeleton.riftPos().getCenter()) < 12.0,
                    "La vuelta no lleva al esqueleto");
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

    static BlockPos find(GameTestHelper helper, ServerLevel past, ResourceKey<Biome> key) {
        Pair<BlockPos, Holder<Biome>> found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 80, 0), 6400, 64, 64);
        helper.assertTrue(found != null, "No aparece " + key.location());
        BlockPos center = found.getFirst();
        // En el relieve nuevo, un lugar típico: la ladera con bosque, el mar ya hondo o el océano abierto.
        var relief = io.github.yol17.finalera.world.ReliefTerrain.of(past);
        boolean range = ModBiomes.isRange(found.getSecond());
        if (relief != null && (range || key == ModBiomes.CRINOID_SEA || key == ModBiomes.PANTHALASSA)) {
            for (int i = 0; i < 40000; i++) {
                int x = (int) (Math.cos(i * 2.4) * Math.sqrt(i) * 30.0);
                int z = (int) (Math.sin(i * 2.4) * Math.sqrt(i) * 30.0);
                var spot = relief.at(x, z);
                if (range ? spot.base > 104.0 && spot.base < 118.0 && spot.water == 0 && relief.at(x + 90, z).base > 92.0 && relief.at(x - 90, z).base > 92.0 && relief.at(x, z + 90).base > 92.0 && relief.at(x, z - 90).base > 92.0
                        : key == ModBiomes.CRINOID_SEA ? Math.abs(spot.coast + 280.0) < 30.0 : spot.coast < -780.0 && spot.coast > -900.0) {
                    return new BlockPos(x, 80, z);
                }
            }
        }
        // Un poco hacia adentro, para no medir el borde del bioma.
        for (int[] step : new int[][] {{96, 0}, {-96, 0}, {0, 96}, {0, -96}}) {
            BlockPos moved = center.offset(step[0], 0, step[1]);
            if (past.getBiome(moved).is(key) && past.getBiome(moved.offset(step[0] / 2, 0, step[1] / 2)).is(key)) {
                center = moved;
                break;
            }
        }
        if (key == ModBiomes.KAWAS_SEA) {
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

    @GameTest(template = "prueba_vacia", batch = "biomas", timeoutTicks = 4000)
    public static void losBiomasDelCretacico(GameTestHelper helper) throws Exception {
        for (ResourceKey<Biome> key : List.of(ModBiomes.COAL_SWAMP, ModBiomes.WET_FOREST, ModBiomes.RED_PLAIN, ModBiomes.KOKORKOM, ModBiomes.KAWAS_COAST, ModBiomes.KAWAS_FOREST, ModBiomes.KAWAS_SEA)) {
            ServerLevel past = past(helper, Era.with(key));
            String name = key.location().getPath();
            BlockPos center = find(helper, past, key);
            Map<Block, Integer> count = count(past, center);
            StringBuilder report = new StringBuilder("BIOMA " + name + " " + center.toShortString());
            count.entrySet().stream().filter(entry -> BuiltInRegistries.BLOCK.getKey(entry.getKey()).getNamespace().equals(FinalEra.MOD_ID))
                    .sorted(Map.Entry.<Block, Integer>comparingByValue().reversed())
                    .forEach(entry -> report.append(' ').append(BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath()).append('=').append(entry.getValue()));
            System.out.println(report);
            for (Block modern : MODERN) {
                helper.assertTrue(sum(count, modern) == 0, "Hay " + modern + " en " + name);
            }
            Map<Block, Integer> ores = new HashMap<>();
            for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 40, -60, center.getZ() - 40, center.getX() + 39, 75, center.getZ() + 39)) {
                if (past.getBlockState(pos).is(net.neoforged.neoforge.common.Tags.Blocks.ORES)) {
                    ores.merge(past.getBlockState(pos).getBlock(), 1, Integer::sum);
                }
            }
            System.out.println("BIOMA ab minerales en 80x80 de " + name + ": carbón " + sum(ores, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE) + ", hierro "
                    + sum(ores, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE) + ", diamante " + sum(ores, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE));
            // En el Carbonífero el hierro sale de la siderita, y diamante no hay: lo mira CuevasTests.
            helper.assertTrue(sum(ores, Blocks.COAL_ORE) > 100 && (key == ModBiomes.COAL_SWAMP || sum(ores, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE) > 100 && sum(ores, Blocks.DEEPSLATE_DIAMOND_ORE) > 5),
                    "Faltan minerales en " + name + ": " + ores);
            if (key == ModBiomes.KAWAS_SEA) {
                helper.assertTrue(sum(count, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP_PLANT) > 30, "Fondo vacío");
                continue;
            }
            if (key == ModBiomes.COAL_SWAMP) {
                // Lo que pide la máquina tiene que sobrar cerca de la caída.
                // Las cañas crecen solo en las orillas y vienen de a pocas matas: se las busca un poco más lejos.
                int reeds = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 88, 60, center.getZ() - 88, center.getX() + 87, 84, center.getZ() + 87)) {
                    reeds += past.getChunk(pos).getBlockState(pos).is(ModBlocks.CALAMITES.get()) ? 1 : 0;
                }
                System.out.println("BIOMA cañas a menos de 88 bloques: " + reeds + ", a menos de 40: " + sum(count, ModBlocks.CALAMITES.get()));
                helper.assertTrue(sum(count, ModBlocks.LEPIDODENDRON_LOG.get()) > 300 && reeds > 40
                        && sum(count, ModBlocks.SIGILLARIA_LOG.get(), ModBlocks.CORDAITES_LOG.get()) > 60 && sum(count, ModBlocks.PSARONIUS_TRUNK.get()) > 10
                        && sum(count, ModBlocks.PEAT.get()) > 60 && sum(count, Blocks.WATER) > 200, "Pantano pobre: " + report);
                helper.assertTrue(sum(count, ModBlocks.ARAUCARIA_LOG.get(), ModBlocks.GUNNERA.get(), Blocks.GRASS_BLOCK) < 40, "Plantas de otra época: pasto " + sum(count, Blocks.GRASS_BLOCK) + ", " + report);
            } else if (key == ModBiomes.WET_FOREST) {
                helper.assertTrue(sum(count, ModBlocks.ARAUCARIA_LOG.get()) > 300 && sum(count, ModBlocks.NOTHOFAGUS_LOG.get()) == 0
                        && sum(count, ModBlocks.TREE_FERN.get(), ModBlocks.CLUBMOSS.get()) > 20, "Bosque pobre: " + report);
                helper.assertTrue(findLagoon(past, center) != null, "No hay ninguna laguna en el bosque");
            } else if (key == ModBiomes.RED_PLAIN) {
                helper.assertTrue(sum(count, ModBlocks.DRY_FERN.get()) > 100 && sum(count, Blocks.TERRACOTTA, Blocks.RED_SAND) > 100, "Llanura pobre: " + report);
            } else if (key == ModBiomes.KOKORKOM) {
                int dunes = dunes(past, center);
                System.out.println("BIOMA duna más alta: " + dunes);
                helper.assertTrue(sum(count, Blocks.SAND) > REACH * REACH * 4 && sum(count, Blocks.GRASS_BLOCK) < 800, "Desierto con poca arena: " + sum(count, Blocks.SAND));
                helper.assertTrue(dunes >= 5, "Dunas chatas: " + dunes);
            } else {
                helper.assertTrue(sum(count, ModBlocks.NOTHOFAGUS_LOG.get(), ModBlocks.PALM_TRUNK.get()) > 30 && sum(count, Blocks.WATER) > 100, "Costa pobre: " + report);
            }
        }
        helper.succeed();
    }

    /** Las paradas entre el Carbonífero y el Cretácico: que se distingan y que alcance lo que pide la máquina. */
    @GameTest(template = "prueba_vacia", batch = "biomas_medios", timeoutTicks = 4000)
    public static void lasEpocasDelMedio(GameTestHelper helper) {
        for (Era era : List.of(Era.QUEMADO, Era.CENIZA, Era.SALINA, Era.POLAR, Era.SABANA)) {
            ServerLevel past = past(helper, era);
            BlockPos center = find(helper, past, era.biomes.getFirst());
            Map<Block, Integer> count = new HashMap<>();
            for (int step = 0; step < 4; step++) {
                count(past, center.offset(step % 2 * 80, 0, step / 2 * 80)).forEach((block, amount) -> count.merge(block, amount, Integer::sum));
            }
            StringBuilder report = new StringBuilder("BIOMA ac " + era + " " + center.toShortString());
            count.entrySet().stream().filter(entry -> BuiltInRegistries.BLOCK.getKey(entry.getKey()).getNamespace().equals(FinalEra.MOD_ID))
                    .sorted(Map.Entry.<Block, Integer>comparingByValue().reversed())
                    .forEach(entry -> report.append(' ').append(BuiltInRegistries.BLOCK.getKey(entry.getKey()).getPath()).append('=').append(entry.getValue()));
            System.out.println(report);
            for (Block modern : MODERN) {
                helper.assertTrue(sum(count, modern) == 0, "Hay " + modern + " en " + era);
            }
            Block tree = switch (era) {
                case QUEMADO -> ModBlocks.WALCHIA_LOG.get();
                case CENIZA -> ModBlocks.DICROIDIUM_LOG.get();
                case SALINA -> ModBlocks.GINKGO_LOG.get();
                case POLAR -> ModBlocks.PODOCARP_LOG.get();
                default -> ModBlocks.SEQUOIA_LOG.get();
            };
            helper.assertTrue(sum(count, tree) > 40, "Pocos árboles en " + era + ": " + report);
            var first = io.github.yol17.finalera.ship.Supply.of(era).getFirst();
            helper.assertTrue(sum(count, Block.byItem(first.item().asItem())) > first.count(), "No alcanza " + first + ": " + report);
            helper.assertTrue(sum(count, ModBlocks.PEAT.get(), ModBlocks.CALAMITES.get(), ModBlocks.NOTHOFAGUS_LOG.get(), ModBlocks.PALM_TRUNK.get(), ModBlocks.GUNNERA.get(),
                    Blocks.SEAGRASS) == 0 && (era == Era.QUEMADO || sum(count, ModBlocks.LEPIDODENDRON_LEAVES.get()) == 0), "Plantas de otra época: " + report);
        }
        helper.succeed();
    }

    /** Recorre un cuadrado grande de cada bioma: están las especies que tocan, sin mezclarse ni nacer encimadas. */
    @GameTest(template = "prueba_vacia", batch = "manadas", timeoutTicks = 8000)
    public static void cadaBiomaTieneSuFaunaSinAmontonarse(GameTestHelper helper) {
        Map<Species, Integer> seen = new HashMap<>();
        for (ResourceKey<Biome> key : List.of(ModBiomes.RED_PLAIN, ModBiomes.WET_FOREST, ModBiomes.KOKORKOM, ModBiomes.KAWAS_COAST, ModBiomes.KAWAS_FOREST)) {
            ServerLevel past = past(helper, Era.with(key));
            BlockPos center = find(helper, past, key);
            int reach = 14;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    past.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
                }
            }
            int tar = 0;
            int sandy = 0;
            int ferns = 0;
            for (int x = -reach * 16; x < reach * 16; x++) {
                for (int z = -reach * 16; z < reach * 16; z++) {
                    BlockPos top = new BlockPos(center.getX() + x, 0, center.getZ() + z);
                    top = top.atY(past.getHeight(Heightmap.Types.WORLD_SURFACE, top.getX(), top.getZ()) - 1);
                    BlockState state = past.getBlockState(top);
                    tar += state.is(ModBlocks.TAR.get()) ? 1 : 0;
                    if (state.is(ModBlocks.DRY_FERN.get())) {
                        ferns++;
                        sandy += past.getBlockState(top.below()).is(BlockTags.SAND) ? 1 : 0;
                    }
                }
            }
            System.out.println("BIOMA suelo de " + key.location().getPath() + ": brea=" + tar + " helecho seco=" + ferns + " en arena=" + sandy);
            helper.assertTrue(sandy == 0, "Helecho seco en la arena: " + sandy);
            helper.assertTrue(key != ModBiomes.RED_PLAIN || tar > 0, "No hay ningún pozo de brea");
            List<Dinosaur> all = past.getEntitiesOfClass(Dinosaur.class, new AABB(center).inflate(reach * 16.0, 400.0, reach * 16.0));
            double same = Double.MAX_VALUE;
            double mixed = Double.MAX_VALUE;
            Map<Species, Integer> here = new HashMap<>();
            for (Dinosaur one : all) {
                here.merge(one.species(), 1, Integer::sum);
                seen.merge(one.species(), 1, Integer::sum);
                for (Dinosaur other : all) {
                    double distance = Math.sqrt(one.distanceToSqr(other));
                    if (one.species() != other.species()) {
                        mixed = Math.min(mixed, distance);
                    } else if (one != other) {
                        same = Math.min(same, distance);
                        double least = one.getBbWidth() + other.getBbWidth();
                        helper.assertTrue(distance > least * 0.9 || one.isBaby() || other.isBaby(), "Encimados: " + one.species() + " a " + distance);
                    }
                }
            }
            System.out.println("BIOMA fauna en 464x464 de " + key.location().getPath() + ": " + here + ", misma especie a " + Math.round(same)
                    + ", distinta a " + (mixed == Double.MAX_VALUE ? "-" : Math.round(mixed)));
            helper.assertTrue(mixed > 20.0, "Especies distintas a " + mixed);
            if (key == ModBiomes.KAWAS_FOREST) {
                double before = forestCharges(past, center, true);
                double now = forestCharges(past, center, false);
                helper.assertTrue(now > before && now > 0.6, "La embestida sigue sin servir en el bosque: " + before + " -> " + now);
            }
        }
        for (Species species : Species.values()) {
            // El Archaeothyris no es del Cretácico: su prueba está en RepartoTests.
            helper.assertTrue(species == Species.ARCHAEOTHYRIS || seen.containsKey(species), "No apareció " + species + ": " + seen);
        }
        helper.succeed();
    }

    /** Embiste desde muchos lugares del bosque y devuelve en cuántos llegó al final sin chocarse. */
    private static double forestCharges(ServerLevel past, BlockPos center, boolean wide) {
        RandomSource random = RandomSource.create(7L);
        int tried = 0;
        int through = 0;
        double blocks = 0.0;
        Map<String, Integer> hits = new HashMap<>();
        for (int i = 0; i < 2000 && tried < 120; i++) {
            Carnotaurus dino = wide ? new WideCarnotaurus(past) : new Carnotaurus(ModEntities.CARNOTAURUS.get(), past);
            int x = center.getX() + random.nextInt(320) - 160;
            int z = center.getZ() + random.nextInt(320) - 160;
            float yaw = random.nextFloat() * 360.0F;
            dino.moveTo(x + 0.5, past.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, yaw, 0.0F);
            // El lugar de salida se elige con la caja grande, para que las dos versiones salgan de los mismos.
            if (!past.getBiome(dino.blockPosition()).is(ModBiomes.KAWAS_FOREST) || !past.noCollision(dino, new AABB(dino.position(), dino.position()).inflate(1.05, 0.0, 1.05).expandTowards(0.0, 3.6, 0.0).move(0.0, 0.01, 0.0))
                    || !past.getFluidState(dino.blockPosition()).isEmpty()) {
                continue;
            }
            dino.goalSelector.removeAllGoals(goal -> true);
            dino.targetSelector.removeAllGoals(goal -> true);
            for (int tick = 0; tick < 4; tick++) {
                dino.tick();
            }
            Vec3 start = dino.position();
            dino.startCharge(yaw);
            while (dino.isCharging()) {
                dino.tick();
            }
            tried++;
            through += dino.isStunned() ? 0 : 1;
            if (dino.isStunned()) {
                Vec3 ahead = Vec3.directionFromRotation(0.0F, yaw);
                AABB nose = dino.getBoundingBox().move(ahead.scale(0.6));
                Set<String> hit = new TreeSet<>();
                for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(nose.minX, nose.minY + 1.1, nose.minZ), BlockPos.containing(nose.maxX, nose.maxY, nose.maxZ))) {
                    BlockState state = past.getBlockState(pos);
                    if (!state.getCollisionShape(past, pos).isEmpty()) {
                        hit.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath() + (pos.getY() - dino.blockPosition().getY()));
                    }
                }
                hits.merge(hit.toString(), 1, Integer::sum);
            }
            blocks += dino.position().subtract(start).horizontalDistance();
        }
        System.out.println("BIOMA embestidas en el bosque, " + (wide ? "antes" : "ahora") + ": " + through + " de " + tried + " sin chocarse, "
                + Math.round(blocks / tried * 10.0) / 10.0 + " bloques de promedio " + hits);
        return (double) through / tried;
    }

    /** Con la caja de choque de la 0.12.0 y sin esquivar nada, para comparar. */
    private static class WideCarnotaurus extends Carnotaurus {
        WideCarnotaurus(ServerLevel level) {
            super(ModEntities.CARNOTAURUS.get(), level);
        }

        @Override
        protected EntityDimensions getDefaultDimensions(Pose pose) {
            return EntityDimensions.scalable(2.1F, 3.6F);
        }

        @Override
        protected void clearPath(float yaw) {
        }

        @Override
        protected Vec3 steer(float yaw, double speed) {
            return Vec3.directionFromRotation(0.0F, yaw).scale(speed);
        }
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

    /** La cresta más alta sobre el terreno original. */
    private static int dunes(ServerLevel past, BlockPos center) {
        int best = 0;
        for (int x = center.getX() - REACH; x < center.getX() + REACH; x += 2) {
            for (int z = center.getZ() - REACH; z < center.getZ() + REACH; z += 2) {
                int ground = past.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, past, past.getChunkSource().randomState());
                if (past.getBlockState(new BlockPos(x, ground, z)).is(Blocks.SAND)) {
                    best = Math.max(best, past.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - ground);
                }
            }
        }
        return best;
    }
}
