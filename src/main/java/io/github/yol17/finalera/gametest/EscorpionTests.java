package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Eoscorpius;
import io.github.yol17.finalera.entity.WallCrawler;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.light.HeldLight;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El escorpión de las cuevas. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class EscorpionTests {
    /** Una cueva cerrada y a oscuras. */
    private static void cave(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 25; z++) {
                for (int y = 0; y < 7; y++) {
                    boolean rock = y == 0 || y == 6 || x == 0 || x == 16 || z == 0 || z == 24;
                    helper.setBlock(new BlockPos(x, y, z), rock ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
    }

    private static int light(GameTestHelper helper, Mob mob) {
        return helper.getLevel().getMaxLocalRawBrightness(mob.blockPosition());
    }

    @GameTest(template = "prueba_grande", batch = "escorpionaviso", timeoutTicks = 700)
    public static void elEscorpionAvisaAntesDePicar(GameTestHelper helper) {
        cave(helper);
        Eoscorpius hunter = helper.spawn(ModEntities.EOSCORPIUS.get(), new BlockPos(8, 1, 16));
        Mob victim = helper.spawnWithNoFreeWill(ModEntities.MELANEDAPHODON.get(), new BlockPos(8, 1, 9));
        boolean[] warned = new boolean[1];
        boolean[] told = new boolean[1];
        helper.onEachTick(() -> {
            // La luz de la cueva recién hecha tarda en calcularse, y a una presa iluminada la suelta.
            if (!told[0] && helper.getTick() >= 20 && light(helper, victim) <= 7) {
                told[0] = true;
                hunter.setTarget(victim);
            }
            warned[0] |= hunter.isWarning();
            helper.assertTrue(warned[0] || victim.getHealth() == victim.getMaxHealth(), "Picó sin avisar");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "No picó; está a " + hunter.distanceTo(victim) + ", objetivo " + hunter.getTarget() + ", avisó " + warned[0]);
            helper.assertTrue(victim.hasEffect(MobEffects.POISON), "La picadura no envenena");
        });
    }

    @GameTest(template = "prueba_grande", batch = "escorpionluz", timeoutTicks = 700)
    public static void elEscorpionSeVaDeLaLuz(GameTestHelper helper) {
        cave(helper);
        helper.setBlock(new BlockPos(8, 3, 21), Blocks.GLOWSTONE);
        Eoscorpius animal = helper.spawn(ModEntities.EOSCORPIUS.get(), new BlockPos(8, 1, 21));
        boolean[] lit = new boolean[1];
        helper.succeedWhen(() -> {
            lit[0] |= light(helper, animal) > 9;
            helper.assertTrue(lit[0], "Nunca estuvo a la luz: " + light(helper, animal));
            helper.assertTrue(light(helper, animal) <= 7, "Sigue a la luz: " + light(helper, animal) + " en " + helper.relativePos(animal.blockPosition()));
        });
    }

    @GameTest(template = "prueba_grande", batch = "escorpionpared", timeoutTicks = 900)
    public static void elEscorpionTrepaParedes(GameTestHelper helper) {
        cave(helper);
        Eoscorpius animal = helper.spawn(ModEntities.EOSCORPIUS.get(), new BlockPos(8, 1, 20));
        helper.runAfterDelay(20, animal::climbSoon);
        helper.succeedWhen(() -> helper.assertTrue(animal.isClinging() && animal.getY() > helper.absolutePos(new BlockPos(0, 1, 0)).getY() + 1.5,
                "No trepó; está en " + helper.relativePos(animal.blockPosition()) + ", agarrado " + animal.isClinging()));
    }

    /** Muchos a la vez y en una cueva despareja, sin pedírselo a ninguno: tienen que trepar casi todos, no uno de suerte. */
    @GameTest(template = "prueba_grande", batch = "escorpionesparedes", timeoutTicks = 2400)
    public static void losEscorpionesTrepanSolos(GameTestHelper helper) {
        cave(helper);
        java.util.Random rocks = new java.util.Random(7);
        for (int x = 1; x < 16; x++) {
            for (int z = 1; z < 24; z++) {
                boolean edge = x < 3 || x > 13 || z < 3 || z > 21;
                int tall = edge ? rocks.nextInt(6) : rocks.nextInt(9) == 0 ? 1 + rocks.nextInt(3) : 0;
                for (int y = 1; y <= tall; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        List<Eoscorpius> all = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            BlockPos pos = new BlockPos(5 + 3 * (i % 3), 1, 5 + 4 * (i / 3));
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos.above(), Blocks.AIR);
            all.add(helper.spawn(ModEntities.EOSCORPIUS.get(), pos));
        }
        double floor = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
        Set<Eoscorpius> climbed = new HashSet<>();
        helper.onEachTick(() -> all.stream().filter(animal -> animal.isPerched() && animal.getY() > floor + 1.0).forEach(climbed::add));
        helper.succeedWhen(() -> helper.assertTrue(climbed.size() >= 11, "Treparon " + climbed.size() + " de 12; faltan "
                + all.stream().filter(animal -> !climbed.contains(animal)).map(animal -> helper.relativePos(animal.blockPosition()).toShortString()).toList()));
    }

    /** Pisos de cueva alrededor de un lugar, donde entra un escorpión. */
    static List<BlockPos> floors(ServerLevel level, BlockPos center) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-11, -5, -11), center.offset(11, 5, 11))) {
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && level.getMaxLocalRawBrightness(pos) == 0) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    static List<WallCrawler> scatter(ServerLevel level, BlockPos center, int count, EntityType<? extends WallCrawler> type) {
        List<BlockPos> floors = floors(level, center);
        java.util.Collections.shuffle(floors, new java.util.Random(11));
        List<WallCrawler> all = new ArrayList<>();
        for (BlockPos pos : floors.subList(0, Math.min(count, floors.size()))) {
            WallCrawler one = type.create(level);
            one.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            one.setPersistenceRequired();
            level.addFreshEntity(one);
            all.add(one);
        }
        return all;
    }

    /** A cuánto tiene la pared que mira. */
    static double wall(WallCrawler one) {
        Direction way = Direction.fromYRot(one.getYRot());
        for (double far = 0.0; far < 1.5; far += 0.02) {
            if (one.level().getBlockCollisions(one, one.getBoundingBox().move(way.getStepX() * far, 0.0, way.getStepZ() * far)).iterator().hasNext()) {
                return far;
            }
        }
        return 9.0;
    }

    /** Tiene algo sólido pegado al cuerpo, y es lo que está mirando. */
    static boolean leaning(WallCrawler one) {
        return wall(one) <= 0.1 && Math.abs(net.minecraft.util.Mth.wrapDegrees(one.getYRot() - Direction.fromYRot(one.getYRot()).toYRot())) < 10.0F;
    }

    /** Cinco minutos en cuevas de verdad: ninguno se queda en el aire sin gravedad, y trepan igual. */
    @GameTest(template = "prueba_vacia", batch = "escorpionesflotan", timeoutTicks = 7000)
    public static void ningunEscorpionFlota(GameTestHelper helper) {
        crawl(helper, ModEntities.EOSCORPIUS.get(), "escorpiones");
    }

    @GameTest(template = "prueba_vacia", batch = "aranasflotan", timeoutTicks = 7000)
    public static void lasAranasTrepanYBajan(GameTestHelper helper) {
        crawl(helper, ModEntities.ARTHROLYCOSA.get(), "arthrolycosa");
    }

    @GameTest(template = "prueba_vacia", batch = "eophrynusflotan", timeoutTicks = 7000)
    public static void losEophrynusTrepanYBajan(GameTestHelper helper) {
        crawl(helper, ModEntities.EOPHRYNUS.get(), "eophrynus");
    }

    private static void crawl(GameTestHelper helper, EntityType<? extends WallCrawler> type, String name) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos home = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        List<BlockPos> caves = new ArrayList<>();
        for (BlockPos spot : CuevasComunesTests.spots(past, home, ModBiomes.COAL_SWAMP, -20, 45, 60, 5L)) {
            if (caves.size() < 4 && caves.stream().allMatch(other -> !other.closerThan(spot, 26.0)) && floors(past, spot).size() > 60) {
                caves.add(spot);
            }
        }
        helper.assertTrue(caves.size() >= 2, "Pocas cuevas: " + caves);
        List<WallCrawler> all = new ArrayList<>();
        List<net.minecraft.world.level.ChunkPos> forced = new ArrayList<>();
        for (BlockPos cave : caves) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    var chunk = new net.minecraft.world.level.ChunkPos((cave.getX() >> 4) + x, (cave.getZ() >> 4) + z);
                    past.setChunkForced(chunk.x, chunk.z, true);
                    forced.add(chunk);
                }
            }
            all.addAll(scatter(past, cave, 10, type));
        }
        int[] row = new int[all.size()];
        double[] ground = new double[all.size()];
        int[] sums = new int[5];
        Set<WallCrawler> climbed = new HashSet<>();
        Set<WallCrawler> down = new HashSet<>();
        double[] before = new double[all.size()];
        String[] worst = {"ninguno"};
        helper.onEachTick(() -> {
            for (int i = 0; i < all.size(); i++) {
                WallCrawler one = all.get(i);
                one.setNoActionTime(0);
                sums[0] += one.tickCount > 0 ? 1 : 0;
                boolean lower = one.getY() < before[i] - 0.02 && one.getY() > before[i] - 0.07;
                before[i] = one.getY();
                if (one.isPerched() && lower) {
                    down.add(one);
                }
                if (one.onGround()) {
                    ground[i] = one.getY();
                }
                if (!one.isAlive() || !one.isNoGravity()) {
                    row[i] = 0;
                    continue;
                }
                sums[1]++;
                if (one.isPerched() && one.getY() > ground[i] + 1.0) {
                    climbed.add(one);
                }
                row[i] = leaning(one) ? 0 : row[i] + 1;
                if (row[i] > 0) {
                    sums[2]++;
                }
                if (row[i] == 6) {
                    sums[3]++;
                }
                if (row[i] > sums[4]) {
                    sums[4] = row[i];
                    worst[0] = one.position() + " mirando a " + one.getYRot() + ", pared a " + String.format(java.util.Locale.ROOT, "%.2f", wall(one)) + ", quieto en pared elegida: " + one.isPerched();
                }
            }
        });
        helper.runAfterDelay(6000, () -> {
            forced.forEach(chunk -> past.setChunkForced(chunk.x, chunk.z, false));
            all.forEach(net.minecraft.world.entity.Entity::discard);
            String report = all.size() + " en " + caves.size() + " cuevas; agarrados " + sums[1] + " ticks, de esos " + sums[2] + " sin pared; más de 5 seguidos " + sums[3] + " veces; peor racha " + sums[4] + " (" + worst[0] + "); treparon " + climbed.size() + ", bajaron caminando " + down.size();
            System.out.println("BIOMA " + name + " " + report);
            helper.assertTrue(sums[0] > all.size() * 5000, "No se movió el tiempo en la cueva: " + sums[0]);
            helper.assertTrue(sums[4] <= 5, "Flotan: " + report);
            // La Arthrolycosa pasa la mayor parte del tiempo al acecho: trepan menos.
            helper.assertTrue(climbed.size() >= all.size() * (type == ModEntities.ARTHROLYCOSA.get() ? 0.4 : 0.6), "Casi no trepan: " + report);
            helper.assertTrue(down.size() >= climbed.size() * 0.6, "Casi ninguno baja caminando: " + report);
            helper.succeed();
        });
    }

    /** El farol en la mano no pone luz en el mundo, pero igual lo espanta. */
    @GameTest(template = "prueba_grande", batch = "escorpionfarol", timeoutTicks = 700)
    public static void elEscorpionHuyeDelFarol(GameTestHelper helper) {
        cave(helper);
        ServerPlayer visitor = CarboniferoTests.visitor(helper, 8.5, 1.0, 20.5);
        visitor.setItemInHand(InteractionHand.MAIN_HAND, ModItems.AMBER_LANTERN.toStack());
        Eoscorpius animal = helper.spawn(ModEntities.EOSCORPIUS.get(), new BlockPos(8, 1, 18));
        helper.succeedWhen(() -> {
            helper.assertTrue(HeldLight.of(visitor) == HeldLight.LANTERN, "El farol no alumbra: " + HeldLight.of(visitor));
            helper.assertTrue(visitor.blockPosition().distManhattan(animal.blockPosition()) >= 6, "Sigue cerca del farol, a " + animal.distanceTo(visitor));
            CarboniferoTests.leave(helper, visitor);
        });
    }

    /** Aparece bajo techo y a oscuras, y en ningún otro lado. */
    @GameTest(template = "prueba_grande", batch = "escorpionlugar", timeoutTicks = 400)
    public static void elEscorpionSoloApareceEnCuevas(GameTestHelper helper) {
        cave(helper);
        helper.setBlock(new BlockPos(8, 3, 21), Blocks.GLOWSTONE);
        // La luz se calcula aparte y, con el servidor cargado, a veces tarda más de dos segundos en asentarse.
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() >= 40, "Todavía no se asentó la luz");
            var level = helper.getLevel();
            java.util.function.Predicate<BlockPos> fits = pos -> SpawnPlacements.checkSpawnRules(ModEntities.EOSCORPIUS.get(), level, MobSpawnType.NATURAL, helper.absolutePos(pos), level.random);
            helper.assertTrue(fits.test(new BlockPos(8, 1, 3)), "No aparece a oscuras");
            helper.assertTrue(!fits.test(new BlockPos(8, 1, 21)), "Aparece a la luz");
            helper.assertTrue(!fits.test(new BlockPos(8, 7, 12)), "Aparece a cielo abierto");
        });
    }
}
