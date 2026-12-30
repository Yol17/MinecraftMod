package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Eoscorpius;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.light.HeldLight;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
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
