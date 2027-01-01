package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.entity.Trait;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.block.entity.RiftCellBlockEntity;
import io.github.yol17.finalera.world.Source;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.item.RiftCellItem;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Lookout;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La máquina como nave: la caída, la carga y la mudanza de época en época hasta volver a casa. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class ViajeTests {
    private static TimeMachineBlockEntity machine(GameTestHelper helper, UUID ship) {
        TimeMachineBlockEntity machine = Interior.machine(helper.getLevel().getServer(), ship);
        if (machine == null) {
            helper.fail("La máquina no tiene interior");
        }
        return machine;
    }

    private static ServerLevel inside(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        inside.resetEmptyTime();
        return inside;
    }

    /** Hace correr el viaje entero sin esperar al reloj del juego. */
    private static void run(ServerLevel inside, TimeMachineBlockEntity machine) {
        for (int i = 0; i < 1000 && machine.isCharging(); i++) {
            TimeMachineBlockEntity.serverTick(inside, machine.getBlockPos(), machine.getBlockState(), machine);
        }
        TimeMachineBlockEntity.serverTick(inside, machine.getBlockPos(), machine.getBlockState(), machine);
    }

    /** Entera, apoyada, con la entrada en su lugar y el pasillo libre. */
    static void checkShell(GameTestHelper helper, ServerLevel level, BlockPos core, int shape, String where) {
        Shell.Form form = Shell.form(level.getServer(), shape, false);
        for (int y = 0; y <= 1; y++) {
            BlockPos door = core.offset(form.door()).above(y);
            helper.assertTrue(level.getBlockState(door).is(ModBlocks.SHELL_DOOR.get()), "Falta la puerta en " + where + ": " + level.getBlockState(door));
        }
        form.blocks().forEach((offset, state) -> {
            BlockState found = level.getBlockState(core.offset(offset));
            boolean soil = state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK);
            // El mundo de las pruebas es plano y tiene el fondo ahí nomás.
            helper.assertTrue(soil || core.getY() + offset.getY() < level.getMinBuildHeight() || found.is(state.getBlock()), "La concha está incompleta en " + where + ": " + found + " en " + offset.toShortString());
        });
        for (BlockPos column : form.columns()) {
            BlockPos floor = core.offset(column).below();
            helper.assertTrue(level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP), "El amonite quedó flotando en " + where + ": " + level.getBlockState(floor) + " en " + column.toShortString());
        }
        for (BlockPos step : form.passage()) {
            BlockPos pos = core.offset(step);
            helper.assertTrue(shape == Shell.SMALL && (Math.abs(step.getZ()) > 0 || step.getY() > 1) || level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(), "La puerta quedó tapada en " + where + ": " + level.getBlockState(pos));
        }
    }

    private static void checkShell(GameTestHelper helper, ServerLevel level, BlockPos core, String where) {
        checkShell(helper, level, core, Shell.shapeOf(level.getServer()), where);
    }

    @GameTest(template = "prueba_vacia", batch = "viaje", timeoutTicks = 12000)
    public static void deEpocaEnEpocaHastaCasa(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        for (Era era : Era.values()) {
            PasadoTests.past(helper, era);
        }
        ServerLevel here = PasadoTests.past(helper, Era.PANTANO);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(4000, 80, 4000);
        BlockPos core = TimeMachineBlockEntity.settle(here, RiftTravel.home(here, origin, Era.PANTANO), id, origin);
        ServerLevel inside = inside(helper);
        TimeMachineBlockEntity machine = machine(helper, id);
        checkShell(helper, here, core, "la caída");
        helper.assertTrue(machine.isShip() && machine.isLit() && machine.here() == Era.PANTANO && machine.isAtFrontier(), "La máquina caída no quedó lista");
        helper.assertTrue(core.getY() >= here.getSeaLevel(), "Cayó bajo el agua");
        BlockPos center = machine.getBlockPos();
        Interior.chest(inside, center).setItem(0, new ItemStack(Items.DIAMOND, 7));

        // No sale sin cargar, ni va a otro lado que no sea la parada que sigue.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(machine.start(player, Era.QUEMADO), "Salió vacía");
        for (Supply need : Supply.of(Era.PANTANO)) {
            player.getInventory().add(new ItemStack(need.item(), need.count() + 5));
        }
        helper.assertTrue(machine.load(player) && machine.isSupplied(), "No se cargó");
        helper.assertFalse(machine.start(player, Era.QUEMADO), "Salió sin batería");
        ItemStack cell = ModItems.RIFT_CELL.toStack();
        RiftCellItem.setCharge(cell, 35);
        machine.feed(player, cell);
        helper.assertTrue(machine.energy() == 35 && RiftCellItem.charge(cell) == 0 && machine.cost(Era.QUEMADO) == 20, "La celda no cargó la batería: " + machine.energy());
        for (Supply need : Supply.of(Era.PANTANO)) {
            helper.assertTrue(player.getInventory().countItem(need.item().asItem()) == 5, "Se quedó con de más: " + need);
        }
        helper.assertFalse(machine.start(player, Era.BOSQUE) || machine.start(player, null) || machine.start(player, Era.PANTANO), "Se salteó una parada");
        // Lo que se construye afuera se queda ahí.
        here.setBlockAndUpdate(core.offset(8, 0, 8), Blocks.GOLD_BLOCK.defaultBlockState());
        hop(helper, inside, machine, id, 1, player, () -> {
            helper.assertTrue(here.getBlockState(core.offset(8, 0, 8)).is(Blocks.GOLD_BLOCK), "Se llevó lo de afuera");
            helper.assertTrue(Interior.chest(inside, center).getItem(0).getCount() == 7, "Se perdió lo del cofre");
            helper.assertTrue(machine.isFree() && machine.here() == null && machine.reaches(Era.COSTA) && machine.reaches(Era.PANTANO), "En casa tendría que poder elegir");
            helper.succeed();
        });
        // A mitad de camino vuelve a mirar la primera parada.
        backwards = () -> {
            machine.setEnergy(100);
            helper.assertTrue(machine.reaches(Era.PANTANO) && !machine.isForward(Era.PANTANO), "No deja volver a una época conocida");
            helper.assertTrue(machine.start(helper.makeMockPlayer(GameType.SURVIVAL), Era.PANTANO), "No arranca hacia atrás");
            wait(helper, inside, machine, here, () -> {
                run(inside, machine);
                helper.assertTrue(Fleet.get(here.getServer()).at(id).pos().equals(core), "No volvió al mismo lugar: " + Fleet.get(here.getServer()).at(id));
                helper.assertTrue(here.getBlockState(core.offset(8, 0, 8)).is(Blocks.GOLD_BLOCK), "Al volver rompió lo construido");
                checkShell(helper, here, core, "la vuelta");
                helper.assertFalse(machine.reaches(Era.SALINA) || machine.isAtFrontier(), "Desde atrás no se puede saltear");
                helper.assertTrue(machine.start(helper.makeMockPlayer(GameType.SURVIVAL), Era.CENIZA), "No deja volver a la parada más nueva");
                wait(helper, inside, machine, PasadoTests.past(helper, Era.CENIZA), () -> {
                    run(inside, machine);
                    helper.assertTrue(machine.here() == Era.CENIZA && machine.isAtFrontier(), "No quedó en la parada más nueva");
                    hop(helper, inside, machine, id, 3, helper.makeMockPlayer(GameType.CREATIVE), ending);
                });
            });
        };
    }

    private static Runnable backwards;
    private static Runnable ending;

    /** Un salto a la parada que sigue. */
    private static void hop(GameTestHelper helper, ServerLevel inside, TimeMachineBlockEntity machine, UUID id, int stop, Player player, Runnable done) {
        ending = done;
        Era target = stop < Era.values().length ? Era.values()[stop] : null;
        GlobalPos old = Fleet.get(inside.getServer()).at(id);
        ServerLevel before = inside.getServer().getLevel(old.dimension());
        ServerLevel there = target == null ? inside.getServer().overworld() : PasadoTests.past(helper, target);
        helper.assertTrue(machine.start(player, target), "No arranca hacia " + target);
        wait(helper, inside, machine, there, () -> {
            long start = System.nanoTime();
            helper.assertTrue(machine.isCharging(), "Salió antes de tiempo hacia " + target);
            run(inside, machine);
            GlobalPos now = Fleet.get(inside.getServer()).at(id);
            helper.assertTrue(now.dimension() == there.dimension() && machine.here() == target, "Quedó en " + now + " y no en " + target);
            checkShell(helper, there, now.pos(), String.valueOf(target));
            helper.assertTrue(before.isEmptyBlock(old.pos()) && before.isEmptyBlock(old.pos().offset(3, 0, 0)), "Quedó un amonite en la época vieja");
            helper.assertTrue(target != Era.QUEMADO || machine.energy() == 15, "El primer viaje tenía que gastar 20: queda " + machine.energy());
            helper.assertTrue(machine.loaded(0) == 0, "Quedó cargada en " + target);
            System.out.println("BIOMA aa viaje a " + (target == null ? "casa" : target.millions) + ": " + now.pos().toShortString() + " " + there.getBiome(now.pos()).getRegisteredName()
                    + ", " + (System.nanoTime() - start) / 1000000 + " ms");
            if (target == null) {
                done.run();
            } else if (target == Era.CENIZA) {
                backwards.run();
            } else {
                hop(helper, inside, machine, id, stop + 1, helper.makeMockPlayer(GameType.CREATIVE), done);
            }
        });
    }

    /** El servidor de pruebas corre a toda velocidad y no espera a nadie: el destino se genera acá mismo. */
    private static void wait(GameTestHelper helper, ServerLevel inside, TimeMachineBlockEntity machine, ServerLevel there, Runnable then) {
        BlockPos near = machine.arrival();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                there.getChunk((near.getX() >> 4) + x, (near.getZ() >> 4) + z);
            }
        }
        machine.keepLoading(inside);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(machine.isReady(inside), "El destino no quedó cargado");
            then.run();
        });
    }

    /** Todas las salas en su tamaño más grande, y desde el corazón no se cae nadie al vacío. */
    @GameTest(template = "prueba_vacia", batch = "interior", timeoutTicks = 4000)
    public static void lasSalasCrecenYNoTienenAgujeros(GameTestHelper helper) {
        ServerLevel inside = inside(helper);
        BlockPos center = Interior.center(500);
        Interior.build(inside, center);
        int alone = flood(helper, inside, center, "recién hecha");
        for (Room room : Room.values()) {
            if (!room.isOpen()) {
                continue;
            }
            BlockPos pos = Interior.console(center, room);
            helper.assertTrue(inside.getBlockEntity(pos) instanceof RoomConsoleBlockEntity, "Falta la consola de " + room);
            helper.assertTrue(java.util.Arrays.stream(Direction.values()).anyMatch(side -> inside.isEmptyBlock(pos.relative(side))), "La consola de " + room + " no se alcanza");
        }
        RoomConsoleBlockEntity shop = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, Room.WORKSHOP));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(shop.load(player), "Creció sin materiales");
        for (Supply need : shop.needs()) {
            player.getInventory().add(new ItemStack(need.item(), need.count()));
        }
        helper.assertTrue(shop.load(player) && shop.stage() == 1 && shop.isGrowing(), "No creció con todos los materiales");
        for (int stage = 1; stage <= 3; stage++) {
            for (Room room : Room.values()) {
                if (stage > room.levels() || !room.isOpen()) {
                    continue;
                }
                RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
                if (console.stage() < stage) {
                    console.grow();
                }
                for (int i = 0; i < 400 && console.isGrowing(); i++) {
                    RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
                }
                helper.assertFalse(console.isGrowing(), "No terminó de crecer " + room);
            }
            int size = flood(helper, inside, center, "nivel " + stage);
            helper.assertTrue(size > alone, "Las salas quedaron tapiadas");
            for (Room room : Room.values()) {
                if (stage <= room.levels() && room.isOpen()) {
                    // En el medio del taller está el horno.
                    double t = room.start + (room == Room.WORKSHOP ? 3 : room.radius(stage));
                    BlockPos middle = center.offset((int) Math.round(room.dx * t), 2, (int) Math.round(room.dz * t));
                    helper.assertTrue(reached.contains(middle), "No se llega al medio de " + room + " en el nivel " + stage);
                }
            }
            System.out.println("BIOMA ab interior nivel " + stage + ": " + size + " bloques de aire");
            // Lo que ya estaba adentro no se pierde al agrandar.
            BlockPos gold = center.offset(-2, 0, 30);
            if (stage == 1) {
                inside.setBlockAndUpdate(gold, Blocks.GOLD_BLOCK.defaultBlockState());
            } else {
                helper.assertTrue(inside.getBlockState(gold).is(Blocks.GOLD_BLOCK), "Al crecer borró lo que había");
            }
        }
        helper.succeed();
    }

    static java.util.Set<BlockPos> reached;

    /** Todo lo que se puede recorrer volando desde el núcleo. Si se escapa, hay un agujero. */
    static int flood(GameTestHelper helper, ServerLevel level, BlockPos center, String when) {
        reached = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> edge = new java.util.ArrayDeque<>(List.of(center.offset(3, 1, 0)));
        reached.add(edge.peek());
        while (!edge.isEmpty()) {
            BlockPos pos = edge.poll();
            helper.assertTrue(pos.getY() >= center.getY() - 4 && pos.getY() < center.getY() + 40 && pos.getX() <= center.getX() + Interior.FRONT && reached.size() < 200000,
                    "Hay un agujero (" + when + ") cerca de " + pos.subtract(center).toShortString());
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                BlockState state = level.getBlockState(next);
                if (!state.is(ModBlocks.SHELL_DOOR.get()) && !state.isCollisionShapeFullBlock(level, next) && reached.add(next)) {
                    edge.add(next);
                }
            }
        }
        return reached.size();
    }

    /** Lo que se ve por la ventana es lo que hay afuera, animales incluidos. */
    @GameTest(template = "prueba_vacia", batch = "ventana", timeoutTicks = 4000)
    public static void laVentanaMuestraLoDeAfuera(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(-9000, 80, 3000);
        BlockPos core = TimeMachineBlockEntity.settle(past, RiftTravel.home(past, origin, Era.PANTANO), id, origin);
        ServerLevel inside = inside(helper);
        TimeMachineBlockEntity machine = machine(helper, id);
        BlockPos center = machine.getBlockPos();
        for (int x = -1; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                past.getChunk((core.getX() >> 4) + x, (core.getZ() >> 4) + z);
            }
        }
        past.setBlockAndUpdate(core.offset(12, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        Dinosaur visitor = ModEntities.CARNOTAURUS.get().create(past);
        visitor.moveTo(core.getX() + 15.5, core.getY() + 1.0, core.getZ() + 0.5);
        visitor.setNoAi(true);
        visitor.setInvulnerable(true);
        past.addFreshEntity(visitor);
        Lookout.keep(past, core);
        helper.runAfterDelay(20, () -> {
            long start = System.nanoTime();
            for (int i = 0; i < 200 && !machine.lookout().isFull(); i++) {
                machine.lookout().tick(inside, center, past, core);
            }
            helper.assertTrue(machine.lookout().isFull(), "La vista no se terminó de armar");
            long spent = (System.nanoTime() - start) / 1000000L;
            BlockPos shift = center.offset(Interior.FRONT + 1 - 5, 0, 0).subtract(core);
            helper.assertTrue(inside.getBlockState(core.offset(12, 0, 0).offset(shift)).is(Blocks.GOLD_BLOCK), "No se ve el bloque de oro");
            int same = 0;
            int inView = 0;
            for (int x = 10; x < 60; x += 3) {
                for (int z = -50; z <= 50; z += 5) {
                    BlockPos ground = Landing.ground(past, core.getX() + x, core.getZ() + z);
                    // La vista copia de 16 bloques abajo a 40 arriba de la máquina.
                    if (ground.getY() <= core.getY() - 16 || ground.getY() >= core.getY() + 40) {
                        continue;
                    }
                    inView++;
                    same += inside.getBlockState(ground.offset(shift)) == past.getBlockState(ground) ? 1 : 0;
                }
            }
            helper.assertTrue(inView > 80 && same > inView * 0.92, "La vista no se parece al terreno: " + same + " de " + inView);
            machine.lookout().tick(inside, center, past, core);
            List<Dinosaur> mirrors = inside.getEntitiesOfClass(Dinosaur.class, new AABB(core.offset(15, 1, 0).offset(shift)).inflate(4.0));
            helper.assertTrue(mirrors.size() == 1 && mirrors.getFirst().isNoAi(), "No se ve al Carnotaurus: " + mirrors);
            helper.assertTrue(inside.getBiome(center).is(past.getBiome(core).unwrapKey().orElseThrow()), "El aire no es el de afuera");
            machine.lookout().dissolve();
            for (int i = 0; i < 60; i++) {
                machine.lookout().tick(inside, center, past, core);
            }
            helper.assertTrue(inside.isEmptyBlock(core.offset(12, 0, 0).offset(shift)) && mirrors.getFirst().isRemoved(), "La vista no se deshizo");
            // Con los chunks ya cargados, como en una partida.
            machine.lookout().show();
            long again = System.nanoTime();
            int ticks = 0;
            long worst = 0L;
            for (; ticks < 200 && !machine.lookout().isFull(); ticks++) {
                long one = System.nanoTime();
                machine.lookout().tick(inside, center, past, core);
                worst = Math.max(worst, System.nanoTime() - one);
            }
            long idle = System.nanoTime();
            for (int i = 0; i < 20; i++) {
                machine.lookout().tick(inside, center, past, core);
            }
            System.out.println("BIOMA ac ventana: " + same + "/357, primera vez " + spent + " ms; después " + (idle - again) / 1000000L + " ms en " + ticks + " ticks, el peor "
                    + worst / 1000000L + " ms; mirando, " + (System.nanoTime() - idle) / 20000L + " us por tick");
            visitor.discard();
            helper.succeed();
        });
    }

    /** Una partida de una versión anterior, con la casita afuera. */
    @GameTest(template = "prueba_vacia", batch = "mudanza", timeoutTicks = 4000)
    public static void laMaquinaViejaSeMuda(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        UUID id = UUID.randomUUID();
        BlockPos core = RiftTravel.home(past, new BlockPos(5000, 80, -5000), Era.QUEMADO);
        core = Landing.find(past, core, 6, id);
        Landing.clear(past, new io.github.yol17.finalera.ship.Bubble(core, 6));
        past.setBlockAndUpdate(core, ModBlocks.TIME_MACHINE.get().defaultBlockState().setValue(io.github.yol17.finalera.block.TimeMachineBlock.LIT, true));
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putUUID("Ship", id);
        tag.putLong("Origin", new BlockPos(1, 70, 2).asLong());
        tag.putIntArray("Loaded", new int[] {5, 9});
        tag.putInt("Half", 5);
        TimeMachineBlockEntity old = (TimeMachineBlockEntity) past.getBlockEntity(core);
        old.loadWithComponents(tag, past.registryAccess());
        past.setBlockAndUpdate(core.offset(-2, 0, 1), Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity) past.getBlockEntity(core.offset(-2, 0, 1))).setItem(3, new ItemStack(Items.DIAMOND, 9));
        past.setBlockAndUpdate(core.offset(5, 0, 5), Blocks.GOLD_BLOCK.defaultBlockState());
        Fleet.get(past.getServer()).moved(id, past.dimension(), core);
        TimeMachineBlockEntity.serverTick(past, core, past.getBlockState(core), old);
        TimeMachineBlockEntity machine = machine(helper, id);
        checkShell(helper, past, core, Shell.SMALL, "la mudanza");
        helper.assertTrue(machine.here() == Era.QUEMADO && machine.isAtFrontier() && machine.loaded(0) == 5 && machine.loaded(1) == 9 && machine.origin().equals(new BlockPos(1, 70, 2)), "Se perdió el progreso");
        helper.assertTrue(past.getBlockState(core.offset(5, 0, 5)).is(Blocks.GOLD_BLOCK), "Se perdió lo construido afuera");
        ServerLevel inside = inside(helper);
        long diamonds = BlockPos.betweenClosedStream(machine.getBlockPos().offset(-9, 0, -9), machine.getBlockPos().offset(9, 2, 9)).map(inside::getBlockEntity)
                .filter(net.minecraft.world.Container.class::isInstance).mapToInt(box -> ((net.minecraft.world.Container) box).countItem(Items.DIAMOND)).sum();
        helper.assertTrue(diamonds == 9, "Se perdieron cosas del cofre: " + diamonds);
        helper.succeed();
    }

    /** Hornos y cofres mejorados. */
    @GameTest(template = "prueba_vacia", batch = "muebles", timeoutTicks = 600)
    public static void hornosYCofresMejorados(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos peat = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos volcanic = helper.absolutePos(new BlockPos(3, 2, 1));
        BlockPos oven = helper.absolutePos(new BlockPos(1, 2, 3));
        BlockPos chest = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(peat, ModBlocks.PEAT_FURNACE.get().defaultBlockState());
        level.setBlockAndUpdate(volcanic, ModBlocks.VOLCANIC_FURNACE.get().defaultBlockState());
        level.setBlockAndUpdate(oven, ModBlocks.HOT_STONE_OVEN.get().defaultBlockState());
        level.setBlockAndUpdate(chest, ModBlocks.SEQUOIA_CHEST.get().defaultBlockState());
        var first = (net.minecraft.world.Container) level.getBlockEntity(peat);
        var second = (net.minecraft.world.Container) level.getBlockEntity(volcanic);
        var third = (net.minecraft.world.Container) level.getBlockEntity(oven);
        var box = (net.minecraft.world.Container) level.getBlockEntity(chest);
        helper.assertTrue(box.getContainerSize() == 108, "El cofre no es grande");
        first.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        first.setItem(1, new ItemStack(Items.COAL, 1));
        second.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        for (int i = 0; i < 6; i++) {
            third.setItem(i, new ItemStack(Items.RAW_IRON, 2));
        }
        net.minecraft.world.level.block.Block.popResource(level, chest.above(), new ItemStack(Items.EMERALD, 5));
        helper.runAfterDelay(230, () -> {
            helper.assertTrue(first.getItem(2).getCount() == 2, "El horno de turba no cocina el doble de rápido: " + first.getItem(2));
            helper.assertTrue(second.getItem(2).getCount() == 2, "El horno volcánico no anda sin combustible: " + second.getItem(2));
            helper.assertTrue(third.countItem(Items.IRON_INGOT) == 12, "El horno de piedras no cocina las seis bocas: " + third.countItem(Items.IRON_INGOT));
            helper.assertTrue(box.countItem(Items.EMERALD) == 5, "El cofre no juntó lo del piso");
            helper.succeed();
        });
    }

    /** Cada época tiene su fuente, se puede llegar y llena la celda hasta donde le toca. */
    @GameTest(template = "prueba_vacia", batch = "fuentes", timeoutTicks = 12000)
    public static void cadaEpocaTieneSuFuente(GameTestHelper helper) {
        StringBuilder report = new StringBuilder();
        for (Era era : Era.values()) {
            ServerLevel past = PasadoTests.past(helper, era);
            BlockPos ship = RiftTravel.home(past, new BlockPos(-6000, 80, 6000), era);
            Sources sources = Sources.get(past.getServer());
            if (!sources.ensure(past, era, ship)) {
                BlockPos spot = sources.planned(era);
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        past.getChunk((spot.getX() >> 4) + x, (spot.getZ() >> 4) + z);
                    }
                }
                helper.assertTrue(sources.ensure(past, era, ship), "No se armó la fuente de " + era);
            }
            BlockPos focus = sources.near(era, ship, 600);
            Source source = Source.of(era);
            helper.assertTrue(focus != null && Math.hypot(focus.getX() - ship.getX(), focus.getZ() - ship.getZ()) > 60.0, "La fuente quedó mal ubicada en " + era);
            // Un lugar cualquiera donde apoyarla, al aire libre.
            BlockPos place = null;
            for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-8, -9, -8), focus.offset(8, 5, 8))) {
                if (past.isEmptyBlock(pos) && past.canSeeSky(pos) && past.getBlockState(pos.below()).isFaceSturdy(past, pos.below(), Direction.UP) && Sources.at(past, pos) == source) {
                    place = pos.immutable();
                }
            }
            helper.assertTrue(place != null, "No hay dónde apoyar la celda en " + era);
            past.setBlockAndUpdate(place, ModBlocks.RIFT_CELL.get().defaultBlockState());
            RiftCellBlockEntity cell = (RiftCellBlockEntity) past.getBlockEntity(place);
            for (int i = 0; i < 20 * 70; i++) {
                RiftCellBlockEntity.serverTick(past, place, past.getBlockState(place), cell);
            }
            helper.assertTrue(source == Source.STORM ? cell.charge() == 0 : cell.charge() == source.limit, "La celda se cargó mal en " + era + ": " + cell.charge());
            for (int i = 0; i < 40 && source == Source.STORM; i++) {
                Sources.strike(past, focus);
            }
            helper.assertTrue(cell.charge() == source.limit, "Los rayos no cargan en " + era + ": " + cell.charge());
            var drops = net.minecraft.world.level.block.Block.getDrops(past.getBlockState(place), past, place, cell);
            helper.assertTrue(drops.size() == 1 && RiftCellItem.charge(drops.getFirst()) == source.limit, "La celda pierde la carga al levantarla: " + drops);
            past.removeBlock(place, false);
            report.append(era.millions).append(' ').append(source.id).append(" a ").append((int) Math.hypot(focus.getX() - ship.getX(), focus.getZ() - ship.getZ())).append("; ");
        }
        System.out.println("BIOMA ad fuentes: " + report);
        helper.succeed();
    }

    /** El que se queda sin núcleo adentro tiene que poder salir, y el núcleo no se rompe ni en creativo. */
    @GameTest(template = "prueba_vacia", batch = "rescate", timeoutTicks = 4000)
    public static void laMaquinaRotaSeRearma(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.CENIZA);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(7000, 80, 7000);
        BlockPos core = TimeMachineBlockEntity.settle(past, RiftTravel.home(past, origin, Era.CENIZA), id, origin);
        ServerLevel inside = inside(helper);
        BlockPos center = machine(helper, id).getBlockPos();
        Player vandal = helper.makeMockPlayer(GameType.CREATIVE);
        for (BlockPos pos : List.of(center, center.offset(0, -1, 0), Interior.console(center, Room.CORRAL))) {
            var hit = new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(inside, pos, inside.getBlockState(pos), vandal);
            Interior.onBreak(hit);
            helper.assertTrue(hit.isCanceled(), "En creativo se puede romper " + inside.getBlockState(pos));
        }
        // Una partida donde ya la rompieron y pusieron otra.
        inside.removeBlock(center, false);
        inside.setBlockAndUpdate(center, ModBlocks.TIME_MACHINE.get().defaultBlockState());
        helper.assertTrue(Interior.machine(past.getServer(), id) == null, "La prueba no rompió la máquina");
        TimeMachineBlockEntity again = Interior.ready(past.getServer(), id);
        helper.assertTrue(again != null && again.isLit() && again.here() == Era.CENIZA && again.isAtFrontier() && again.reaches(Era.PANTANO), "La máquina no se rearmó bien");
        helper.assertTrue(Fleet.get(past.getServer()).at(id).pos().equals(core), "Se perdió el amonite de afuera");
        helper.succeed();
    }

    /** Las recompensas de cada sala: forja, genes, extracción e incubación más rápidas y viajes más baratos. */
    @GameTest(template = "prueba_vacia", batch = "recompensas", timeoutTicks = 4000)
    public static void mejorarLasSalasSirve(GameTestHelper helper) {
        ServerLevel inside = inside(helper);
        BlockPos center = Interior.center(700);
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(UUID.randomUUID(), Era.CENIZA, 2, false, BlockPos.ZERO, BlockPos.ZERO);
        int before = machine.cost(Era.SALINA);
        BlockPos forge = Interior.at(center, Room.WORKSHOP, 0.0, 0.0).offset(3, 0, -4);
        helper.assertTrue(Interior.stage(inside, forge, Room.WORKSHOP) == 0, "El taller anda sin construirlo");
        for (Room room : List.of(Room.WORKSHOP, Room.LABORATORY, Room.GALLERY)) {
            RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
            for (int stage = 1; stage <= room.open(); stage++) {
                console.grow();
                for (int i = 0; i < 400 && console.isGrowing(); i++) {
                    RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
                }
            }
        }
        helper.assertTrue(inside.getBlockState(forge).is(ModBlocks.RIFT_FORGE.get()) && Interior.stage(inside, forge, Room.WORKSHOP) == 3, "Falta la forja: " + inside.getBlockState(forge));
        helper.assertTrue(Interior.stage(inside, forge, Room.LABORATORY) == 0, "La forja cree que está en el laboratorio");
        helper.assertTrue(Interior.upgrades(inside, center) == 8, "Mal contadas las mejoras: " + Interior.upgrades(inside, center));
        // Las salas hechas antes de que hubiera forja se ponen al día solas.
        BlockPos stone = center.offset((int) Math.round(Room.WORKSHOP.dx * 29 + Room.WORKSHOP.dz * 5), 0, (int) Math.round(Room.WORKSHOP.dz * 29 - Room.WORKSHOP.dx * 5));
        for (Room room : List.of(Room.WORKSHOP, Room.LABORATORY)) {
            Interior.undress(inside, center, room, 3);
            RoomConsoleBlockEntity console = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
            BlockPos.betweenClosedStream(center.offset(-45, 0, 0), center.offset(9, 0, 45)).filter(pos -> inside.getBlockState(pos).is(room == Room.WORKSHOP ? ModBlocks.RIFT_FORGE.get() : ModBlocks.GENE_TABLE.get()))
                    .map(BlockPos::immutable).toList().forEach(pos -> inside.removeBlock(pos, false));
            inside.setBlockAndUpdate(stone, Blocks.GRINDSTONE.defaultBlockState());
            net.minecraft.nbt.CompoundTag tag = console.saveWithoutMetadata(inside.registryAccess());
            tag.remove("Dressed");
            console.loadWithComponents(tag, inside.registryAccess());
            RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
        }
        helper.assertTrue(around(inside, center, ModBlocks.RIFT_FORGE.get()) == 1 && around(inside, center, ModBlocks.COPPER_PIPE.get()) > 5, "El taller viejo no se puso al día");
        long tables = around(inside, center, ModBlocks.GENE_TABLE.get());
        long jars = around(inside, center, ModBlocks.SPECIMEN_JAR.get());
        long nests = around(inside, center, ModBlocks.INCUBATOR.get());
        helper.assertTrue(tables == 1 && jars >= 5 && nests == 2, "Mesas " + tables + ", frascos " + jars + ", nidos " + nests);
        BlockPos nest = BlockPos.betweenClosedStream(center.offset(-45, 0, 0), center.offset(0, 0, 45)).filter(pos -> inside.getBlockState(pos).is(ModBlocks.INCUBATOR.get())).findFirst().orElseThrow().immutable();
        helper.assertTrue(Interior.nursery(inside, nest) == 3 && io.github.yol17.finalera.block.entity.IncubatorBlockEntity.isWarm(inside, nest), "El nido no está caliente o no sabe dónde está");

        // Forjar cobra y entrega; un gen se agrega una sola vez.
        Player smith = helper.makeMockPlayer(GameType.SURVIVAL);
        Craft hook = Craft.all().stream().filter(craft -> craft.item() == ModItems.HOOK).findFirst().orElseThrow();
        helper.assertFalse(hook.perform(smith), "Forjó sin materiales");
        hook.needs().forEach(need -> smith.getInventory().add(new ItemStack(need.item(), need.count())));
        helper.assertTrue(hook.perform(smith) && smith.getInventory().countItem(ModItems.HOOK.get()) == 1 && smith.getInventory().countItem(ModItems.CHITIN.get()) == 0, "La forja no cobró o no entregó");
        Craft giant = Craft.all().stream().filter(craft -> craft.trait() == Trait.GIANT).findFirst().orElseThrow();
        giant.needs().forEach(need -> smith.getInventory().add(new ItemStack(need.item(), need.count() * 2)));
        helper.assertFalse(giant.perform(smith), "Agregó un gen sin huevo");
        smith.getInventory().add(ModItems.egg(Species.CARNOTAURUS, 100));
        helper.assertTrue(giant.perform(smith), "No agregó el gen");
        helper.assertFalse(giant.perform(smith), "Agregó dos genes al mismo huevo");
        ItemStack egg = smith.getInventory().items.stream().filter(io.github.yol17.finalera.item.GeneticItem::isEgg).findFirst().orElseThrow();
        var hatchery = (io.github.yol17.finalera.block.entity.IncubatorBlockEntity) inside.getBlockEntity(nest);
        helper.assertTrue(hatchery.insert(egg), "El nido no aceptó el huevo");
        int ticks = 0;
        for (; ticks < 100000 && inside.getBlockState(nest).getValue(io.github.yol17.finalera.block.IncubatorBlock.EGG); ticks++) {
            io.github.yol17.finalera.block.entity.IncubatorBlockEntity.serverTick(inside, nest, inside.getBlockState(nest), hatchery);
        }
        List<Dinosaur> babies = inside.getEntitiesOfClass(Dinosaur.class, new AABB(nest).inflate(4.0));
        helper.assertTrue(!babies.isEmpty() && babies.stream().allMatch(baby -> baby.getTrait() == Trait.GIANT && baby.getMaxHealth() > 71.0F && baby.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.SCALE) > 1.2),
                "El gen no llegó a la cría: " + babies);
        System.out.println("BIOMA ae sala completa: nace en " + ticks + " ticks, " + babies.size() + " cría(s); viaje de " + before + " a " + (before - 8));
        babies.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    private static long around(ServerLevel level, BlockPos center, net.minecraft.world.level.block.Block block) {
        return BlockPos.betweenClosedStream(center.offset(-45, 0, -45), center.offset(9, 3, 45)).filter(pos -> pos.distSqr(center) > 17 * 17 && level.getBlockState(pos).is(block)).count();
    }

    /** Con el juego completo puesto, cada armadura cumple lo que promete. */
    @GameTest(template = "prueba_vacia", batch = "armaduras", timeoutTicks = 200)
    public static void lasArmadurasProtegen(GameTestHelper helper) {
        var dummy = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        var sources = helper.getLevel().damageSources();
        // En el cerro, el que va sin quitina la pasa mal; con el juego completo, ni lo buscan.
        BlockPos hill = dummy.blockPosition().offset(12, 3, 0);
        helper.assertTrue(Sources.isUnsafe(hill, dummy) && !Sources.isUnsafe(hill.offset(20, 0, 0), dummy), "El cerro no reconoce al desprotegido");
        Sources.punish(helper.getLevel(), hill, dummy);
        helper.assertTrue(dummy.getHealth() < dummy.getMaxHealth() * 0.5F && dummy.getDeltaMovement().x < -1.0, "El rayo no lastima ni empuja para afuera: " + dummy.getHealth());
        dummy.setDeltaMovement(Vec3.ZERO);
        dummy.setHealth(dummy.getMaxHealth());
        dummy.invulnerableTime = 0;
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ModItems.CHITIN_HELMET.toStack());
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, ModItems.CHITIN_LEGGINGS.toStack());
        helper.assertTrue(dummy.hurt(sources.lightningBolt(), 4.0F) && dummy.getHealth() < dummy.getMaxHealth(), "Con tres piezas ya protege del rayo");
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, ModItems.CHITIN_BOOTS.toStack());
        helper.assertFalse(Sources.isUnsafe(hill, dummy), "Con la quitina completa los rayos lo siguen buscando");
        dummy.setHealth(dummy.getMaxHealth());
        dummy.invulnerableTime = 0;
        dummy.hurt(sources.lightningBolt(), 10.0F);
        helper.assertTrue(dummy.getHealth() == dummy.getMaxHealth(), "El rayo lastima con quitina completa");
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ModItems.VOLCANIC_HELMET.toStack());
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ModItems.VOLCANIC_CHESTPLATE.toStack());
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, ModItems.VOLCANIC_LEGGINGS.toStack());
        dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, ModItems.VOLCANIC_BOOTS.toStack());
        dummy.invulnerableTime = 0;
        dummy.hurt(sources.onFire(), 10.0F);
        helper.assertTrue(dummy.getHealth() == dummy.getMaxHealth(), "El fuego lastima con la volcánica completa");
        dummy.discard();
        helper.succeed();
    }

    /** El que muere durante el viaje revive adentro de la máquina, no en el presente. */
    @GameTest(template = "prueba_vacia", batch = "viaje_muerte", timeoutTicks = 4000)
    public static void seReviveEnLaMaquina(GameTestHelper helper) {
        PasadoTests.world(helper, Interior.LEVEL);
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        UUID id = UUID.randomUUID();
        BlockPos origin = new BlockPos(-4000, 80, 0);
        BlockPos core = TimeMachineBlockEntity.settle(past, RiftTravel.home(past, origin, Era.PANTANO), id, origin);
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        PlayerRespawnPositionEvent before = respawn(helper, player);
        helper.assertTrue(before.getDimensionTransition().newLevel() == helper.getLevel(), "El que nunca viajó revive en casa");
        Fleet.get(past.getServer()).board(player.getUUID(), id);
        PlayerRespawnPositionEvent after = respawn(helper, player);
        BlockPos center = machine(helper, id).getBlockPos();
        helper.assertTrue(after.getDimensionTransition().newLevel() == inside(helper), "No revive adentro de la máquina");
        helper.assertTrue(after.getDimensionTransition().pos().distanceTo(center.getCenter()) < 9.0, "Revive lejos: " + after.getDimensionTransition().pos());
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(inside(helper).getBlockState(center).getDestroyProgress(owner, inside(helper), center) == 0.0F, "La máquina se puede romper");
        BlockPos part = core.offset(Shell.form(past.getServer(), Shell.shapeOf(past.getServer()), false).blocks().keySet().stream().max(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow());
        var hit = new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(past, part, past.getBlockState(part), owner);
        Shell.onBreak(hit);
        helper.assertTrue(hit.isCanceled(), "El amonite se puede romper");
        helper.succeed();
    }

    /** En el pantano casi siempre hay tormenta, y dormir ahí adelanta la hora de todos. */
    @GameTest(template = "prueba_vacia", batch = "clima", timeoutTicks = 2000)
    public static void tormentasYSuenioEnElCarbonifero(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        EraWeather.install(past);
        int rain = 0;
        int storm = 0;
        for (int time = 0; time < EraWeather.CYCLE; time += 10) {
            rain += EraWeather.rains(Era.PANTANO, time) ? 1 : 0;
            storm += EraWeather.storms(Era.PANTANO, time) ? 1 : 0;
            helper.assertTrue(EraWeather.rains(Era.PANTANO, time) || !EraWeather.storms(Era.PANTANO, time), "Tormenta sin lluvia");
        }
        int all = EraWeather.CYCLE / 10;
        helper.assertTrue(rain > all * 0.75 && rain < all && storm > all * 0.5, "Lluvia " + rain + " y tormenta " + storm + " de " + all);
        helper.assertTrue(past.getLevelData().isRaining() == EraWeather.rains(Era.PANTANO, past.getGameTime()), "El clima no quedó puesto");
        helper.assertFalse(helper.getLevel().getServer().overworld().getLevelData() instanceof EraWeather, "Llueve en el presente");
        ServerLevel present = past.getServer().overworld();
        long hour = present.getDayTime();
        EraWeather.onWake(new net.neoforged.neoforge.event.level.SleepFinishedTimeEvent(past, 48000L, hour));
        helper.assertTrue(present.getDayTime() == 48000L && past.getDayTime() == 48000L, "Al dormir no se hizo de día: " + past.getDayTime());
        present.setDayTime(hour);
        helper.succeed();
    }

    private static PlayerRespawnPositionEvent respawn(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player) {
        PlayerRespawnPositionEvent event = new PlayerRespawnPositionEvent(player,
                new DimensionTransition(helper.getLevel(), Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F, DimensionTransition.DO_NOTHING), false);
        RiftTravel.onRespawn(event);
        return event;
    }
}
