package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Eoscorpius;
import io.github.yol17.finalera.entity.Pholiderpeton;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class Banco {
    @GameTest(template = "prueba_grande", batch = "banco1", timeoutTicks = 200000)
    public static void bancoSolo(GameTestHelper helper) {
        EscorpionTests.cave(helper);
        double floor = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
        Eoscorpius[] one = new Eoscorpius[1];
        int[] n = new int[3];
        helper.onEachTick(() -> {
            if (one[0] == null) {
                if (n[0] == 5) {
                    System.out.println("BANCO solo FIN fallas " + n[2] + " de " + n[0]);
                    helper.succeed();
                    n[0]++;
                    return;
                }
                if (n[0] > 150) return;
                one[0] = helper.spawn(ModEntities.EOSCORPIUS.get(), new BlockPos(8, 1, 20));
                n[1] = 0;
                return;
            }
            if (++n[1] == 20) one[0].climbSoon();
            boolean ok = one[0].isClinging() && one[0].getY() > floor + 1.5;
            if (ok || n[1] >= 900) {
                n[0]++;
                if (!ok) n[2]++;
                System.out.println("BANCO solo " + (ok ? "bien FALLA " + n[1] : "FALLA en " + helper.relativePos(one[0].blockPosition()).toShortString() + " vivo " + one[0].isAlive() + one[0].trace));
                one[0].discard();
                one[0] = null;
            }
        });
    }

    @GameTest(template = "prueba_grande", batch = "banco2", timeoutTicks = 200000)
    public static void bancoMuchos(GameTestHelper helper) {
        EscorpionTests.cave(helper);
        java.util.Random rocks = new java.util.Random(7);
        for (int x = 1; x < 16; x++) {
            for (int z = 1; z < 24; z++) {
                boolean edge = x < 3 || x > 13 || z < 3 || z > 21;
                int tall = edge ? rocks.nextInt(6) : rocks.nextInt(9) == 0 ? 1 + rocks.nextInt(3) : 0;
                for (int y = 1; y <= tall; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
        }
        double floor = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
        List<Eoscorpius> all = new ArrayList<>();
        java.util.Map<Eoscorpius, String> diary = new java.util.HashMap<>();
        List<Eoscorpius> left = new ArrayList<>();
        int[] n = new int[3];
        helper.onEachTick(() -> {
            if (n[0] > 1) return;
            if (all.isEmpty()) {
                if (n[0] == 1) {
                    System.out.println("BANCO muchos FIN no treparon " + n[2] + " de " + 720);
                    helper.succeed();
                    n[0]++;
                    return;
                }
                for (int i = 0; i < 12; i++) {
                    BlockPos pos = new BlockPos(5 + 3 * (i % 3), 1, 5 + 4 * (i / 3));
                    helper.setBlock(pos, Blocks.AIR);
                    helper.setBlock(pos.above(), Blocks.AIR);
                    all.add(helper.spawn(ModEntities.EOSCORPIUS.get(), pos));
                }
                left.addAll(all);
                n[1] = 0;
                return;
            }
            n[1]++;
            if (n[1] % 200 == 0) for (Eoscorpius a : left) {
                var at = helper.relativeVec(a.position());
                var path = a.getNavigation().getPath();
                diary.merge(a, String.format(" [%d %.2f %.2f %.2f suelo=%s choca=%s trepa=%s v=%.3f,%.3f,%.3f %s va=%s]", n[1], at.x, at.y, at.z, a.onGround(), a.horizontalCollision, a.isClinging(), a.getDeltaMovement().x, a.getDeltaMovement().y, a.getDeltaMovement().z,
                        a.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList(), path == null ? "-" : helper.relativePos(path.getTarget()).toShortString() + "/" + path.getNextNodeIndex() + "de" + path.getNodeCount()), String::concat);
            }
            left.removeIf(a -> a.isPerched() && a.getY() > floor + 1.0);
            if (left.isEmpty() || n[1] >= 2400) {
                n[0]++;
                n[2] += left.size();
                System.out.println("BANCO muchos faltan " + left.size() + " a los " + n[1]);
                for (Eoscorpius a : left) System.out.println("BANCO muchos FALLA en " + helper.relativePos(a.blockPosition()).toShortString() + " vivo " + a.isAlive() + a.trace + " || " + diary.get(a));
                all.forEach(a -> a.discard());
                all.clear();
                left.clear();
            }
        });
    }

    @GameTest(template = "prueba_grande", batch = "banco3", timeoutTicks = 400000)
    public static void bancoPholi(GameTestHelper helper) {
        CarboniferoTests.pool(helper);
        Pholiderpeton[] one = new Pholiderpeton[1];
        int[] n = new int[3];
        boolean[] out = new boolean[1];
        StringBuilder diary = new StringBuilder();
        helper.onEachTick(() -> {
            if (one[0] == null) {
                if (n[0] == 150) {
                    System.out.println("BANCO pholi FIN fallas " + n[2] + " de " + n[0]);
                    helper.succeed();
                    n[0]++;
                    return;
                }
                if (n[0] > 150) return;
                one[0] = helper.spawn(ModEntities.PHOLIDERPETON.get(), new BlockPos(8, 2, 16));
                one[0].restless();
                n[1] = 0;
                out[0] = false;
                diary.setLength(0);
                return;
            }
            Pholiderpeton a = one[0];
            a.setNoActionTime(0);
            out[0] |= a.isAshore();
            if (++n[1] % 60 == 0) {
                var at = helper.relativeVec(a.position());
                diary.append(String.format(" [%d %.1f %.1f %.1f v%.2f %s %s%s]", n[1], at.x, at.y, at.z, a.getDeltaMovement().horizontalDistance(), a.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList(), a.isInWater() ? "agua" : a.onGround() ? "suelo" : "aire", a.isAshore() ? " afuera" : "") + a.trace());
            }
            boolean ok = out[0] && a.isInWater();
            if (ok || n[1] >= 6000) {
                n[0]++;
                if (!ok) n[2]++;
                System.out.println("BANCO pholi " + (ok ? "bien FALLA " + n[1] + a.searches : "FALLA salio " + out[0] + diary + a.searches));
                a.discard();
                one[0] = null;
            }
        });
    }
}
