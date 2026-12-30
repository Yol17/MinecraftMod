package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Acantherpestes;
import io.github.yol17.finalera.entity.Archaeothyris;
import io.github.yol17.finalera.entity.Carbonodraco;
import io.github.yol17.finalera.entity.Elonichthys;
import io.github.yol17.finalera.entity.Gnathorhiza;
import io.github.yol17.finalera.entity.Megalichthys;
import io.github.yol17.finalera.entity.Rhabdoderma;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los animales de la cordillera. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CordilleraTests {
    /** El Carbonodraco lo muerde, él se enrosca, y al volver a morder se pincha y lo deja. */
    @GameTest(template = "prueba_grande", batch = "puas", timeoutTicks = 900)
    public static void elAcantherpestesSeEnroscaYPincha(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Acantherpestes prey = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(8, 1, 12));
        Carbonodraco hunter = helper.spawn(ModEntities.CARBONODRACO.get(), new BlockPos(8, 1, 15));
        boolean[] curled = new boolean[1];
        helper.runAfterDelay(20, () -> hunter.setTarget(prey));
        helper.onEachTick(() -> curled[0] |= prey.isLow());
        helper.succeedWhen(() -> {
            helper.assertTrue(curled[0], "No se enroscó; el Carbonodraco está a " + hunter.distanceTo(prey) + ", objetivo " + hunter.getTarget());
            helper.assertTrue(hunter.getHealth() < hunter.getMaxHealth(), "No se pinchó: " + hunter.getHealth() + ", la presa tiene " + prey.getHealth());
            helper.assertTrue(prey.isAlive() && hunter.isAlive(), "Se murió uno de los dos");
            helper.assertTrue(hunter.getTarget() == null, "Lo sigue atacando");
        });
    }

    /** Se desenrosca solo cuando pasa el susto. */
    @GameTest(template = "prueba_grande", batch = "puas2", timeoutTicks = 300)
    public static void elAcantherpestesSeDesenrosca(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Acantherpestes animal = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(8, 1, 12));
        animal.hurt(helper.getLevel().damageSources().cactus(), 1.0F);
        helper.assertTrue(animal.isLow(), "No se enroscó");
        helper.succeedWhen(() -> helper.assertFalse(animal.isLow(), "Sigue enroscado"));
    }

    /** Varios, y todos encuentran el tronco caído; al que está de pie no le hacen caso. */
    @GameTest(template = "prueba_grande", batch = "madera", timeoutTicks = 1500)
    public static void losAcantherpestesComenDelTroncoCaido(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        for (int i = 0; i < 6; i++) {
            helper.setBlock(new BlockPos(5 + i, 1, 12), ModBlocks.CORDAITES_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        helper.setBlock(new BlockPos(3, 1, 18), ModBlocks.CORDAITES_LOG.get());
        helper.assertTrue(Acantherpestes.fallenLog(helper.getLevel(), helper.absolutePos(new BlockPos(6, 1, 12))) && !Acantherpestes.fallenLog(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 18))), "Confunde los troncos");
        Acantherpestes[] all = new Acantherpestes[4];
        for (int i = 0; i < 4; i++) {
            all[i] = helper.spawn(ModEntities.ACANTHERPESTES.get(), new BlockPos(4 + i % 2 * 8, 1, i < 2 ? 7 : 17));
            all[i].starve();
        }
        helper.onEachTick(() -> {
            for (Acantherpestes one : all) {
                one.setNoActionTime(0);
            }
        });
        helper.succeedWhen(() -> {
            for (Acantherpestes one : all) {
                helper.assertTrue(one.meals() > 0, "No comió; está en " + helper.relativePos(one.blockPosition()));
            }
        });
    }

    /** Una pileta honda con piedras en el fondo. */
    private static void river(GameTestHelper helper, net.minecraft.world.level.block.Block bed) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                for (int y = 0; y < 6; y++) {
                    boolean wall = x == 0 || x == 16 || z == 0 || z == 24;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : y == 0 ? bed : y < 5 ? Blocks.WATER : Blocks.AIR);
                }
            }
        }
    }

    private static void awake(GameTestHelper helper, net.minecraft.world.entity.Mob... animals) {
        helper.onEachTick(() -> {
            for (var one : animals) {
                one.setNoActionTime(0);
            }
        });
    }

    /** Corre alguien: se mete en el tronco. Se queda quieto: se asoma y sale. */
    @GameTest(template = "prueba_grande", batch = "tronco", timeoutTicks = 1600)
    public static void elArchaeothyrisSeEscondeYSale(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        for (int i = 0; i < 5; i++) {
            helper.setBlock(new BlockPos(6 + i, 1, 17), ModBlocks.HOLLOW_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        Archaeothyris animal = helper.spawn(ModEntities.ARCHAEOTHYRIS.get(), new BlockPos(8, 1, 14));
        ServerPlayer player = CarboniferoTests.visitor(helper, 8.5, 1.0, 4.5);
        awake(helper, animal);
        boolean[] seen = new boolean[3];
        int[] step = new int[1];
        helper.onEachTick(() -> {
            if (player.isRemoved()) {
                return;
            }
            // Corre de un lado al otro hasta que se esconde; de ahí en más, ni se mueve.
            boolean run = !seen[0];
            player.setSprinting(run);
            if (run) {
                double sway = Math.sin(step[0]++ * 0.15) * 3.0;
                var spot = helper.absoluteVec(new net.minecraft.world.phys.Vec3(8.5 + sway, 1.0, 5.5));
                player.moveTo(spot.x, spot.y, spot.z);
            }
            seen[0] |= animal.isHidden();
            seen[1] |= seen[0] && animal.isPeeking();
            seen[2] |= seen[1] && !animal.isHidden();
        });
        helper.succeedWhen(() -> {
            String state = "escondido " + seen[0] + ", asomado " + seen[1] + ", salió " + seen[2] + "; está en " + helper.relativePos(animal.blockPosition()) + " con " + animal.getHealth();
            helper.assertTrue(seen[2], state);
            helper.assertTrue(animal.isAlive() && animal.getHealth() == animal.getMaxHealth() && !animal.noPhysics && !animal.isNoGravity(), "Salió mal: " + state);
            CarboniferoTests.leave(helper, player);
        });
    }

    /** El clon sale a cazar bichos por su cuenta, y no toca a los demás. */
    @GameTest(template = "prueba_grande", batch = "plagas", timeoutTicks = 1200)
    public static void elArchaeothyrisClonadoCazaPlagas(GameTestHelper helper) {
        CarboniferoTests.floor(helper);
        Archaeothyris animal = helper.spawn(ModEntities.ARCHAEOTHYRIS.get(), new BlockPos(8, 1, 12));
        animal.becomeClone(100);
        animal.setFood(100);
        var silverfish = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.SILVERFISH, new BlockPos(5, 1, 8));
        var spider = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.CAVE_SPIDER, new BlockPos(11, 1, 16));
        var chicken = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.CHICKEN, new BlockPos(9, 1, 11));
        awake(helper, animal);
        helper.succeedWhen(() -> {
            helper.assertTrue(silverfish.isDeadOrDying() && spider.isDeadOrDying(), "Quedan plagas: lepisma " + silverfish.getHealth() + ", araña " + spider.getHealth() + ", objetivo " + animal.getTarget());
            helper.assertTrue(chicken.isAlive() && chicken.getHealth() == chicken.getMaxHealth() && animal.isAlive(), "Lastimó a la gallina o se murió");
        });
    }

    @GameTest(template = "prueba_grande", batch = "cardumen", timeoutTicks = 900)
    public static void losElonichthysNadanJuntos(GameTestHelper helper) {
        river(helper, Blocks.GRAVEL);
        Elonichthys[] all = new Elonichthys[6];
        for (int i = 0; i < 6; i++) {
            all[i] = helper.spawn(ModEntities.ELONICHTHYS.get(), new BlockPos(3 + i % 2 * 10, 2, 3 + i / 2 * 8));
        }
        awake(helper, all);
        int[] together = new int[1];
        helper.onEachTick(() -> {
            net.minecraft.world.phys.Vec3 middle = net.minecraft.world.phys.Vec3.ZERO;
            for (Elonichthys one : all) {
                middle = middle.add(one.position().scale(1.0 / all.length));
            }
            double far = 0.0;
            for (Elonichthys one : all) {
                far = Math.max(far, one.position().distanceTo(middle));
            }
            together[0] = far < 4.0 ? together[0] + 1 : 0;
        });
        helper.succeedWhen(() -> helper.assertTrue(together[0] > 60, "No se juntaron; seguidos juntos " + together[0]));
    }

    @GameTest(template = "prueba_grande", batch = "piedras", timeoutTicks = 1200)
    public static void elRhabdodermaSeMeteEntreLasPiedras(GameTestHelper helper) {
        river(helper, Blocks.GRAVEL);
        for (BlockPos pos : new BlockPos[] {new BlockPos(7, 1, 12), new BlockPos(9, 1, 12), new BlockPos(8, 1, 13)}) {
            helper.setBlock(pos, Blocks.STONE);
        }
        Rhabdoderma fish = helper.spawn(ModEntities.RHABDODERMA.get(), new BlockPos(8, 3, 6));
        fish.shy();
        awake(helper, fish);
        helper.succeedWhen(() -> {
            helper.assertTrue(fish.isSheltered(), "Sigue suelto en " + helper.relativePos(fish.blockPosition()));
            helper.assertTrue(Rhabdoderma.nook(helper.getLevel(), fish.blockPosition()), "Se quedó en un lugar abierto: " + helper.relativePos(fish.blockPosition()));
        });
    }

    /** Diez segundos cruzando agachado no pasa nada; apenas chapotea, lo ataca. */
    @GameTest(template = "prueba_grande", batch = "chapoteo", timeoutTicks = 900)
    public static void elMegalichthysAtacaAlQueChapotea(GameTestHelper helper) {
        river(helper, Blocks.GRAVEL);
        Megalichthys hunter = helper.spawn(ModEntities.MEGALICHTHYS.get(), new BlockPos(8, 2, 16));
        ServerPlayer player = CarboniferoTests.visitor(helper, 8.5, 3.0, 8.5);
        awake(helper, hunter);
        boolean[] calm = {true};
        int[] step = new int[1];
        helper.onEachTick(() -> {
            if (player.isRemoved()) {
                return;
            }
            boolean sneaky = helper.getTick() < 220;
            player.setShiftKeyDown(sneaky);
            player.setPose(sneaky ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
            player.setAirSupply(player.getMaxAirSupply());
            var spot = helper.absoluteVec(new net.minecraft.world.phys.Vec3(8.5 + Math.sin(step[0]++ * 0.05) * 5.0, 3.0, 8.5));
            player.moveTo(spot.x, spot.y, spot.z);
            if (sneaky) {
                calm[0] &= hunter.getTarget() == null;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 220, "Todavía va agachado");
            helper.assertTrue(calm[0], "Lo atacó yendo agachado");
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "No lo mordió: a " + hunter.distanceTo(player) + ", objetivo " + hunter.getTarget());
            CarboniferoTests.leave(helper, player);
        });
    }

    /** La mordida empuja para donde baja el agua. */
    @GameTest(template = "prueba_grande", batch = "correntada", timeoutTicks = 200)
    public static void elMegalichthysTiraRioAbajo(GameTestHelper helper) {
        river(helper, Blocks.GRAVEL);
        Megalichthys hunter = helper.spawnWithNoFreeWill(ModEntities.MEGALICHTHYS.get(), new BlockPos(8, 2, 12));
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(8, 1, 14));
        net.minecraft.world.phys.Vec3 down = hunter.downstream();
        helper.assertTrue(Math.abs(down.horizontalDistance() - 1.0) < 0.01, "Río abajo no es una dirección: " + down);
        husk.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.assertTrue(hunter.doHurtTarget(husk), "No mordió");
        helper.assertTrue(husk.getDeltaMovement().dot(down) > 0.5, "Lo empujó a " + husk.getDeltaMovement() + " y el río baja a " + down);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "pulmon", timeoutTicks = 900)
    public static void elGnathorhizaSubeARespirar(GameTestHelper helper) {
        river(helper, Blocks.MUD);
        Gnathorhiza fish = helper.spawn(ModEntities.GNATHORHIZA.get(), new BlockPos(8, 1, 12));
        awake(helper, fish);
        helper.runAfterDelay(10, fish::breathless);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 20 && !fish.needsAir(), "No subió: está en " + helper.relativePos(fish.blockPosition()));
            helper.assertTrue(fish.isAlive() && fish.getHealth() == fish.getMaxHealth(), "Se lastimó");
        });
    }

    /** En seco, sobre barro: se entierra, aguanta sin perder vida y sale cuando vuelve el agua. */
    @GameTest(template = "prueba_grande", batch = "barro", timeoutTicks = 1500)
    public static void elGnathorhizaAguantaEnElBarro(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.MUD);
            }
        }
        Gnathorhiza fish = helper.spawn(ModEntities.GNATHORHIZA.get(), new BlockPos(8, 1, 12));
        awake(helper, fish);
        helper.runAfterDelay(800, () -> {
            helper.assertTrue(fish.isAlive() && fish.isBuried() && fish.getHealth() == fish.getMaxHealth(), "Enterrado " + fish.isBuried() + ", vida " + fish.getHealth());
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    helper.getLevel().setBlockAndUpdate(fish.blockPosition().offset(x, 0, z), Blocks.WATER.defaultBlockState());
                }
            }
            helper.runAfterDelay(20, () -> {
                helper.assertFalse(fish.isBuried(), "Volvió el agua y sigue enterrado");
                helper.succeed();
            });
        });
    }

    /** Mide los ríos de verdad: qué ancho y qué hondura tienen, y en cuántos lugares angostos puede nacer cada pez. */
    @GameTest(template = "prueba_vacia", batch = "rios", timeoutTicks = 12000)
    public static void losPecesNacenEnLosRiosAngostos(GameTestHelper helper) {
        rivers(helper, Era.PANTANO, ModBiomes.PANGEA_RANGE, java.util.List.of(ModEntities.ELONICHTHYS.get(), ModEntities.RHABDODERMA.get(), ModEntities.MEGALICHTHYS.get()));
        rivers(helper, Era.QUEMADO, ModBiomes.PANGEA_RANGE_305, java.util.List.of(ModEntities.GNATHORHIZA.get()));
        helper.succeed();
    }

    /** Busca con el puro ruido, sin generar terreno: un cauce hondo con las dos orillas cerca. Suma en {@code tally} las columnas miradas y las que tienen agua. */
    static BlockPos narrowRiver(net.minecraft.server.level.ServerLevel level, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> key, BlockPos from, int reach, int bottom, int[] tally) {
        var source = level.getChunkSource();
        var noise = source.randomState();
        for (int ring = 0; ring <= reach; ring += 16) {
            for (int dx = -ring; dx <= ring; dx += 16) {
                for (int dz = -ring; dz <= ring; dz += Math.abs(dx) == ring ? 16 : Math.max(16, ring * 2)) {
                    int x = from.getX() + dx;
                    int z = from.getZ() + dz;
                    if (!source.getGenerator().getBiomeSource().getNoiseBiome(x >> 2, level.getSeaLevel() >> 2, z >> 2, noise.sampler()).is(key)) {
                        continue;
                    }
                    tally[0]++;
                    int floor = floorAt(level, x, z);
                    if (floor >= level.getSeaLevel()) {
                        continue;
                    }
                    tally[1]++;
                    if (floor > level.getSeaLevel() - bottom) {
                        continue;
                    }
                    for (int[] way : new int[][] {{1, 0}, {0, 1}}) {
                        int width = 1;
                        for (int side = -1; side <= 1; side += 2) {
                            for (int i = 1; i <= 12 && floorAt(level, x + way[0] * i * side, z + way[1] * i * side) < level.getSeaLevel(); i++) {
                                width++;
                            }
                        }
                        if (width <= 12) {
                            return new BlockPos(x, level.getSeaLevel() - 1, z);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static int floorAt(net.minecraft.server.level.ServerLevel level, int x, int z) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
    }

    private static void rivers(GameTestHelper helper, Era era, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> key, java.util.List<net.minecraft.world.entity.EntityType<?>> fish) {
        var past = PasadoTests.past(helper, era);
        int[] widths = new int[4];
        int[] depths = new int[6];
        int narrow = 0;
        int nooks = 0;
        java.util.Set<Integer> levels = new java.util.TreeSet<>();
        java.util.Map<String, int[]> fits = new java.util.TreeMap<>();
        fish.forEach(type -> fits.put(net.minecraft.world.entity.EntityType.getKey(type).getPath(), new int[2]));
        var random = net.minecraft.util.RandomSource.create(5L);
        int[] tally = new int[2];
        int hollow = 0;
        int dens = 0;
        StringBuilder spots = new StringBuilder();
        for (int place = 1; place <= 3; place++) {
            var found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(place * 5000, 80, 0), 6400, 64, 64);
            helper.assertTrue(found != null, "No aparece " + key.location());
            BlockPos bed = narrowRiver(past, key, found.getFirst(), 1200, 2, tally);
            spots.append(' ').append(bed == null ? "ninguno" : bed.toShortString()).append(';');
            BlockPos middle = bed == null ? found.getFirst() : bed;
            int startX = (middle.getX() >> 4) - 4 << 4;
            int startZ = (middle.getZ() >> 4) - 4 << 4;
            int size = 144;
            boolean[][] wet = new boolean[size][size];
            int[][] top = new int[size][size];
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    past.getChunk(startX + x >> 4, startZ + z >> 4);
                    top[x][z] = past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, startX + x, startZ + z) - 1;
                    BlockPos pos = new BlockPos(startX + x, top[x][z], startZ + z);
                    hollow += past.getBlockState(pos).is(ModBlocks.HOLLOW_LOG.get()) ? 1 : 0;
                    dens += Archaeothyris.opening(past, pos) != null ? 1 : 0;
                    wet[x][z] = past.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) && past.getBiome(pos).is(key);
                }
            }
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    if (!wet[x][z]) {
                        continue;
                    }
                    // Ancho: la menor de las cuatro líneas que pasan por ahí.
                    int width = 99;
                    for (int[] way : new int[][] {{1, 0}, {0, 1}, {1, 1}, {1, -1}}) {
                        int run = 1;
                        for (int side = -1; side <= 1; side += 2) {
                            for (int i = 1; i < 30; i++) {
                                int a = x + way[0] * i * side;
                                int b = z + way[1] * i * side;
                                if (a < 0 || b < 0 || a >= size || b >= size || !wet[a][b]) {
                                    break;
                                }
                                run++;
                            }
                        }
                        width = Math.min(width, run);
                    }
                    BlockPos surface = new BlockPos(startX + x, top[x][z], startZ + z);
                    int depth = io.github.yol17.finalera.entity.RiverFish.depth(past, surface);
                    boolean thin = width <= 8;
                    widths[width <= 3 ? 0 : width <= 8 ? 1 : width <= 16 ? 2 : 3]++;
                    narrow += thin ? 1 : 0;
                    levels.add(surface.getY());
                    if (thin) {
                        depths[Math.min(depth, 6) - 1]++;
                    }
                    for (int down = 0; down < depth; down++) {
                        BlockPos pos = surface.below(down);
                        nooks += thin && Rhabdoderma.nook(past, pos) ? 1 : 0;
                        for (var type : fish) {
                            if (net.minecraft.world.entity.SpawnPlacements.isSpawnPositionOk(type, past, pos)
                                    && net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(type, past, net.minecraft.world.entity.MobSpawnType.NATURAL, pos, random)) {
                                fits.get(net.minecraft.world.entity.EntityType.getKey(type).getPath())[thin ? 0 : 1]++;
                            }
                        }
                    }
                }
            }
        }
        StringBuilder where = new StringBuilder();
        fits.forEach((name, count) -> where.append(' ').append(name).append('=').append(count[0]).append(" angosto + ").append(count[1]).append(" ancho;"));
        String report = key.location().getPath() + ": con agua " + tally[1] + " de " + tally[0] + " columnas, cauces" + spots + " agua por ancho 1-3/4-8/9-16/17+ " + java.util.Arrays.toString(widths) + ", hondura en lo angosto 1..6+ " + java.util.Arrays.toString(depths)
                + ", alturas " + levels + ", huecos entre piedras " + nooks + ", tronco hueco " + hollow + " bloques con " + dens + " entradas libres" + ", lugares:" + where;
        System.out.println("BIOMA a rios " + report);
        helper.assertTrue(key != ModBiomes.PANGEA_RANGE_305 || dens > 0, "Ningún tronco hueco con entrada: " + report);
        helper.assertTrue(narrow > 50, "Casi no hay ríos angostos: " + report);
        fits.forEach((name, count) -> helper.assertTrue(count[0] > 0, name + " no nace en ningún río angosto; " + report));
    }
}
