package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.world.Crater;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import io.github.yol17.finalera.world.TitanSites;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los campos de batalla de los titanes, como lugares: dónde quedan, si se camina y si están despejados. La pelea se prueba aparte. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CamposTests {
    /** Si alguien parado ahí entra: piso firme, dos de alto y nada de agua. */
    private static boolean stands(ServerLevel level, BlockPos feet) {
        BlockState floor = level.getBlockState(feet.below());
        return floor.blocksMotion() && level.getFluidState(feet.below()).isEmpty() && free(level, feet) && free(level, feet.above());
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    @GameTest(template = "prueba_grande", batch = "campos", timeoutTicks = 4000)
    public static void elCraterDeTurbaEstaBienHecho(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos from = RiftTravel.home(past, BlockPos.ZERO, Era.PANTANO);
        long start = System.nanoTime();
        TitanSites sites = TitanSites.get(past);
        Crater crater = sites.find(past, from);
        helper.assertTrue(crater != null, "No encontró lugar: " + sites.report());
        System.out.println("CAMPO turba en " + crater.center.toShortString() + ", llegada " + from.toShortString() + ", " + sites.report() + ", " + (System.nanoTime() - start) / 1000000 + " ms");
        helper.assertTrue(Math.hypot(from.getX() - crater.center.getX(), from.getZ() - crater.center.getZ()) > 400.0, "Quedó pegado a la llegada");
        helper.assertTrue(past.getUncachedNoiseBiome(crater.center.getX() >> 2, 17, crater.center.getZ() >> 2).is(ModBiomes.COAL_SWAMP), "No está en la selva");
        // Cómo es el relieve de la selva, para saber qué tan exigente se puede ser.
        java.util.TreeMap<Integer, Integer> spreads = new java.util.TreeMap<>();
        java.util.TreeMap<Integer, Integer> lows = new java.util.TreeMap<>();
        for (int i = 0; i < 1500; i++) {
            int[] relief = TitanSites.relief(past, from.getX() + i % 40 * 100 - 2000, from.getZ() + i / 40 * 100 - 1900);
            if (relief != null) {
                spreads.merge((relief[1] - relief[0]) / 3 * 3, 1, Integer::sum);
                lows.merge(relief[0] / 3 * 3, 1, Integer::sum);
            }
        }
        System.out.println("CAMPO relieve: diferencias " + spreads + ", mínimos " + lows);
        for (int x = -TitanSites.REACH - 16; x <= TitanSites.REACH + 16; x += 16) {
            for (int z = -TitanSites.REACH - 16; z <= TitanSites.REACH + 16; z += 16) {
                past.getChunk(crater.center.offset(x, 0, z));
            }
        }
        // Los puntos se anotan en el hilo del juego: hay que darle un respiro.
        helper.runAfterDelay(20, () -> {
            List<String> wrong = new ArrayList<>();
            floor(past, crater, wrong);
            points(past, crater, wrong);
            walk(past, crater, wrong);
            int animals = past.getEntitiesOfClass(Mob.class, new AABB(crater.center).inflate(50.0, 40.0, 50.0), mob -> !(mob instanceof TitanArthropleura)).size();
            if (animals > 0) {
                wrong.add(animals + " animales en el campo");
            }
            // En un mundo ya explorado busca otro lugar: ese ya está generado.
            TitanSites again = new TitanSites();
            Crater other = again.find(past, from);
            System.out.println("CAMPO con el primero ya generado: " + (other == null ? null : other.center.toShortString()) + ", " + again.report());
            if (other == null || other.far(crater.center.getX(), crater.center.getZ()) < TitanSites.REACH) {
                wrong.add("Eligió una zona ya generada");
            }
            wrong.forEach(one -> System.out.println("CAMPO ERROR " + one));
            helper.assertTrue(wrong.isEmpty(), wrong.toString());
            helper.succeed();
        });
    }

    /** Parejo, sin agua ni pozos, macizo abajo y despejado arriba. */
    private static void floor(ServerLevel past, Crater crater, List<String> wrong) {
        int holes = 0;
        int cluttered = 0;
        int hollow = 0;
        String where = "";
        for (int dx = -34; dx <= 34; dx++) {
            for (int dz = -34; dz <= 34; dz++) {
                BlockPos feet = crater.center.offset(dx, 0, dz);
                if (dx * dx + dz * dz > 34 * 34 || crater.trunks.stream().anyMatch(trunk -> Math.hypot(trunk.base().getX() - feet.getX(), trunk.base().getZ() - feet.getZ()) < 7.5)) {
                    continue;
                }
                if (!past.getBlockState(feet.below()).blocksMotion()) {
                    holes++;
                    where = feet.toShortString();
                }
                for (int down = 2; down <= 6; down++) {
                    hollow += past.getBlockState(feet.below(down)).blocksMotion() ? 0 : 1;
                }
                for (int up = 0; up <= 12; up++) {
                    if (!past.isEmptyBlock(feet.above(up))) {
                        cluttered++;
                        where = feet.above(up).toShortString() + " " + past.getBlockState(feet.above(up)).getBlock();
                    }
                }
            }
        }
        if (holes + cluttered + hollow > 0) {
            wrong.add("piso: " + holes + " pozos, " + cluttered + " estorbos, " + hollow + " huecos abajo, " + where);
        }
    }

    private static void points(ServerLevel past, Crater crater, List<String> wrong) {
        TitanArenas.Site site = TitanArenas.get(past).find(TitanKind.ARTHROPLEURA, crater.center);
        if (site == null) {
            wrong.add("No se anotó el campo");
            return;
        }
        List<BlockPos> trees = site.arena().points(TitanArena.TREE);
        if (trees.size() < 8 || trees.size() > 10 || site.arena().points(TitanArena.SHORE).size() != 24) {
            wrong.add("árboles " + trees.size() + ", orillas " + site.arena().points(TitanArena.SHORE).size());
        }
        List<List<BlockPos>> logs = new ArrayList<>();
        for (BlockPos tree : trees) {
            if (!TitanArthropleura.isBigTrunk(past, tree.above()) || !TitanArthropleura.isBigTrunk(past, tree.above(2))) {
                wrong.add("El tronco de " + tree.toShortString() + " no cuenta como grande");
            }
            logs.add(BlockPos.betweenClosedStream(tree.offset(-6, 1, -6), tree.offset(6, 1, 6)).filter(pos -> past.getBlockState(pos).is(BlockTags.LOGS)).map(BlockPos::immutable).toList());
        }
        double least = 999.0;
        for (int i = 0; i < logs.size(); i++) {
            for (int j = 0; j < i; j++) {
                for (BlockPos a : logs.get(i)) {
                    for (BlockPos b : logs.get(j)) {
                        least = Math.min(least, Math.sqrt(a.distSqr(b)) - 1.0);
                    }
                }
            }
        }
        System.out.println("CAMPO entre troncos hay " + least);
        if (least < 12.0) {
            wrong.add("Entre dos troncos hay solo " + least);
        }
    }

    /** Desde el centro se sale caminando por los tres surcos, y no hay ningún lugar del que no se pueda volver. */
    private static void walk(ServerLevel past, Crater crater, List<String> wrong) {
        Set<BlockPos> seen = new HashSet<>(Set.of(crater.center));
        Map<Long, Integer> heights = new HashMap<>(Map.of(BlockPos.asLong(crater.center.getX(), 0, crater.center.getZ()), crater.center.getY()));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -1; up--) {
                    BlockPos to = at.relative(side).above(up);
                    if (crater.far(to.getX(), to.getZ()) > 140.0 || !stands(past, to) || up == 1 && !free(past, at.above(2)) || up == -1 && !free(past, to.above(2))) {
                        continue;
                    }
                    if (seen.add(to)) {
                        next.add(to);
                        heights.put(BlockPos.asLong(to.getX(), 0, to.getZ()), to.getY());
                    }
                    break;
                }
            }
        }
        for (int trail = 0; trail < 3; trail++) {
            double reached = 0.0;
            for (double along = 20.0; along < 126.0; along += 2.0) {
                BlockPos spot = crater.onTrail(trail, along);
                boolean here = false;
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        here |= heights.containsKey(BlockPos.asLong(spot.getX() + dx, 0, spot.getZ() + dz));
                    }
                }
                if (!here) {
                    break;
                }
                reached = along;
            }
            System.out.println("CAMPO surco " + trail + " hasta " + reached);
            if (reached < 90.0) {
                wrong.add("El surco " + trail + " se corta a " + reached);
            }
        }
        int stuck = 0;
        String where = "";
        for (int dx = -46; dx <= 46; dx++) {
            for (int dz = -46; dz <= 46; dz++) {
                BlockPos column = crater.center.offset(dx, 0, dz);
                if (dx * dx + dz * dz > 46 * 46 || heights.containsKey(BlockPos.asLong(column.getX(), 0, column.getZ()))) {
                    continue;
                }
                for (int y = 12; y >= -2; y--) {
                    if (stands(past, column.above(y)) && !past.getBlockState(column.above(y - 1)).is(BlockTags.LOGS) && !past.getBlockState(column.above(y - 1)).is(io.github.yol17.finalera.registry.ModBlocks.COAL_EMBERS.get())) {
                        stuck++;
                        where = column.above(y).toShortString();
                    }
                }
            }
        }
        if (stuck > 0) {
            wrong.add(stuck + " lugares sin salida, " + where);
        }
    }
}
