package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FloodFindBlock;
import io.github.yol17.finalera.event.AmphibianNight;
import io.github.yol17.finalera.event.DryStorm;
import io.github.yol17.finalera.event.EventDirector;
import io.github.yol17.finalera.event.EventGround;
import io.github.yol17.finalera.event.EventKind;
import io.github.yol17.finalera.event.Flood;
import io.github.yol17.finalera.event.GiantStorm;
import io.github.yol17.finalera.event.Guests;
import io.github.yol17.finalera.event.LastPool;
import io.github.yol17.finalera.event.Look;
import io.github.yol17.finalera.event.Quake;
import io.github.yol17.finalera.event.Spared;
import io.github.yol17.finalera.fire.Wildfires;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los eventos del mundo del Carbonífero. Casi todo se prueba en plataformas a mucha altura, donde se sabe qué había antes. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class EventosTests {
    /** El suelo de las plataformas: el último bloque de tierra. */
    private static final int TOP = 220;
    private static final BlockPos MIDDLE = new BlockPos(408, TOP, 408);

    private static void say(String what) {
        System.out.println("EVENTO " + what);
    }

    // ---------- el escenario ----------

    private static void load(ServerLevel level, BlockPos center, int radius, boolean on) {
        for (int x = center.getX() - radius >> 4; x <= center.getX() + radius >> 4; x++) {
            for (int z = center.getZ() - radius >> 4; z <= center.getZ() + radius >> 4; z++) {
                level.getChunk(x, z);
                level.setChunkForced(x, z, on);
            }
        }
    }

    /** Un llano redondo de tierra sobre piedra, con ese espesor. */
    private static void plain(ServerLevel level, BlockPos center, int radius, int thick) {
        load(level, center, radius, true);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 1 - thick, -radius), center.offset(radius, 16, radius))) {
            int down = center.getY() - pos.getY();
            Block block = down < 0 ? Blocks.AIR : down == 0 ? Blocks.COARSE_DIRT : down < 3 ? Blocks.DIRT : Blocks.STONE;
            level.setBlock(pos, block.defaultBlockState(), 18);
        }
    }

    /** Un pozo redondo con agua hasta el ras del suelo. */
    private static void lake(ServerLevel level, BlockPos center, int radius, int deep) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 1 - deep, -radius), center.offset(radius, 0, radius))) {
            if (Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ()) < radius) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 18);
            }
        }
    }

    private static void wipe(ServerLevel level, BlockPos center, int radius, int thick) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(center).inflate(radius + 20, 40, radius + 20))) {
            mob.discard();
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 1 - thick, -radius), center.offset(radius, 16, radius))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            }
        }
        load(level, center, radius, false);
    }

    private static void tree(ServerLevel level, BlockPos base, int tall) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, tall - 2, -2), base.offset(2, tall + 1, 2))) {
            level.setBlock(pos, ModBlocks.CORDAITES_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 18);
        }
        for (int y = 0; y < tall; y++) {
            level.setBlock(base.above(y), ModBlocks.CORDAITES_LOG.get().defaultBlockState(), 18);
        }
    }

    /** Una casa de cinco por cinco, con techo y un hueco de puerta. Devuelve sus bloques. */
    private static Set<BlockPos> house(ServerLevel level, BlockPos corner, BlockState wall, boolean noted) {
        Set<BlockPos> all = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(4, 3, 4))) {
            int x = pos.getX() - corner.getX();
            int y = pos.getY() - corner.getY();
            int z = pos.getZ() - corner.getZ();
            if ((x % 4 == 0 || z % 4 == 0 || y == 3) && !(z == 0 && x == 2 && y < 2)) {
                level.setBlock(pos, wall, 18);
                all.add(pos.immutable());
                if (noted) {
                    PlayerBuilt.add(level, pos);
                }
            }
        }
        return all;
    }

    private static Map<BlockPos, BlockState> photo(ServerLevel level, BlockPos center, int radius, int down, int up) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -down, -radius), center.offset(radius, up, radius))) {
            all.put(pos.immutable(), level.getBlockState(pos));
        }
        return all;
    }

    private static List<String> changes(ServerLevel level, Map<BlockPos, BlockState> before) {
        List<String> changed = new ArrayList<>();
        before.forEach((pos, state) -> {
            if (level.getBlockState(pos) != state) {
                changed.add(pos.toShortString() + ": " + state.getBlock().getDescriptionId() + " -> " + level.getBlockState(pos));
            }
        });
        return changed;
    }

    /** Alguien de verdad parado ahí: sin nadie cerca, los eventos terminan solos. */
    private static ServerPlayer witness(GameTestHelper helper, ServerLevel level, BlockPos feet) {
        ServerPlayer player = CarboniferoTests.visitor(helper, 0.0, 2.0, 0.0);
        player.teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        player.setInvulnerable(true);
        helper.assertTrue(level.players().contains(player), "El testigo no llegó a " + level.dimension().location());
        return player;
    }

    private static EventDirector fresh(GameTestHelper helper) {
        EventDirector director = EventDirector.get(helper.getLevel().getServer());
        // Si otra prueba falló, su testigo sigue parado ahí.
        for (ServerPlayer old : List.copyOf(helper.getLevel().getServer().getPlayerList().getPlayers())) {
            if (old.getGameProfile().getName().equals("visitante") && Era.of(old.level().dimension()) != null) {
                CarboniferoTests.leave(helper, old);
            }
        }
        director.stop(helper.getLevel().getServer());
        director.advance(helper.getLevel().getServer(), 400);
        return director;
    }

    /** Lo mismo que cerrar el juego y volver a abrirlo. */
    private static EventDirector reopen(GameTestHelper helper, EventDirector director) {
        MinecraftServer server = helper.getLevel().getServer();
        CompoundTag saved = director.save(new CompoundTag(), server.registryAccess());
        EventDirector again = EventDirector.load(saved.copy(), server.registryAccess());
        server.overworld().getDataStorage().set("finalera_events", again);
        helper.assertTrue(EventDirector.get(server) == again && again.save(new CompoundTag(), server.registryAccess()).equals(saved), "No quedó igual al guardar y volver a cargar");
        return again;
    }

    // ---------- las reglas ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_reglas")
    public static void cadaEpocaConLosSuyosYSinRepetir(GameTestHelper helper) {
        RandomSource random = RandomSource.create(5);
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            Map<EventKind, Integer> plain = new EnumMap<>(EventKind.class);
            Map<EventKind, Integer> range = new EnumMap<>(EventKind.class);
            EventKind last = null;
            for (int i = 0; i < 4000; i++) {
                EventKind kind = EventDirector.choose(era, last, false, random);
                helper.assertTrue(kind != last && kind.eras.contains(era), "En " + era + " salió " + kind + " después de " + last);
                plain.merge(kind, 1, Integer::sum);
                last = kind;
                range.merge(EventDirector.choose(era, null, true, random), 1, Integer::sum);
            }
            say("reparto en " + era.millions + ": " + plain + "; en la cordillera " + range);
            helper.assertTrue(plain.size() == EventKind.values().length - (era == Era.PANTANO ? 2 : 3), "Falta alguno en " + era + ": " + plain);
            helper.assertTrue(range.get(EventKind.QUAKE) > plain.get(EventKind.QUAKE) * 1.5, "En la cordillera no tiembla más: " + range);
        }
        for (EventKind kind : EventKind.values()) {
            helper.assertTrue(EventKind.find(kind.id) == kind && kind.eras.contains(kind.page().era), "Mal anotado: " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "eventos_cuando", timeoutTicks = 400)
    public static void noEmpiezaReciénLlegadoNiEnLaMáquinaNiEnUnCampo(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        EventDirector director = fresh(helper);
        plain(past, MIDDLE, 20, 3);
        ServerPlayer player = witness(helper, past, MIDDLE.above());
        helper.runAfterDelay(5, () -> {
            long now = helper.getLevel().getServer().overworld().getGameTime();
            helper.assertTrue(!director.isReady(player, now), "Empieza recién llegado");
            helper.assertTrue(director.isReady(player, now + EventDirector.SETTLED + 10), "No empieza nunca");
            // Con la máquina al lado, no.
            UUID ship = UUID.randomUUID();
            Fleet.get(past.getServer()).moved(ship, past.dimension(), MIDDLE.offset(10, 0, 0));
            helper.assertTrue(!director.isReady(player, now + EventDirector.SETTLED + 10) && Spared.of(past).covers(MIDDLE), "Alcanza a la máquina");
            Fleet.get(past.getServer()).moved(ship, Level.END, BlockPos.ZERO);
            // Y el comando no lo larga en la época que no es, ni dos a la vez.
            helper.assertTrue(!director.start(past, EventKind.LAST_POOL, MIDDLE.above()), "El charco es de 305");
            helper.assertTrue(director.start(past, EventKind.STORM, MIDDLE.above()) && !director.start(past, EventKind.QUAKE, MIDDLE.above()), "Dos a la vez");
            helper.assertTrue(director.stop(past.getServer()) && director.now() == null && !director.stop(past.getServer()), "No se corta");
            CarboniferoTests.leave(helper, player);
            wipe(past, MIDDLE, 20, 3);
            helper.succeed();
        });
    }

    // ---------- crecida ----------

    /** Que en ningún lado haya una pared de agua ni agua en el aire. Devuelve cuántos bloques puso. */
    private static int checkWater(GameTestHelper helper, ServerLevel level, BlockPos center) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-50, -6, -50), center.offset(50, 4, 50))) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.FLOOD_WATER.get())) {
                continue;
            }
            count++;
            helper.assertTrue(!level.isEmptyBlock(pos.below()), "Agua en el aire en " + pos.toShortString());
            int height = EventGround.isWater(level, pos.above()) ? 8 : state.getFluidState().getAmount();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                BlockState beside = level.getBlockState(next);
                int other = EventGround.isWater(level, next) ? EventGround.isWater(level, next.above()) ? 8 : level.getFluidState(next).getAmount() : 0;
                if (beside.getCollisionShape(level, next).isEmpty()) {
                    helper.assertTrue(height - other <= 2, "Pared de agua en " + pos.toShortString() + ": " + height + " contra " + other + " de " + beside);
                }
            }
        }
        return count;
    }

    @GameTest(template = "prueba_vacia", batch = "eventos_crecida", timeoutTicks = 1200)
    public static void laCrecidaSubeYBajaSinDejarRestos(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        MinecraftServer server = past.getServer();
        plain(past, MIDDLE, 56, 7);
        // Hasta que esos chunks no terminan de cargar, lo que aparece ahí no cuenta.
        helper.runAfterDelay(60, () -> {
        EventDirector director = fresh(helper);
        lake(past, MIDDLE.offset(-14, 0, 0), 9, 4);
        RandomSource random = RandomSource.create(3);
        for (int i = 0; i < 700; i++) {
            BlockPos pos = MIDDLE.offset(random.nextInt(90) - 45, 1, random.nextInt(90) - 45);
            if (past.getBlockState(pos.below()).is(Blocks.COARSE_DIRT)) {
                past.setBlock(pos, (i % 5 == 0 ? Blocks.DIRT : i % 7 == 0 ? ModBlocks.CALAMITES.get() : ModBlocks.MEDULLOSA.get()).defaultBlockState(), 18);
            }
        }
        tree(past, MIDDLE.offset(6, 1, -14), 7);
        // Una loma, la boca de una cueva, una casa anotada y otra de antes de que se anotara.
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(18, 1, -10), MIDDLE.offset(26, 4, -2))) {
            past.setBlock(pos, Blocks.STONE.defaultBlockState(), 18);
        }
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(0, -5, 14), MIDDLE.offset(2, 1, 16))) {
            past.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
        }
        Set<BlockPos> built = house(past, MIDDLE.offset(12, 1, 8), Blocks.MUD_BRICKS.defaultBlockState(), true);
        built.addAll(house(past, MIDDLE.offset(-6, 1, -22), Blocks.OAK_PLANKS.defaultBlockState(), false));
        Map<BlockPos, BlockState> before = photo(past, MIDDLE, 56, 7, 8);
        ServerPlayer player = witness(helper, past, MIDDLE.offset(22, 5, -6));
        helper.assertTrue(director.start(past, EventKind.FLOOD, MIDDLE.above()), "No encontró dónde crecer");
        double worst = 0.0;
        int ticks = 0;
        while (!((Flood) director.now()).isHigh() && ticks < 6000) {
            long from = System.nanoTime();
            director.advance(server, 1);
            worst = Math.max(worst, (System.nanoTime() - from) / 1.0e6);
            if (++ticks % 300 == 0) {
                checkWater(helper, past, MIDDLE);
            }
            if (ticks == 700) {
                director = reopen(helper, director);
            }
        }
        int water = checkWater(helper, past, MIDDLE);
        say("crecida: " + ((Flood) director.now()).size() + " columnas, " + water + " bloques de agua en " + ticks + " ticks; el peor tardó " + worst + " ms");
        helper.assertTrue(water > 2500, "Casi no creció: " + water);
        helper.assertTrue(past.getBlockState(MIDDLE.offset(2, 2, 2)).is(ModBlocks.FLOOD_WATER.get()) || past.getBlockState(MIDDLE.offset(3, 2, 3)).is(ModBlocks.FLOOD_WATER.get()), "No subió dos bloques");
        for (BlockPos pos : built) {
            for (Direction side : Direction.values()) {
                helper.assertTrue(!past.getBlockState(pos.relative(side)).is(ModBlocks.FLOOD_WATER.get()) && past.getBlockState(pos) == before.get(pos), "Tocó la casa en " + pos.toShortString());
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(0, -5, 14), MIDDLE.offset(2, 2, 16))) {
            helper.assertTrue(!EventGround.isWater(past, pos), "Entró a la cueva");
        }
        List<Mob> big = past.getEntitiesOfClass(Mob.class, new AABB(MIDDLE).inflate(50.0), Guests::isGuest);
        helper.assertTrue(!big.isEmpty() && big.stream().allMatch(LivingEntity::isInWater) || big.stream().allMatch(mob -> EventGround.isWater(past, mob.blockPosition())) && !big.isEmpty(), "No entró ninguno de los grandes: " + big);
        // Lo que alguien ponga con el agua alta se queda.
        BlockPos mine = MIDDLE.offset(4, 1, 20);
        past.setBlock(mine, Blocks.COBBLESTONE.defaultBlockState(), 3);
        PlayerBuilt.add(past, mine);
        before.put(mine, Blocks.COBBLESTONE.defaultBlockState());
        director = reopen(helper, director);
        ticks = 0;
        while (director.now() != null && ticks++ < 12000) {
            director.advance(server, 1);
            if (ticks > Flood.STAY && ticks % 300 == 0) {
                checkWater(helper, past, MIDDLE);
            }
        }
        director.advance(server, 200);
        helper.assertTrue(director.now() == null && director.owed() == 0, "Quedó algo sin devolver: " + director.owed());
        Map<FloodFindBlock.Find, Integer> finds = new EnumMap<>(FloodFindBlock.Find.class);
        for (BlockPos pos : List.copyOf(before.keySet())) {
            if (past.getBlockState(pos).is(ModBlocks.FLOOD_FIND.get())) {
                finds.merge(past.getBlockState(pos).getValue(FloodFindBlock.FIND), 1, Integer::sum);
                before.remove(pos);
            }
        }
        List<String> changed = changes(past, before);
        say("crecida: quedaron " + finds + " y " + changed.size() + " bloques distintos");
        helper.assertTrue(changed.isEmpty(), "No quedó como estaba: " + changed.subList(0, Math.min(6, changed.size())));
        helper.assertTrue(finds.size() == 3, "No dejó de las tres cosas: " + finds);
        helper.assertTrue(FieldNotes.of(player).has(EventKind.FLOOD.page()), "No se anotó en el cuaderno");
        // Cortada a la mitad, también vuelve todo.
        helper.assertTrue(director.start(past, EventKind.FLOOD, MIDDLE.above()), "No volvió a empezar");
        director.advance(server, 900);
        helper.assertTrue(checkWater(helper, past, MIDDLE) > 500, "No llegó a crecer");
        director.stop(server);
        director.advance(server, 400);
        helper.assertTrue(director.owed() == 0 && changes(past, before).isEmpty(), "Cortada a la mitad no volvió: " + changes(past, before).size());
        CarboniferoTests.leave(helper, player);
        wipe(past, MIDDLE, 56, 7);
        helper.succeed();
        });
    }

    /** En pantanos de verdad, hechos por el generador. */
    @GameTest(template = "prueba_vacia", batch = "eventos_crecida_real", timeoutTicks = 2400)
    public static void laCrecidaEnPantanosDeVerdad(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        EventDirector director = fresh(helper);
        MinecraftServer server = past.getServer();
        int done = 0;
        for (int i = 0; i < 6 && done < 3; i++) {
            BlockPos spot = new BlockPos(1500 + i * 340, 0, -200 + i % 3 * 260);
            load(past, spot, 64, true);
            BlockPos feet = EventGround.ground(past, spot.getX(), spot.getZ()).above();
            long from = System.nanoTime();
            boolean started = director.start(past, EventKind.FLOOD, feet);
            double plan = (System.nanoTime() - from) / 1.0e6;
            say("crecida en " + feet.toShortString() + " (" + past.getBiome(feet).getRegisteredName() + "): " + started + ", buscar lugar tardó " + plan + " ms");
            if (started) {
                done++;
                BlockPos center = director.now().center();
                Map<BlockPos, BlockState> before = photo(past, center, 50, 3, 4);
                ServerPlayer player = witness(helper, past, feet.above(30));
                double worst = 0.0;
                int ticks = 0;
                while (!((Flood) director.now()).isHigh() && ticks++ < 6000) {
                    from = System.nanoTime();
                    director.advance(server, 1);
                    worst = Math.max(worst, (System.nanoTime() - from) / 1.0e6);
                }
                int water = checkWater(helper, past, center);
                ticks = 0;
                while (director.now() != null && ticks++ < 12000) {
                    director.advance(server, 1);
                }
                director.advance(server, 300);
                if (done == 1) {
                    // Y una tormenta entera en ese mismo bosque: cuántos árboles quedan marcados.
                    helper.assertTrue(director.start(past, EventKind.STORM, feet), "No empezó la tormenta");
                    director.advance(server, GiantStorm.HUSH + GiantStorm.RAGE + 60);
                    int scars = 0;
                    for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-60, -6, -60), feet.offset(60, 14, 60))) {
                        if (past.getBlockState(pos).is(ModBlocks.RESIN_SCAR.get())) {
                            scars++;
                        }
                    }
                    say("  la tormenta en ese bosque deja " + scars + " heridas con resina");
                    helper.assertTrue(scars > 2 && scars <= 20, "Heridas en el bosque de verdad: " + scars);
                    before.entrySet().removeIf(one -> past.getBlockState(one.getKey()) != one.getValue() && (past.getBlockState(one.getKey()).is(ModBlocks.RESIN_SCAR.get()) || past.getBlockState(one.getKey()).is(ModBlocks.CHARRED_LOG.get())));
                }
                before.keySet().removeIf(pos -> past.getBlockState(pos).is(ModBlocks.FLOOD_FIND.get()));
                List<String> changed = changes(past, before);
                say("  " + water + " bloques de agua, el peor tick " + worst + " ms, " + changed.size() + " distintos al final " + changed.subList(0, Math.min(3, changed.size())));
                helper.assertTrue(changed.isEmpty() && director.owed() == 0, "En " + center.toShortString() + " no quedó como estaba: " + changed.subList(0, Math.min(6, changed.size())));
                CarboniferoTests.leave(helper, player);
            }
            load(past, spot, 64, false);
        }
        helper.assertTrue(done > 0, "En ningún pantano encontró lugar");
        helper.succeed();
    }

    // ---------- temblor ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_temblor", timeoutTicks = 1200)
    public static void laGrietaSeAbreLejosDeLaCasaYAlCerrarseLevanta(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        MinecraftServer server = past.getServer();
        plain(past, MIDDLE, 62, 22);
        // Hasta que esos chunks no terminan de cargar, lo que aparece ahí no cuenta.
        helper.runAfterDelay(60, () -> {
        EventDirector director = fresh(helper);
        Set<BlockPos> built = house(past, MIDDLE.offset(-26, 1, 0), Blocks.MUD_BRICKS.defaultBlockState(), true);
        for (int i = 0; i < 80; i++) {
            past.setBlock(MIDDLE.offset(i % 16 * 5 - 38, 1, i / 16 * 13 - 30), ModBlocks.DRY_FERN.get().defaultBlockState(), 18);
        }
        Map<BlockPos, BlockState> before = photo(past, MIDDLE, 62, 22, 6);
        ServerPlayer player = witness(helper, past, MIDDLE.above());
        helper.assertTrue(director.start(past, EventKind.QUAKE, MIDDLE.above()), "No encontró dónde abrirse");
        Quake quake = (Quake) director.now();
        Set<BlockPos> hole = quake.hole();
        helper.assertTrue(quake.look() == Look.UNEASE, "No avisa antes");
        director.advance(server, Quake.OPENS + 60);
        helper.assertTrue(quake.look() == Look.SHAKE && hole.stream().allMatch(past::isEmptyBlock), "No se abrió entera");
        for (BlockPos pos : hole) {
            for (BlockPos wall : built) {
                helper.assertTrue(Math.hypot(pos.getX() - wall.getX(), pos.getZ() - wall.getZ()) >= Quake.FAR_FROM_HOME, "Se abrió a " + Math.sqrt(pos.distSqr(wall)) + " de la casa");
            }
        }
        int ores = 0;
        for (Map.Entry<BlockPos, BlockState> one : before.entrySet()) {
            ores += !hole.contains(one.getKey()) && one.getValue().blocksMotion() && past.getBlockState(one.getKey()) != one.getValue() ? 1 : 0;
        }
        int deepest = hole.stream().mapToInt(BlockPos::getY).min().orElse(0);
        say("grieta: " + hole.size() + " bloques, " + (TOP - deepest + 1) + " de hondo, " + ores + " minerales, a " + (int) Math.sqrt(quake.center().distSqr(MIDDLE)) + " del jugador");
        helper.assertTrue(ores > 20 && TOP - deepest >= 10, "Pobre o playa: " + ores + " minerales y " + (TOP - deepest));
        // Se baja y se sube caminando: de una columna a la otra, por el medio, nunca hay más de un par de bloques.
        director = reopen(helper, director);
        // Alguien se quedó en el fondo, y otro puso un bloque adentro.
        BlockPos bottom = hole.stream().filter(pos -> pos.getY() == deepest).findFirst().orElseThrow();
        Mob trapped = ModEntities.MELANEDAPHODON.get().create(past);
        trapped.moveTo(bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5);
        past.addFreshEntity(trapped);
        player.teleportTo(past, bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5, 0.0F, 0.0F);
        BlockPos mine = hole.stream().filter(pos -> pos.getY() == TOP - 1 && pos.distSqr(bottom) > 30.0).findFirst().orElseThrow();
        past.setBlock(mine, Blocks.COBBLESTONE.defaultBlockState(), 3);
        PlayerBuilt.add(past, mine);
        before.put(mine, Blocks.COBBLESTONE.defaultBlockState());
        float health = trapped.getHealth();
        director.advance(server, Quake.OPEN + 60);
        helper.assertTrue(director.now().look() == Look.CREAK && past.isEmptyBlock(bottom), "No cruje antes de cerrarse");
        director.advance(server, 1200);
        helper.assertTrue(director.now() == null && director.owed() == 0, "No terminó de cerrarse: " + director.owed());
        List<String> changed = changes(past, before);
        helper.assertTrue(changed.isEmpty(), "No quedó como estaba: " + changed.size() + " " + changed.subList(0, Math.min(5, changed.size())));
        for (LivingEntity one : List.of(trapped, player)) {
            helper.assertTrue(one.isAlive() && one.getY() >= TOP + 0.9 && past.noCollision(one), one.getName().getString() + " quedó en " + one.position());
        }
        helper.assertTrue(trapped.getHealth() == health, "Lo lastimó");
        helper.assertTrue(FieldNotes.of(player).has(EventKind.QUAKE.page()), "No se anotó en el cuaderno");
        CarboniferoTests.leave(helper, player);
        wipe(past, MIDDLE, 62, 22);
        helper.succeed();
        });
    }

    // ---------- tormenta gigante ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_tormenta", timeoutTicks = 1600)
    public static void laTormentaRespetaLoConstruidoYDejaResina(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        MinecraftServer server = past.getServer();
        plain(past, MIDDLE, 70, 4);
        // Hasta que esos chunks no terminan de cargar, lo que aparece ahí no cuenta.
        helper.runAfterDelay(60, () -> {
        EventDirector director = fresh(helper);
        for (int i = 0; i < 49; i++) {
            BlockPos base = MIDDLE.offset(i % 7 * 15 - 45, 1, i / 7 * 15 - 45);
            tree(past, base, 8 + i % 3);
        }
        Set<BlockPos> built = house(past, MIDDLE.offset(5, 1, 5), Blocks.MUD_BRICKS.defaultBlockState(), true);
        // Una cabaña de troncos parados: no es un árbol.
        built.addAll(house(past, MIDDLE.offset(-24, 1, 6), ModBlocks.CORDAITES_LOG.get().defaultBlockState(), true));
        Map<BlockPos, BlockState> before = photo(past, MIDDLE, 70, 4, 14);
        // Qué tapa y qué no.
        BlockPos stump = MIDDLE.offset(-7, 1, -7);
        for (int i = 0; i < 9; i++) {
            if (i != 4 && i != 5) {
                for (int y = 0; y < 3; y++) {
                    past.setBlock(stump.offset(i % 3 - 1, y, i / 3 - 1), ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState(), 18);
                    before.put(stump.offset(i % 3 - 1, y, i / 3 - 1), ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState());
                }
            }
        }
        helper.assertTrue(EventGround.cover(past, MIDDLE.offset(-7, 1, 2)) == EventGround.Cover.OPEN, "Al aire libre da " + EventGround.cover(past, MIDDLE.offset(-7, 1, 2)));
        helper.assertTrue(EventGround.cover(past, MIDDLE.offset(1, 1, 0)) == EventGround.Cover.TREES, "Bajo un árbol da " + EventGround.cover(past, MIDDLE.offset(1, 1, 0)));
        helper.assertTrue(EventGround.cover(past, MIDDLE.offset(7, 1, 7)) == EventGround.Cover.ROOF, "Adentro de la casa no tapa");
        helper.assertTrue(EventGround.cover(past, MIDDLE.offset(-22, 1, 8)) == EventGround.Cover.ROOF, "La cabaña de troncos no tapa");
        helper.assertTrue(EventGround.cover(past, stump) == EventGround.Cover.ROOF, "El tronco hueco no tapa");
        ServerPlayer player = witness(helper, past, MIDDLE.offset(1, 1, 0));
        helper.assertTrue(director.start(past, EventKind.STORM, MIDDLE.above()), "No empezó");
        director.advance(server, GiantStorm.HUSH - 5);
        helper.assertTrue(director.now().look() == Look.HUSH && changes(past, before).isEmpty(), "El silencio no es silencio");
        director.advance(server, 900);
        director = reopen(helper, director);
        director.advance(server, 200);
        int branches = past.getEntitiesOfClass(FallingBlockEntity.class, new AABB(MIDDLE).inflate(60.0)).size();
        helper.assertTrue(branches > 0, "No cae ninguna rama");
        director.advance(server, GiantStorm.RAGE);
        helper.assertTrue(director.now() == null, "No terminó");
        EventDirector done = director;
        // Con las ramas ya en el suelo.
        helper.runAfterDelay(160, () -> {
            int scars = 0;
            int charred = 0;
            for (Map.Entry<BlockPos, BlockState> one : before.entrySet()) {
                BlockState now = past.getBlockState(one.getKey());
                if (now == one.getValue() || now.is(one.getValue().getBlock())) {
                    continue;
                }
                helper.assertTrue(!built.contains(one.getKey()), "Le pegó a la casa en " + one.getKey().toShortString());
                helper.assertTrue(one.getValue().is(ModBlocks.CORDAITES_LOG.get()), "Cambió " + one.getValue() + " por " + now);
                scars += now.is(ModBlocks.RESIN_SCAR.get()) ? 1 : 0;
                charred += now.is(ModBlocks.CHARRED_LOG.get()) ? 1 : 0;
            }
            say("tormenta: " + scars + " heridas con resina, " + charred + " troncos quemados, " + branches + " ramas juntas en el aire");
            helper.assertTrue(scars > 3 && charred > scars, "Casi no dejó nada: " + scars);
            helper.assertTrue(past.getEntitiesOfClass(FallingBlockEntity.class, new AABB(MIDDLE).inflate(60.0)).isEmpty(), "Quedaron ramas cayendo");
            helper.assertTrue(FieldNotes.of(player).has(EventKind.STORM.page()) && done.last() == EventKind.STORM, "No se anotó");
            CarboniferoTests.leave(helper, player);
            wipe(past, MIDDLE, 70, 4);
            helper.succeed();
        });
        });
    }

    // ---------- tormenta seca e incendio ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_incendio", timeoutTicks = 7000)
    public static void elFuegoVaConElVientoYTodosCorrenAlAgua(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        EventDirector director = fresh(helper);
        plain(past, MIDDLE, 66, 4);
        lake(past, MIDDLE.offset(34, 0, 0), 9, 3);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-60, 1, -50), MIDDLE.offset(20, 1, 50))) {
            if ((pos.getX() * 7 + pos.getZ() * 3) % 5 != 0) {
                past.setBlock(pos, ModBlocks.DRY_FERN.get().defaultBlockState(), 18);
            }
        }
        // Una casa de madera en pleno camino del fuego.
        Set<BlockPos> built = house(past, MIDDLE.offset(-12, 1, -2), ModBlocks.CORDAITES_PLANKS.get().defaultBlockState(), true);
        ServerPlayer player = witness(helper, past, MIDDLE.above());
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        FuegoTests.rule(past, true);
        Wildfires.get(past).clear();
        helper.assertTrue(director.start(past, EventKind.DRY_STORM, MIDDLE.above()), "No encontró dónde");
        DryStorm storm = (DryStorm) director.now();
        Vec3 wind = storm.wind();
        helper.assertTrue(wind.x > 0.7, "El viento no lleva al agua: " + wind);
        List<PathfinderMob> animals = new ArrayList<>();
        for (EntityType<? extends PathfinderMob> type : List.of(ModEntities.DESMATODON.get(), ModEntities.OPHIACODON.get(), ModEntities.PETROLACOSAURUS.get(), ModEntities.LIMNOSCELIS.get())) {
            PathfinderMob mob = type.create(past);
            mob.moveTo(MIDDLE.getX() - 4.0 + animals.size() * 3, TOP + 1, MIDDLE.getZ() + 9.5);
            past.addFreshEntity(mob);
            animals.add(mob);
        }
        Wildfires.Incident[] fire = new Wildfires.Incident[1];
        int[] attacks = new int[1];
        helper.onEachTick(() -> {
            past.setRainLevel(0.0F);
            if (director.now() == storm) {
                Wildfires.Incident now = Wildfires.get(past).started(storm.origin());
                fire[0] = now == null ? fire[0] : now;
                if (storm.look() == Look.BLAZE) {
                    attacks[0] += (int) animals.stream().filter(mob -> mob.getTarget() != null).count();
                }
            }
        });
        // Un cazador quiere morder en plena huida: no puede.
        helper.runAfterDelay(DryStorm.GLOOM + 60, () -> {
            helper.assertTrue(storm.look() == Look.BLAZE && fire[0] != null, "No prendió");
            animals.get(1).setTarget(animals.get(0));
            helper.assertTrue(animals.get(1).getTarget() == null, "Ataca mientras huye");
        });
        helper.runAfterDelay(DryStorm.GLOOM + 900, () -> {
            for (PathfinderMob mob : animals) {
                double far = Math.sqrt(mob.distanceToSqr(Vec3.atCenterOf(storm.refuge())));
                say("incendio: " + mob.getType().getDescriptionId() + " quedó a " + (int) far + " del agua, " + (mob.isAlive() ? "vivo" : "muerto"));
                helper.assertTrue(mob.isAlive() && far < 18.0, mob.getName().getString() + " no llegó al agua: está a " + far);
            }
            helper.assertTrue(attacks[0] == 0, "Atacaron " + attacks[0] + " veces");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(director.now() == null && helper.getTick() % 20 == 0, "Todavía arde");
            double along = 0.0;
            double against = 0.0;
            int burnt = 0;
            int nodules = 0;
            for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-62, 0, -52), MIDDLE.offset(62, 0, 52))) {
                BlockState state = past.getBlockState(pos);
                nodules += state.is(ModBlocks.FOSSIL_NODULE.get()) ? 1 : 0;
                if (state.is(ModBlocks.ASH.get()) || state.is(ModBlocks.FOSSIL_NODULE.get())) {
                    double on = (pos.getX() - storm.origin().getX()) * wind.x + (pos.getZ() - storm.origin().getZ()) * wind.z;
                    along = Math.max(along, on);
                    against = Math.max(against, -on);
                    burnt++;
                }
            }
            say("incendio: usó " + fire[0].used() + " de " + fire[0].limit + ", avanzó " + (int) along + " a favor y " + (int) against + " en contra, " + burnt + " cenizas y " + nodules + " bochas");
            helper.assertTrue(fire[0].used() <= fire[0].limit && fire[0].limit == 220, "Se pasó del límite");
            helper.assertTrue(along > 12.0 && along > against * 1.8, "No va con el viento: " + along + " contra " + against);
            helper.assertTrue(nodules > 0, "No quedó ningún fósil a la vista");
            helper.assertTrue(built.stream().allMatch(pos -> past.getBlockState(pos).is(ModBlocks.CORDAITES_PLANKS.get())), "Quemó la casa");
            helper.assertTrue(FieldNotes.of(player).has(EventKind.DRY_STORM.page()), "No se anotó");
            FuegoTests.rule(past, false);
            Wildfires.get(past).clear();
            CarboniferoTests.leave(helper, player);
            wipe(past, MIDDLE, 66, 4);
        });
    }

    // ---------- noche de los anfibios ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_anfibios", timeoutTicks = 6000)
    public static void losAnfibiosBajanPonenHuevasYSeVan(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        EventDirector director = fresh(helper);
        MinecraftServer server = past.getServer();
        plain(past, MIDDLE, 60, 4);
        lake(past, MIDDLE, 9, 3);
        ServerPlayer player = witness(helper, past, MIDDLE.offset(-18, 1, 0));
        server.overworld().setDayTime(12000L);
        helper.assertTrue(director.start(past, EventKind.AMPHIBIANS, MIDDLE.offset(-20, 1, 0)), "No encontró la laguna");
        AmphibianNight night = (AmphibianNight) director.now();
        int[] most = new int[1];
        helper.onEachTick(() -> {
            if (director.now() == night && helper.getTick() % 20 == 0) {
                most[0] = Math.max(most[0], past.getEntitiesOfClass(Mob.class, new AABB(MIDDLE).inflate(110.0), mob -> mob.isAlive() && Guests.isGuest(mob)).size());
                helper.assertTrue(most[0] <= AmphibianNight.MOST, "Hay " + most[0]);
            }
        });
        helper.runAfterDelay(AmphibianNight.CHORUS, () -> server.overworld().setDayTime(13500L));
        helper.runAfterDelay(3600, () -> {
            say("anfibios: hasta " + most[0] + " a la vez y " + night.clumps() + " racimos de huevas");
            helper.assertTrue(director.now() == night && most[0] > 15 && night.way() != 0.0, "Bajaron solo " + most[0]);
            List<BlockPos> eggs = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-10, -3, -10), MIDDLE.offset(10, 1, 10))) {
                if (past.getBlockState(pos).is(ModBlocks.AMPHIBIAN_EGGS.get())) {
                    eggs.add(pos.immutable());
                }
            }
            helper.assertTrue(eggs.size() > 2 && eggs.size() <= night.clumps(), "Huevas: " + eggs.size());
            BlockPos one = eggs.getFirst();
            past.getBlockState(one).useWithoutItem(past, player, new BlockHitResult(Vec3.atCenterOf(one), Direction.UP, one, false));
            helper.assertTrue(past.getBlockState(one).is(Blocks.WATER) && player.getInventory().contains(stack -> stack.is(ModItems.AMPHIBIAN_EGGS.get())), "No se juntan: quedó " + past.getBlockState(one));
            server.overworld().setDayTime(23500L);
        });
        // Nadie cerca: se van enseguida.
        helper.runAfterDelay(3650, () -> {
            helper.assertTrue(director.now() == null && FieldNotes.of(player).has(EventKind.AMPHIBIANS.page()), "No terminó al amanecer");
            player.teleportTo(past, MIDDLE.getX() + 0.5, TOP + 70, MIDDLE.getZ() + 0.5, 0.0F, 0.0F);
            player.setNoGravity(true);
        });
        helper.runAfterDelay(3720, () -> {
            int left = past.getEntitiesOfClass(Mob.class, new AABB(MIDDLE).inflate(110.0), Guests::isGuest).size();
            helper.assertTrue(left == 0, "Quedaron " + left);
            CarboniferoTests.leave(helper, player);
            wipe(past, MIDDLE, 60, 4);
            helper.succeed();
        });
    }

    // ---------- último charco ----------

    @GameTest(template = "prueba_vacia", batch = "eventos_charco", timeoutTicks = 7000)
    public static void tomanJuntosHastaQueLlegaElCazador(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        EventDirector director = fresh(helper);
        plain(past, MIDDLE, 66, 4);
        lake(past, MIDDLE, 8, 3);
        ServerPlayer player = witness(helper, past, MIDDLE.offset(-22, 1, 0));
        helper.assertTrue(director.start(past, EventKind.LAST_POOL, MIDDLE.offset(-24, 1, 0)), "No encontró el charco");
        LastPool pool = (LastPool) director.now();
        Vec3 middle = Vec3.atCenterOf(MIDDLE);
        double[] near = new double[1];
        helper.runAfterDelay(LastPool.GATHER + 900, () -> {
            List<Mob> herd = past.getEntitiesOfClass(Mob.class, new AABB(MIDDLE).inflate(110.0), Guests::isGuest);
            long there = herd.stream().filter(mob -> mob.distanceToSqr(middle) < 18.0 * 18.0).count();
            near[0] = herd.stream().mapToDouble(mob -> Math.sqrt(mob.distanceToSqr(middle))).average().orElse(99.0);
            say("charco: " + there + " de " + herd.size() + " en la orilla, a " + (int) near[0] + " de promedio");
            helper.assertTrue(herd.size() > 8 && there >= herd.size() * 0.7, "No se juntaron: " + there + " de " + herd.size());
            helper.assertTrue(herd.stream().noneMatch(mob -> mob.getTarget() != null), "Se pelean");
            helper.assertTrue(!pool.isScattered(), "Se espantaron antes de tiempo");
        });
        int[] ran = {-1};
        boolean[] seen = new boolean[1];
        helper.onEachTick(() -> {
            if (ran[0] < 0 && pool.isScattered()) {
                ran[0] = (int) helper.getTick();
            }
            if (ran[0] < 0 || seen[0] || helper.getTick() < ran[0] + 450) {
                return;
            }
            seen[0] = true;
            List<Mob> herd = past.getEntitiesOfClass(Mob.class, new AABB(MIDDLE).inflate(110.0), Guests::isGuest);
            double far = herd.stream().mapToDouble(mob -> Math.sqrt(mob.distanceToSqr(middle))).average().orElse(0.0);
            say("charco: después del desbande, " + herd.size() + " a " + (int) far + " de promedio");
            helper.assertTrue(far > near[0] + 10.0, "No escaparon: de " + near[0] + " a " + far);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0] && director.now() == null, "Todavía sigue");
            helper.assertTrue(FieldNotes.of(player).has(EventKind.LAST_POOL.page()), "No se anotó");
            CarboniferoTests.leave(helper, player);
            wipe(past, MIDDLE, 66, 4);
        });
    }

    // ---------- el terreno de verdad ----------

    /** Que los seis encuentren lugar en el mundo de verdad. */
    @GameTest(template = "prueba_vacia", batch = "eventos_lugares", timeoutTicks = 3000)
    public static void encuentranLugarEnElMundo(GameTestHelper helper) {
        EventDirector director = fresh(helper);
        Map<EventKind, Integer> found = new EnumMap<>(EventKind.class);
        int spots = 7;
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            for (int i = 0; i < spots; i++) {
                BlockPos spot = new BlockPos(-900 - i * 300, 0, 500 - i % 4 * 420);
                load(past, spot, 88, true);
                BlockPos feet = EventGround.ground(past, spot.getX(), spot.getZ()).above();
                StringBuilder line = new StringBuilder(past.getBiome(feet).getRegisteredName()).append(':');
                for (EventKind kind : EventKind.values()) {
                    if (kind.eras.contains(era)) {
                        long from = System.nanoTime();
                        boolean started = director.start(past, kind, feet);
                        line.append(' ').append(kind.id).append(started ? " si " : " no ").append((System.nanoTime() - from) / 1000000L).append(" ms;");
                        found.merge(kind, started ? 1 : 0, Integer::sum);
                        director.stop(past.getServer());
                    }
                }
                say("lugar " + era.millions + " " + feet.toShortString() + " " + line);
                load(past, spot, 88, false);
            }
        }
        say("lugares: " + found + " de " + spots + " por época");
        for (EventKind kind : EventKind.values()) {
            helper.assertTrue(found.getOrDefault(kind, 0) > 1, "Casi nunca encuentra lugar: " + found);
        }
        helper.succeed();
    }
}
