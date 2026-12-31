package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.world.Crater;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.MudLagoon;
import io.github.yol17.finalera.world.StormTree;
import io.github.yol17.finalera.world.TitanField;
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

    @GameTest(template = "prueba_grande", batch = "campos", timeoutTicks = 6000)
    public static void elCraterDeTurbaEstaBienHecho(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        round(helper, past, TitanKind.ARTHROPLEURA, RiftTravel.home(past, BlockPos.ZERO, Era.PANTANO), 0, new ArrayList<>(), new ArrayList<>());
    }

    @GameTest(template = "prueba_grande", batch = "campos_laguna", timeoutTicks = 6000)
    public static void laLagunaDeBarroEstaBienHecha(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        round(helper, past, TitanKind.PHOLIDERPETON, RiftTravel.home(past, BlockPos.ZERO, Era.PANTANO), 0, new ArrayList<>(), new ArrayList<>());
    }

    @GameTest(template = "prueba_grande", batch = "campos_arbol", timeoutTicks = 6000)
    public static void elArbolDeLosRayosEstaBienHecho(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        round(helper, past, TitanKind.MEGANEURA, RiftTravel.home(past, BlockPos.ZERO, Era.QUEMADO), 0, new ArrayList<>(), new ArrayList<>());
    }

    private static final int ROUNDS = 3;

    /** El de verdad y, después, otros en lugares cada vez más difíciles, como si ese mundo ya estuviera explorado. */
    private static void round(GameTestHelper helper, ServerLevel past, TitanKind titan, BlockPos from, int round, List<BlockPos> done, List<String> all) {
        long start = System.nanoTime();
        TitanSites sites = round == 0 ? TitanSites.get(past) : new TitanSites(round * 200);
        TitanField field = sites.find(past, from, titan);
        helper.assertTrue(field != null, "No encontró lugar: " + sites.report(titan));
        sites.use(past);
        String name = titan.getSerializedName() + " " + field.center.toShortString();
        System.out.println("CAMPO " + name + ", llegada " + from.toShortString() + ", " + sites.report(titan) + ", " + (System.nanoTime() - start) / 1000000 + " ms");
        List<String> wrong = new ArrayList<>();
        if (field.far(from.getX(), from.getZ()) < 400.0) {
            wrong.add("Quedó pegado a la llegada");
        }
        if (!past.getUncachedNoiseBiome(field.center.getX() >> 2, 17, field.center.getZ() >> 2).is(TitanSites.biome(titan))) {
            wrong.add("No está en su bioma");
        }
        if (done.stream().anyMatch(old -> field.far(old.getX(), old.getZ()) < field.reach())) {
            wrong.add("Eligió una zona ya generada");
        }
        done.add(field.center);
        int reach = field.reach() + 16;
        for (int x = -reach; x <= reach; x += 16) {
            for (int z = -reach; z <= reach; z += 16) {
                past.getChunk(field.center.offset(x, 0, z));
            }
        }
        // Los puntos se anotan en el hilo del juego: hay que darle un respiro.
        helper.runAfterDelay(20, () -> {
            if (field instanceof Crater crater) {
                floor(past, crater, wrong);
                points(past, crater, wrong);
                walk(past, crater, crater.center, 90.0, wrong);
            } else if (field instanceof MudLagoon lagoon) {
                pool(past, lagoon, wrong);
                BlockPos shore = lagoon.onTrail(0, 32.0);
                walk(past, lagoon, shore, 90.0, wrong);
            }
            if (field instanceof StormTree tree) {
                climb(past, tree, wrong);
                walk(past, tree, tree.center, 90.0, wrong);
            }
            if (round == 0) {
                tracks(past, field, wrong);
            }
            int animals = past.getEntitiesOfClass(Mob.class, new AABB(field.center).inflate(50.0, 40.0, 50.0), mob -> !(mob instanceof Titan)).size();
            if (animals > 0) {
                wrong.add(animals + " animales en el campo");
            }
            wrong.forEach(one -> System.out.println("CAMPO ERROR " + name + " " + one));
            all.addAll(wrong);
            if (round < ROUNDS) {
                round(helper, past, titan, from, round + 1, done, all);
                return;
            }
            TitanSites.get(past);
            helper.assertTrue(all.isEmpty(), all.toString());
            helper.succeed();
        });
    }

    /** Que el rastro se vea en varios lugares del camino desde la llegada. */
    private static void tracks(ServerLevel past, TitanField field, List<String> wrong) {
        int seen = 0;
        int looked = 0;
        for (double along = field.trail + 10.0; along < field.length() - 60.0; along += 30.0) {
            BlockPos spot = field.onTrack(along);
            looked++;
            past.getChunk(spot);
            past.getChunk(spot.offset(5, 0, 5));
            past.getChunk(spot.offset(-5, 0, -5));
            past.getChunk(spot.offset(5, 0, -5));
            past.getChunk(spot.offset(-5, 0, 5));
            int mud = 0;
            for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-5, 0, -5), spot.offset(5, 0, 5))) {
                BlockPos top = past.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, pos).below();
                mud += past.getBlockState(top).is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT) || past.getBlockState(top).is(io.github.yol17.finalera.registry.ModBlocks.ASH.get()) || past.getBlockState(top).is(net.minecraft.world.level.block.Blocks.MUD) || past.getBlockState(top).is(io.github.yol17.finalera.registry.ModBlocks.PEAT.get()) ? 1 : 0;
            }
            seen += mud > 40 ? 1 : 0;
        }
        System.out.println("CAMPO huellas en " + seen + " de " + looked + " tramos, largo " + field.length());
        if (seen < looked / 2) {
            wrong.add("Las huellas se ven solo en " + seen + " de " + looked);
        }
    }

    /** Que se suba entero con el gancho, que las puntas miren al cielo, que haya lugar para posarse y que sobresalga de verdad. */
    private static void climb(ServerLevel past, StormTree tree, List<String> wrong) {
        TitanArenas.Site site = TitanArenas.get(past).find(TitanKind.MEGANEURA, tree.center);
        if (site == null) {
            wrong.add("No se anotó el campo");
            return;
        }
        System.out.println("CAMPO árbol: ganchos " + site.arena().points(TitanArena.CLIMB).size() + ", puntas " + site.arena().points(TitanArena.TIP).size() + ", posaderos "
                + site.arena().points(TitanArena.PERCH).size() + ", ramas " + site.arena().points(TitanArena.BRANCH).size());
        if (site.arena().points(TitanArena.CLIMB).size() != tree.hooks().size() || site.arena().points(TitanArena.TIP).size() != 6 || site.arena().points(TitanArena.PERCH).size() != 6 || site.arena().points(TitanArena.BRANCH).size() != 8) {
            wrong.add("Faltan puntos");
        }
        for (BlockPos tip : tree.tips()) {
            past.getChunk(tip);
            if (past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, tip.getX(), tip.getZ()) != tip.getY()) {
                wrong.add("La punta " + tip.toShortString() + " no mira al cielo: " + past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, tip.getX(), tip.getZ()));
            }
        }
        for (StormTree.Deck deck : tree.decks()) {
            int room = 0;
            StringBuilder what = new StringBuilder();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    room += past.getBlockState(deck.feet().offset(dx, -1, dz)).blocksMotion() ? 0 : 1;
                    for (int up = 0; up < 5; up++) {
                        if (!past.isEmptyBlock(deck.feet().offset(dx, up, dz))) {
                            room++;
                            what.append(past.getBlockState(deck.feet().offset(dx, up, dz)).getBlock()).append(dx).append(",").append(up).append(",").append(dz).append(" ");
                        }
                    }
                }
            }
            if (room > 0) {
                wrong.add("En " + deck.feet().toShortString() + " sobran o faltan " + room + " bloques " + what);
            }
        }
        // El gancho llega a 32 y necesita ver el tocón.
        Set<Integer> reached = new HashSet<>();
        ArrayDeque<net.minecraft.world.phys.Vec3> eyes = new ArrayDeque<>();
        for (int i = 0; i < 24; i++) {
            BlockPos spot = tree.center.offset((int) (Math.cos(i * Math.PI / 12.0) * 22.0), 0, (int) (Math.sin(i * Math.PI / 12.0) * 22.0));
            for (int up = -2; up < 4; up++) {
                if (stands(past, spot.above(up))) {
                    eyes.add(spot.above(up).getBottomCenter().add(0.0, 1.62, 0.0));
                }
            }
        }
        StringBuilder path = new StringBuilder();
        while (!eyes.isEmpty()) {
            net.minecraft.world.phys.Vec3 eye = eyes.poll();
            for (int i = 0; i < tree.hooks().size(); i++) {
                BlockPos hook = tree.hooks().get(i);
                net.minecraft.world.phys.Vec3 to = hook.getCenter();
                if (reached.contains(i / 4) || eye.distanceTo(to) > 30.0) {
                    continue;
                }
                net.minecraft.world.phys.BlockHitResult hit = past.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (hit.getBlockPos().distManhattan(hook) <= 1) {
                    reached.add(i / 4);
                    path.append(i / 4).append(' ');
                    BlockPos feet = tree.decks().get(i / 4).feet();
                    for (int[] side : new int[][] {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                        eyes.add(feet.offset(side[0], 0, side[1]).getBottomCenter().add(0.0, 1.62, 0.0));
                    }
                }
            }
        }
        int others = 0;
        for (int i = 0; i < 400; i++) {
            double far = 48.0 + i % 50;
            int x = tree.center.getX() + (int) (Math.cos(i * 0.7) * far);
            int z = tree.center.getZ() + (int) (Math.sin(i * 0.7) * far);
            past.getChunk(new BlockPos(x, 0, z));
            others = Math.max(others, past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) - tree.center.getY());
        }
        int soft = 0;
        int all = 0;
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
                double far = Math.hypot(dx, dz);
                if (far < 6.0 || far > 23.0) {
                    continue;
                }
                all++;
                for (int y = 5; y < 11; y++) {
                    if (past.getBlockState(tree.center.offset(dx, y, dz)).is(io.github.yol17.finalera.registry.ModBlocks.DEAD_BOUGHS.get())) {
                        soft++;
                        break;
                    }
                }
            }
        }
        System.out.println("CAMPO árbol: alto " + (tree.tips().getFirst().getY() - tree.center.getY()) + ", alrededor lo más alto " + others + ", se sube " + path + "de " + tree.decks().size() + ", colchón " + soft * 100 / all + "%");
        if (reached.size() < tree.decks().size() || others * 2 > StormTree.TALL) {
            wrong.add("se llega a " + path + "de " + tree.decks().size() + ", alrededor " + others);
        }
    }

    /** El barro no se escapa, el anillo se llena entero y nada más que el anillo, y las lomas quedan secas. */
    private static void pool(ServerLevel past, MudLagoon lagoon, List<String> wrong) {
        TitanArenas.Site site = TitanArenas.get(past).find(TitanKind.PHOLIDERPETON, lagoon.center);
        if (site == null) {
            wrong.add("No se anotó el campo");
            return;
        }
        if (site.arena().points(TitanArena.SHORE).size() != 24 || site.arena().points(TitanArena.FLOOD).size() != 24) {
            wrong.add("orillas " + site.arena().points(TitanArena.SHORE).size() + ", desbordes " + site.arena().points(TitanArena.FLOOD).size());
        }
        Set<BlockPos> mud = new HashSet<>();
        Set<BlockPos> ring = new HashSet<>();
        int cluttered = 0;
        int shallow = 0;
        int hollow = 0;
        int uneven = 0;
        String where = "";
        for (int dx = -38; dx <= 38; dx++) {
            for (int dz = -38; dz <= 38; dz++) {
                double far = Math.hypot(dx, dz);
                if (far > 38.0) {
                    continue;
                }
                BlockPos at = lagoon.center.offset(dx, -1, dz);
                double angle = Math.atan2(dz, dx);
                boolean pool = past.getBlockState(at).is(io.github.yol17.finalera.registry.ModBlocks.SWAMP_MUD.get());
                if (pool != far < lagoon.pool(angle)) {
                    uneven++;
                    where = at.toShortString();
                }
                if (pool) {
                    mud.add(at);
                    shallow += far < 8.0 && !past.getBlockState(at.below(5)).is(io.github.yol17.finalera.registry.ModBlocks.SWAMP_MUD.get()) ? 1 : 0;
                } else if (past.isEmptyBlock(at)) {
                    ring.add(at);
                    if (far >= lagoon.flood(angle)) {
                        uneven++;
                        where = at.toShortString();
                    }
                }
                for (int down = pool ? 7 : 2; down <= 10; down++) {
                    BlockPos under = lagoon.center.offset(dx, -down, dz);
                    if (!past.getBlockState(under).blocksMotion()) {
                        hollow++;
                        where = under.toShortString() + " " + past.getBlockState(under) + " sobre " + past.getBlockState(under.below()) + ", a " + (int) far + " del centro, pileta " + pool;
                    }
                }
                for (int up = 3; up <= 9; up++) {
                    cluttered += past.isEmptyBlock(at.above(up)) ? 0 : 1;
                }
            }
        }
        // La crecida: de vecino en vecino, solo por lugares vacíos.
        ArrayDeque<BlockPos> next = new ArrayDeque<>(mud);
        Set<BlockPos> wet = new HashSet<>();
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos to = at.relative(side);
                if (ring.contains(to) && wet.add(to)) {
                    next.add(to);
                } else if (past.isEmptyBlock(to) && !ring.contains(to)) {
                    uneven++;
                    where = "se escapa por " + to.toShortString();
                }
            }
        }
        long dry = lagoon.hills.stream().filter(hill -> past.getBlockState(hill.middle()).blocksMotion() && free(past, hill.middle().above(hill.tall() ? 2 : 1))).count();
        System.out.println("CAMPO laguna: barro " + mud.size() + ", anillo " + ring.size() + ", se inunda " + wet.size() + ", lomas secas " + dry);
        if (cluttered + shallow + hollow + uneven > 0 || wet.size() < ring.size() - 8 || ring.size() < 500 || dry != 6) {
            wrong.add("laguna: " + cluttered + " estorbos, " + shallow + " playos, " + hollow + " huecos, " + uneven + " fuera de lugar " + where + ", " + wet.size() + " de " + ring.size() + " inundados, " + dry + " lomas");
        }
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
    private static void walk(ServerLevel past, TitanField crater, BlockPos start, double least, List<String> wrong) {
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        Map<Long, Integer> heights = new HashMap<>(Map.of(BlockPos.asLong(start.getX(), 0, start.getZ()), start.getY()));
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
            for (double along = 26.0; along < crater.trail - 4.0; along += 2.0) {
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
            if (reached < least) {
                wrong.add("El surco " + trail + " se corta a " + reached);
            }
        }
        int stuck = 0;
        String where = "";
        for (int dx = -46; dx <= 46; dx++) {
            for (int dz = -46; dz <= 46; dz++) {
                BlockPos column = crater.center.offset(dx, 0, dz);
                if (dx * dx + dz * dz > (crater instanceof Crater ? 46 * 46 : 38 * 38) || heights.containsKey(BlockPos.asLong(column.getX(), 0, column.getZ()))) {
                    continue;
                }
                for (int y = 12; y >= -2; y--) {
                    if (stands(past, column.above(y)) && !past.getBlockState(column.above(y - 1)).is(BlockTags.LOGS) && !past.getBlockState(column.above(y - 1)).is(io.github.yol17.finalera.registry.ModBlocks.COAL_EMBERS.get())
                            && !past.getBlockState(column.above(y - 1)).is(io.github.yol17.finalera.registry.ModBlocks.DEAD_BOUGHS.get())) {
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
