package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.entity.Hibbertopterus;
import io.github.yol17.finalera.entity.Strepsodus;
import io.github.yol17.finalera.entity.Pholiderpeton;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Anthracodromeus;
import io.github.yol17.finalera.entity.Arthrolycosa;
import io.github.yol17.finalera.entity.Arthropleura;
import io.github.yol17.finalera.entity.Bandringa;
import io.github.yol17.finalera.entity.Mazothairos;
import io.github.yol17.finalera.entity.Orthacanthus;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La fauna del pantano de carbón. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CarboniferoTests {
    private static List<EntityType<? extends Mob>> all() {
        return List.of(ModEntities.MELANEDAPHODON.get(), ModEntities.CARBONODRACO.get(), ModEntities.ANTHRACODROMEUS.get(), ModEntities.AMPHIBAMUS.get(),
                ModEntities.PHLEGETHONTIA.get(), ModEntities.ARTHROPLEURA.get(), ModEntities.MAZOTHAIROS.get(), ModEntities.ARTHROLYCOSA.get(),
                ModEntities.EOPHRYNUS.get(), ModEntities.ORTHACANTHUS.get(), ModEntities.TULLIMONSTRUM.get(), ModEntities.BANDRINGA.get(),
                ModEntities.AMPHICENTRUM.get(), ModEntities.PHOLIDERPETON.get(), ModEntities.HIBBERTOPTERUS.get(), ModEntities.STREPSODUS.get());
    }

    static void floor(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** Un jugador de verdad en el mundo, porque los animales no ven a los simulados. */
    static ServerPlayer visitor(GameTestHelper helper, double x, double y, double z) {
        // El jugador de prueba del juego dice siempre que está en creativo, y los animales lo sueltan apenas lo muerden. Este no miente.
        var server = helper.getLevel().getServer();
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "visitante"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        try {
            Class.forName("net.neoforged.neoforge.network.registration.NetworkRegistry").getMethod("configureMockConnection", net.minecraft.network.Connection.class).invoke(null, connection);
        } catch (ReflectiveOperationException e) {
            System.out.println("Sin conexión simulada: " + e);
        }
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        player.moveTo(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
        return player;
    }

    static void leave(GameTestHelper helper, ServerPlayer player) {
        player.discard();
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    @GameTest(template = "prueba_grande", batch = "fauna310", timeoutTicks = 300)
    public static void todosVivenYDejanAlgo(GameTestHelper helper) {
        floor(helper);
        for (EntityType<? extends Mob> type : all()) {
            Mob animal = helper.spawn(type, new BlockPos(8, 1, 12));
            for (int i = 0; i < 40; i++) {
                animal.tick();
            }
            helper.assertTrue(animal.isAlive(), "Se murió solo: " + type);
            animal.discard();
        }
        int chitin = 0;
        for (int i = 0; i < 4; i++) {
            Arthropleura giant = helper.spawn(ModEntities.ARTHROPLEURA.get(), new BlockPos(8, 1, 12));
            giant.hurt(helper.getLevel().damageSources().genericKill(), 500.0F);
        }
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds())) {
            chitin += item.getItem().is(ModItems.CHITIN.get()) ? item.getItem().getCount() : 0;
        }
        helper.assertTrue(chitin >= 12, "Dejaron " + chitin + " de quitina");
        Arthropleura giant = helper.spawn(ModEntities.ARTHROPLEURA.get(), new BlockPos(4, 1, 4));
        helper.assertTrue(giant.shed(), "No dejó la muda");
        helper.assertBlockPresent(ModBlocks.EXUVIA.get(), new BlockPos(4, 1, 4));
        giant.discard();
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "enrosca", timeoutTicks = 200)
    public static void laArthropleuraSeEnrosca(GameTestHelper helper) {
        floor(helper);
        Arthropleura giant = helper.spawn(ModEntities.ARTHROPLEURA.get(), new BlockPos(8, 1, 12));
        giant.hurt(helper.getLevel().damageSources().cactus(), 28.0F);
        helper.assertTrue(giant.isAlive() && giant.isLow(), "No se enroscó con " + giant.getHealth());
        float before = giant.getHealth();
        giant.invulnerableTime = 0;
        giant.hurt(helper.getLevel().damageSources().cactus(), 10.0F);
        helper.assertTrue(before - giant.getHealth() < 2.0F, "Enroscada perdió " + (before - giant.getHealth()));
        helper.succeedWhen(() -> helper.assertFalse(giant.isLow(), "Sigue enroscada"));
    }

    @GameTest(template = "prueba_grande", batch = "trepa", timeoutTicks = 700)
    public static void elAnthracodromeusTrepaSiLoAsustan(GameTestHelper helper) {
        floor(helper);
        for (int y = 1; y < 8; y++) {
            helper.setBlock(new BlockPos(8, y, 14), ModBlocks.LEPIDODENDRON_LOG.get());
        }
        Anthracodromeus climber = helper.spawn(ModEntities.ANTHRACODROMEUS.get(), new BlockPos(8, 1, 10));
        ServerPlayer player = visitor(helper, 8.5, 1.0, 6.5);
        double ground = climber.getY();
        helper.succeedWhen(() -> {
            helper.assertTrue(climber.getY() > ground + 3.0 && climber.isClinging(), "Está en " + climber.position().subtract(player.position()) + " del jugador, agarrado: " + climber.isClinging()
                    + ", creativo: " + player.getAbilities().instabuild + ", vivo: " + climber.isAlive() + ", jugadores: " + helper.getLevel().players().size());
            leave(helper, player);
        });
    }

    @GameTest(template = "prueba_grande", batch = "posa", timeoutTicks = 1500)
    public static void elMazothairosVuelaYSePosa(GameTestHelper helper) {
        floor(helper);
        for (int y = 1; y < 8; y++) {
            helper.setBlock(new BlockPos(8, y, 14), ModBlocks.LEPIDODENDRON_LOG.get());
        }
        Mazothairos flyer = helper.spawn(ModEntities.MAZOTHAIROS.get(), new BlockPos(8, 3, 9));
        // Volando al azar se puede ir lejos del único tronco: se lo trae de vuelta.
        BlockPos trunk = helper.absolutePos(new BlockPos(8, 3, 14));
        helper.onEachTick(() -> {
            if (flyer.distanceToSqr(trunk.getX(), trunk.getY(), trunk.getZ()) > 100.0) {
                flyer.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 3.0, 9.5)));
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(flyer.isClinging(), "No se posó; está en " + helper.relativePos(flyer.blockPosition())));
    }

    @GameTest(template = "prueba_grande", batch = "acecho", timeoutTicks = 1500)
    public static void laAranaSaltaDesdeSuEscondite(GameTestHelper helper) {
        floor(helper);
        Arthrolycosa spider = helper.spawn(ModEntities.ARTHROLYCOSA.get(), new BlockPos(8, 1, 12));
        ServerPlayer[] player = new ServerPlayer[1];
        helper.succeedWhen(() -> {
            if (player[0] == null && spider.isLow()) {
                BlockPos at = helper.relativePos(spider.blockPosition());
                player[0] = visitor(helper, at.getX() + 0.5, 1.0, at.getZ() - 1.5);
            }
            helper.assertTrue(player[0] != null, "Nunca se escondió");
            // Recién llegado, el jugador es inmune un momento: si la araña se fue, se le vuelve a acercar.
            if (spider.isLow() && (spider.distanceTo(player[0]) > 3.0F || !spider.hasLineOfSight(player[0]))) {
                player[0].moveTo(spider.getX(), spider.getY(), spider.getZ() + (helper.getTick() % 40 < 20 ? -2.0 : 2.0));
            }
            helper.assertTrue(player[0].getHealth() < player[0].getMaxHealth(), "No atacó: a " + spider.distanceTo(player[0]) + ", objetivo " + spider.getTarget() + ", escondida " + spider.isLow()
                    + ", inmune " + player[0].isInvulnerable() + player[0].getAbilities().invulnerable + ", lo ve " + spider.hasLineOfSight(player[0]) + ", dificultad " + helper.getLevel().getDifficulty());
            leave(helper, player[0]);
        });
    }

    @GameTest(template = "prueba_grande", batch = "tiburon", timeoutTicks = 600)
    public static void elOrthacanthusCaza(GameTestHelper helper) {
        for (int x = 2; x < 15; x++) {
            for (int z = 2; z < 23; z++) {
                for (int y = 0; y < 5; y++) {
                    boolean wall = y == 0 || x == 2 || x == 14 || z == 2 || z == 22;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.GLASS : Blocks.WATER);
                }
            }
        }
        Orthacanthus shark = helper.spawn(ModEntities.ORTHACANTHUS.get(), new BlockPos(8, 2, 6));
        Bandringa prey = helper.spawn(ModEntities.BANDRINGA.get(), new BlockPos(8, 2, 16));
        shark.setTarget(prey);
        helper.succeedWhen(() -> helper.assertTrue(!prey.isAlive() || prey.getHealth() < prey.getMaxHealth(), "No lo mordió; está a " + shark.distanceTo(prey) + ", en el agua: " + shark.isInWater()));
    }

    /** Pileta honda, con una orilla de pasto en z menor que 9. */
    private static void pool(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                for (int y = 0; y < 6; y++) {
                    boolean land = z < 9 || y == 0 || x == 0 || x == 16 || z == 24;
                    helper.setBlock(new BlockPos(x, y, z), y == 5 && land ? Blocks.GRASS_BLOCK : land ? Blocks.STONE : y == 5 ? Blocks.AIR : Blocks.WATER);
                }
            }
        }
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(new BlockPos(x, 5, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 4, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    @GameTest(template = "prueba_grande", batch = "arrastra", timeoutTicks = 600)
    public static void elPholiderpetonArrastraAlAgua(GameTestHelper helper) {
        pool(helper);
        Pholiderpeton hunter = helper.spawn(ModEntities.PHOLIDERPETON.get(), new BlockPos(8, 3, 12));
        Mob victim = helper.spawnWithNoFreeWill(ModEntities.MELANEDAPHODON.get(), new BlockPos(8, 5, 7));
        boolean[] caught = new boolean[1];
        helper.succeedWhen(() -> {
            if (!caught[0] && hunter.getTarget() == null) {
                hunter.setTarget(victim);
            }
            caught[0] |= hunter.isHolding();
            helper.assertTrue(caught[0] && victim.isInWater(), "Atrapado: " + caught[0] + ", la presa en " + helper.relativePos(victim.blockPosition()) + ", el cazador en "
                    + helper.relativePos(hunter.blockPosition()) + ", objetivo " + hunter.getTarget());
            // Y si le pegan, suelta.
            hunter.invulnerableTime = 0;
            hunter.hurt(helper.getLevel().damageSources().cactus(), 6.0F);
            helper.assertFalse(hunter.isHolding(), "No soltó");
        });
    }

    @GameTest(template = "prueba_grande", batch = "acecha", timeoutTicks = 2400)
    public static void elPholiderpetonEsperaEnLaOrilla(GameTestHelper helper) {
        pool(helper);
        Pholiderpeton hunter = helper.spawn(ModEntities.PHOLIDERPETON.get(), new BlockPos(8, 2, 18));
        helper.succeedWhen(() -> helper.assertTrue(hunter.isLurking(), "Anda por " + helper.relativePos(hunter.blockPosition())));
    }

    @GameTest(template = "prueba_grande", batch = "orilla", timeoutTicks = 4500)
    public static void elPholiderpetonSaleATierraYVuelve(GameTestHelper helper) {
        pool(helper);
        Pholiderpeton animal = helper.spawn(ModEntities.PHOLIDERPETON.get(), new BlockPos(8, 2, 16));
        animal.restless();
        boolean[] out = new boolean[1];
        helper.onEachTick(() -> animal.setNoActionTime(0));
        helper.succeedWhen(() -> {
            out[0] |= animal.isAshore();
            helper.assertTrue(out[0] && animal.isInWater(), (out[0] ? "Salió pero no volvió" : "Nunca salió") + "; está en " + helper.relativePos(animal.blockPosition()));
        });
    }

    /** Con poco aire, cada uno sube, respira y sigue vivo. */
    @GameTest(template = "prueba_grande", batch = "respiran", timeoutTicks = 900)
    public static void losDePulmonesSubenARespirar(GameTestHelper helper) {
        pool(helper);
        List<Mob> divers = List.of(helper.spawn(ModEntities.PHOLIDERPETON.get(), new BlockPos(5, 1, 14)), helper.spawn(ModEntities.AMPHIBAMUS.get(), new BlockPos(12, 1, 13)),
                helper.spawn(ModEntities.PHLEGETHONTIA.get(), new BlockPos(12, 1, 20)));
        divers.forEach(one -> {
            one.targetSelector.removeAllGoals(goal -> true);
            one.setAirSupply(200);
        });
        helper.succeedWhen(() -> {
            for (Mob one : divers) {
                helper.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth(), "Se ahogó: " + one);
                helper.assertTrue(one.getAirSupply() > one.getMaxAirSupply() / 2, "No respiró: " + one + ", aire " + one.getAirSupply() + ", en " + helper.relativePos(one.blockPosition()));
            }
        });
    }

    // TEMPORAL-INICIO
    @GameTest(template = "prueba_grande", batch = "strepsodus0", timeoutTicks = 900)
    public static void strepsodusRepetido0(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus1", timeoutTicks = 900)
    public static void strepsodusRepetido1(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus2", timeoutTicks = 900)
    public static void strepsodusRepetido2(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus3", timeoutTicks = 900)
    public static void strepsodusRepetido3(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus4", timeoutTicks = 900)
    public static void strepsodusRepetido4(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus5", timeoutTicks = 900)
    public static void strepsodusRepetido5(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus6", timeoutTicks = 900)
    public static void strepsodusRepetido6(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus7", timeoutTicks = 900)
    public static void strepsodusRepetido7(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus8", timeoutTicks = 900)
    public static void strepsodusRepetido8(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus9", timeoutTicks = 900)
    public static void strepsodusRepetido9(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus10", timeoutTicks = 900)
    public static void strepsodusRepetido10(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    @GameTest(template = "prueba_grande", batch = "strepsodus11", timeoutTicks = 900)
    public static void strepsodusRepetido11(GameTestHelper helper) {
        elStrepsodusSoloSienteLoQueSeMueve(helper);
    }

    // TEMPORAL-FIN
    @GameTest(template = "prueba_grande", batch = "strepsodus", timeoutTicks = 900)
    public static void elStrepsodusSoloSienteLoQueSeMueve(GameTestHelper helper) {
        pool(helper);
        Strepsodus giant = helper.spawn(ModEntities.STREPSODUS.get(), new BlockPos(8, 2, 20));
        ServerPlayer player = visitor(helper, 8.5, 2.0, 11.5);
        double x = player.getX();
        boolean[] calm = {true};
        StringBuilder diary = new StringBuilder();
        helper.onEachTick(() -> {
            if (helper.getTick() >= 200 && helper.getTick() % 20 == 0) {
                diary.append(String.format(" [%d %s %s %.1f/%.1f p%s v%s]", helper.getTick(), giant.getTarget() == null ? "-" : "T", giant.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName().substring(0, 2)).toList(), giant.distanceTo(player), giant.getY() - player.getY(), giant.getNavigation().isDone() ? "-" : "" + giant.getNavigation().getPath().getNodeCount(), player.isInvulnerableTo(helper.getLevel().damageSources().mobAttack(giant))));
            }
            if (helper.getTick() < 200) {
                calm[0] &= giant.getTarget() == null;
            } else {
                // Recién ahora empieza a nadar de un lado al otro.
                player.setPos(x + Math.sin(helper.getTick() * 0.15) * 2.0, player.getY(), player.getZ());
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() > 200, "Todavía quieto");
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "No lo encontró al moverse; a " + giant.distanceTo(player) + ", en " + giant.position().subtract(player.position()) + ", velocidad " + giant.getDeltaMovement()
                    + ", camino " + giant.getNavigation().getPath() + ", mojado " + giant.isInWater() + ", metas " + giant.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList() + ", objetivo " + giant.getTarget()
                    + ", lo ve " + giant.hasLineOfSight(player) + ", más cerca " + helper.getLevel().getNearestPlayer(giant, 22.0) + ", " + giant.state().replaceAll("ServerPlayer.*?],", "jugador,") + diary);
            leave(helper, player);
            helper.assertTrue(calm[0], "Lo encontró aunque estaba quieto");
        });
    }

    @GameTest(template = "prueba_grande", batch = "fondo", timeoutTicks = 900)
    public static void elHibbertopterusCaminaPorElFondo(GameTestHelper helper) {
        pool(helper);
        Hibbertopterus walker = helper.spawn(ModEntities.HIBBERTOPTERUS.get(), new BlockPos(8, 1, 16));
        double[] walked = new double[1];
        // Sin nadie cerca, el juego deja quietos a los animales.
        helper.onEachTick(() -> walker.setNoActionTime(0));
        helper.onEachTick(() -> walked[0] += Math.hypot(walker.getX() - walker.xo, walker.getZ() - walker.zo));
        helper.runAfterDelay(800, () -> {
            helper.assertTrue(walker.isAlive() && walker.getHealth() == walker.getMaxHealth(), "Se ahogó o se lastimó: " + walker.getHealth());
            helper.assertTrue(walked[0] > 4.0, "Caminó " + walked[0]);
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_vacia", batch = "poblar310b", timeoutTicks = 6000)
    public static void laLagunaTieneLugarParaElStrepsodus(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_LAGOON);
        var random = past.getRandom();
        int fits = 0;
        for (int i = 0; i < 1500; i++) {
            int x = center.getX() + random.nextInt(96) - 48;
            int z = center.getZ() + random.nextInt(96) - 48;
            past.getChunk(x >> 4, z >> 4);
            BlockPos spot = new BlockPos(x, past.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
            fits += SpawnPlacements.isSpawnPositionOk(ModEntities.STREPSODUS.get(), past, spot)
                    && SpawnPlacements.checkSpawnRules(ModEntities.STREPSODUS.get(), past, MobSpawnType.NATURAL, spot, random) ? 1 : 0;
        }
        System.out.println("BIOMA a lugares para el Strepsodus: " + fits + " de 1500");
        helper.assertTrue(fits > 60, "Solo " + fits);
        helper.succeed();
    }

    /** Que vayan a algún lado, en vez de quedarse girando de punta. */
    @GameTest(template = "prueba_grande", batch = "nado", timeoutTicks = 700)
    public static void losPecesNoSeQuedanDandoVueltas(GameTestHelper helper) {
        for (int x = 1; x < 16; x++) {
            for (int z = 1; z < 24; z++) {
                for (int y = 0; y < 6; y++) {
                    boolean wall = y == 0 || x == 1 || x == 15 || z == 1 || z == 23;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.GLASS : Blocks.WATER);
                }
            }
        }
        List<Mob> shoal = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            shoal.add(helper.spawn(ModEntities.TULLIMONSTRUM.get(), new BlockPos(5 + i, 2 + i % 3, 6 + i * 2)));
        }
        double[] swum = new double[1];
        double[] turned = new double[1];
        float[] steepest = new float[1];
        helper.onEachTick(() -> {
            for (Mob fish : shoal) {
                swum[0] += Math.sqrt(fish.distanceToSqr(fish.xo, fish.yo, fish.zo));
                turned[0] += Math.abs(net.minecraft.util.Mth.wrapDegrees(fish.getYRot() - fish.yRotO));
                steepest[0] = Math.max(steepest[0], Math.abs(fish.getXRot()));
            }
        });
        helper.runAfterDelay(600, () -> {
            String report = "nadaron " + swum[0] / 6 + " bloques, giraron " + turned[0] / 6 + " grados, inclinación máxima " + steepest[0];
            System.out.println("BIOMA a peces: " + report);
            helper.assertTrue(swum[0] / 6 > 10.0 && turned[0] / swum[0] < 120.0 && steepest[0] <= 36.0F, report);
            helper.succeed();
        });
    }

    /** Con las reglas del juego, en un pedazo de pantano de verdad. */
    @GameTest(template = "prueba_vacia", batch = "poblar310", timeoutTicks = 6000)
    public static void elPantanoSeLlenaDeVida(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        MobSpawnSettings swamp = past.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(ModBiomes.COAL_SWAMP).getMobSettings();
        for (MobCategory category : MobCategory.values()) {
            for (MobSpawnSettings.SpawnerData data : swamp.getMobs(category).unwrap()) {
                helper.assertTrue(data.type.getCategory() == category, data.type + " está anotado como " + category);
            }
        }
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        Map<String, Integer> fits = new TreeMap<>();
        Map<String, Integer> tries = new TreeMap<>();
        var random = past.getRandom();
        int ponds = 0;
        for (int i = 0; i < 6000; i++) {
            int x = center.getX() + random.nextInt(160) - 80;
            int z = center.getZ() + random.nextInt(160) - 80;
            past.getChunk(x >> 4, z >> 4);
            BlockPos ground = new BlockPos(x, past.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            BlockPos under = ground.below();
            boolean wet = past.getFluidState(under).is(net.minecraft.tags.FluidTags.WATER);
            ponds += wet ? 1 : 0;
            for (EntityType<? extends Mob> type : all()) {
                boolean swims = type.getCategory() == MobCategory.WATER_CREATURE || type.getCategory() == MobCategory.WATER_AMBIENT;
                if (swims != wet) {
                    continue;
                }
                BlockPos spot = swims ? under : ground;
                String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
                tries.merge(name, 1, Integer::sum);
                if (SpawnPlacements.isSpawnPositionOk(type, past, spot) && SpawnPlacements.checkSpawnRules(type, past, MobSpawnType.NATURAL, spot, random)) {
                    fits.merge(name, 1, Integer::sum);
                }
            }
        }
        System.out.println("BIOMA a lugares para la fauna del pantano: " + fits + " de " + tries + "; con agua " + ponds);
        for (EntityType<? extends Mob> type : all()) {
            // Ese vive en la laguna honda, y se mira aparte.
            if (type == ModEntities.STREPSODUS.get()) {
                continue;
            }
            helper.assertTrue(fits.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(), 0) > 0, "No tiene dónde aparecer: " + type + " " + fits + " de " + tries);
        }
        helper.succeed();
    }
}
