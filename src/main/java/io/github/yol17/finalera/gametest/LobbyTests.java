package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.CabinChestBlockEntity;
import io.github.yol17.finalera.block.entity.CellDockBlockEntity;
import io.github.yol17.finalera.item.RiftCellItem;
import io.github.yol17.finalera.ship.Cabin;
import net.minecraft.nbt.CompoundTag;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.ship.CoreRifts;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Lobby;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanRifts;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El lobby: se sube caminando, el puente maneja el viaje y un interior de antes se pasa sin perder nada. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class LobbyTests {
    /** Hasta qué altura llega lo que se pisa en ese bloque, o menos uno si no se puede estar ahí. */
    private static double floor(ServerLevel level, BlockPos pos) {
        for (int up = 0; up <= 1; up++) {
            VoxelShape here = level.getBlockState(pos.above(up)).getCollisionShape(level, pos.above(up));
            if (!here.isEmpty() && (up == 1 || here.max(Direction.Axis.Y) > 0.6)) {
                return -1.0;
            }
        }
        VoxelShape here = level.getBlockState(pos).getCollisionShape(level, pos);
        if (!here.isEmpty()) {
            return level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty() ? pos.getY() + here.max(Direction.Axis.Y) : -1.0;
        }
        VoxelShape below = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
        return !below.isEmpty() && below.max(Direction.Axis.Y) > 0.95 ? pos.getY() : -1.0;
    }

    /** Todo lo que se alcanza caminando desde la puerta, sin saltar. */
    static Set<BlockPos> walk(ServerLevel level, BlockPos center) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> edge = new ArrayDeque<>(List.of(center.offset(6, 0, 0)));
        seen.add(edge.peek());
        while (!edge.isEmpty() && seen.size() < 20000) {
            BlockPos pos = edge.poll();
            double from = floor(level, pos);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos next = pos.relative(side).above(dy);
                    double to = floor(level, next);
                    if (to >= 0.0 && to - from <= 0.6 && to - from >= -1.1 && seen.add(next)) {
                        edge.add(next);
                    }
                }
            }
        }
        return seen;
    }

    static boolean stands(Set<BlockPos> walked, BlockPos pos) {
        return walked.stream().anyMatch(any -> any.distManhattan(pos) <= 1);
    }

    @GameTest(template = "prueba_vacia", batch = "lobby", timeoutTicks = 2000)
    public static void seSubeCaminandoATodosLados(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(510);
        Interior.build(inside, center);
        Interior.dressHeart(inside, center);
        Set<BlockPos> walked = walk(inside, center);
        helper.assertTrue(stands(walked, center.offset(-6, Lobby.FIRST, 0)), "No se llega al puente");
        helper.assertTrue(stands(walked, center.offset(0, Lobby.FIRST, 13)) && stands(walked, center.offset(0, Lobby.FIRST, -13)), "No se recorre el primer balcón");
        helper.assertTrue(stands(walked, center.offset(0, Lobby.SECOND, 12)) && stands(walked, center.offset(-13, Lobby.SECOND, 0)) && stands(walked, center.offset(0, Lobby.SECOND, -12)), "No se recorre el segundo balcón");
        for (Room room : Room.values()) {
            if (!room.isOpen()) {
                continue;
            }
            BlockPos door = center.offset((int) Math.round(room.dx * 14.5), 0, (int) Math.round(room.dz * 14.5));
            helper.assertTrue(stands(walked, door), "No se llega a la puerta de " + room);
            BlockPos console = Interior.console(center, room);
            helper.assertTrue(walked.stream().anyMatch(pos -> pos.distSqr(console) < 9), "No se llega a la consola de " + room);
        }
        helper.assertTrue(stands(walked, center.offset(5, 0, -19)), "No se entra al camarote");
        // Desde el puente se ve la ventana: nada tapa entre los ojos y el vidrio.
        for (int x = -3; x < Interior.FRONT; x++) {
            for (int z = -3; z <= 3; z++) {
                helper.assertTrue(inside.isEmptyBlock(center.offset(x, Lobby.FIRST + 1, z)), "Algo tapa la vista desde el puente en " + x + ", " + z);
            }
        }
        helper.succeed();
    }

    /** Dial, luces, palanca y grietas. */
    @GameTest(template = "prueba_vacia", batch = "lobby", timeoutTicks = 2000)
    public static void elPuenteManejaElViaje(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            PasadoTests.past(helper, era);
        }
        BlockPos center = Interior.center(511);
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(UUID.randomUUID(), Era.PANTANO, 0, false, BlockPos.ZERO, new BlockPos(0, 80, 0));
        Player pilot = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(machine.chosen() == Era.QUEMADO.millions, "El dial no marca la parada que sigue: " + machine.chosen());
        helper.assertFalse(machine.pull(pilot), "Salió sin materiales ni carga");
        for (Supply need : Supply.of(Era.PANTANO)) {
            pilot.getInventory().add(new ItemStack(need.item(), need.count()));
        }
        machine.load(pilot);
        helper.assertFalse(machine.pull(pilot), "Salió sin carga");
        // Dos celdas enchufadas: carga hasta el tope, lo que sobra queda guardado y se devuelve primero la vacía.
        CellDockBlockEntity dock = (CellDockBlockEntity) inside.getBlockEntity(Lobby.dock(center));
        for (int charge : new int[] {75, 60, 0}) {
            ItemStack cell = io.github.yol17.finalera.registry.ModItems.RIFT_CELL.toStack();
            RiftCellItem.setCharge(cell, charge);
            helper.assertTrue(dock.put(cell) && cell.isEmpty(), "No entró la celda");
        }
        ItemStack fourth = io.github.yol17.finalera.registry.ModItems.RIFT_CELL.toStack();
        helper.assertTrue(!dock.put(fourth) && fourth.getCount() == 1, "Entró una celda de más");
        for (int i = 0; i < 200; i++) {
            dock.drain(machine);
        }
        helper.assertTrue(machine.energy() == 100 && RiftCellItem.charge(dock.cell(0)) + RiftCellItem.charge(dock.cell(1)) == 35, "Se perdió carga: " + machine.energy());
        CompoundTag tag = dock.saveWithFullMetadata(inside.registryAccess());
        CellDockBlockEntity copy = (CellDockBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(dock.getBlockPos(), dock.getBlockState(), tag, inside.registryAccess());
        helper.assertTrue(RiftCellItem.charge(copy.take()) == 0 && RiftCellItem.charge(copy.take()) == 0 && RiftCellItem.charge(copy.take()) == 35 && copy.take().isEmpty(), "Las celdas no se guardan");
        machine.setEnergy(50);
        helper.assertTrue(machine.pull(pilot) && machine.isCharging(), "La palanca no arranca el viaje");
        // Con todo abierto, el dial da la vuelta por todas las épocas y el presente.
        TimeMachineBlockEntity free = Interior.build(inside, Interior.center(512));
        free.launch(UUID.randomUUID(), Era.PANTANO, Era.values().length - 1, true, BlockPos.ZERO, BlockPos.ZERO);
        Set<Integer> stops = new HashSet<>();
        for (int i = 0; i < Era.values().length; i++) {
            free.turn(pilot, 1);
            stops.add(free.chosen());
        }
        helper.assertTrue(stops.size() == Era.values().length && stops.contains(0) && !stops.contains(Era.PANTANO.millions), "El dial se saltea paradas: " + stops);
        // Las grietas se encienden con el titán que les toca.
        TitanRifts rifts = TitanRifts.get(inside.getServer());
        for (TitanKind titan : TitanKind.values()) {
            rifts.forget(titan);
        }
        // Se atrapan de a una; en el Triásico y en el presente, que no tienen titanes, siguen encendidas.
        for (int caught = 0; caught <= 3; caught++) {
            if (caught > 0) {
                rifts.capture(TitanKind.values()[caught - 1]);
            }
            for (Era era : new Era[] {Era.PANTANO, Era.QUEMADO, Era.CENIZA, null}) {
                CoreRifts.show(inside, center, era);
                int lit = 0;
                for (int i = 0; i < 3; i++) {
                    BlockState rift = inside.getBlockState(Lobby.rift(center, i));
                    helper.assertTrue(rift.is(ModBlocks.CORE_RIFT.get()), "Falta la grieta " + i);
                    lit += rift.getValue(io.github.yol17.finalera.block.CoreRiftBlock.LIT) ? 1 : 0;
                }
                helper.assertTrue(lit == caught, "Con " + caught + " atrapadas se encendieron " + lit + " en " + era);
            }
        }
        for (TitanKind titan : TitanKind.values()) {
            rifts.forget(titan);
        }
        helper.succeed();
    }

    /** Dos jugadores en el mismo cofre: cada uno ve lo suyo, y se guarda. */
    @GameTest(template = "prueba_vacia", batch = "lobby", timeoutTicks = 2000)
    public static void elCofreDelCamaroteEsDeCadaUno(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(514);
        Interior.build(inside, center);
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        CabinChestBlockEntity chest = (CabinChestBlockEntity) inside.getBlockEntity(Cabin.chest(center));
        chest.of(one).setItem(4, new ItemStack(Items.DIAMOND, 9));
        chest.of(two).setItem(4, new ItemStack(Items.EMERALD, 5));
        Lobby.renew(inside, center);
        CabinChestBlockEntity copy = (CabinChestBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(chest.getBlockPos(), chest.getBlockState(),
                inside.getBlockEntity(Cabin.chest(center)).saveWithFullMetadata(inside.registryAccess()), inside.registryAccess());
        helper.assertTrue(copy.of(one).countItem(Items.DIAMOND) == 9 && copy.of(two).countItem(Items.EMERALD) == 5, "Se perdió lo guardado");
        helper.assertTrue(copy.of(one).countItem(Items.EMERALD) == 0 && copy.of(UUID.randomUUID()).isEmpty(), "Se ve lo de otro");
        for (int up = 0; up <= 2; up += 2) {
            helper.assertTrue(inside.getBlockState(Cabin.pillow(center).above(up)).is(Blocks.ORANGE_BED), "Falta una cama");
        }
        helper.succeed();
    }

    /** La base de la 0.46, con la cama en el lobby y algo del jugador justo donde van los enchufes. */
    @GameTest(template = "prueba_vacia", batch = "lobby", timeoutTicks = 2000)
    public static void laCamaDelLobbyPasaAlCamarote(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(515);
        Interior.build(inside, center);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(1, -1, -25), center.offset(9, 6, -18))) {
            inside.setBlock(pos, air(), 2 | 16);
        }
        oldBed(inside, center);
        inside.setBlock(Lobby.dock(center), Blocks.BARREL.defaultBlockState(), 2);
        ((Container) inside.getBlockEntity(Lobby.dock(center))).setItem(0, new ItemStack(Items.DIAMOND, 11));
        Lobby.renew(inside, center);
        helper.assertTrue(inside.isEmptyBlock(center.offset(-5, 0, -5)) && inside.isEmptyBlock(center.offset(-6, 0, -5)), "Quedó la cama vieja");
        helper.assertTrue(inside.getBlockState(Cabin.pillow(center)).is(Blocks.ORANGE_BED), "No llegó la cama");
        helper.assertTrue(inside.getBlockEntity(Lobby.dock(center)) instanceof CellDockBlockEntity && count(inside, center, Items.DIAMOND) == 11, "Se perdió lo que había en el puente");
        helper.assertTrue(stands(walk(inside, center), center.offset(5, 0, -19)), "No se entra al camarote");
        helper.succeed();
    }

    private static void oldBed(ServerLevel inside, BlockPos center) {
        BlockState bed = Blocks.ORANGE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.WEST);
        inside.setBlock(center.offset(-5, 0, -5), bed, 2 | 16);
        inside.setBlock(center.offset(-6, 0, -5), bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 2 | 16);
    }

    /** Un interior de la versión anterior, con cosas del jugador por todos lados y una sala construida. */
    @GameTest(template = "prueba_vacia", batch = "lobby", timeoutTicks = 4000)
    public static void elCorazonViejoPasaAlLobbySinPerderNada(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos center = Interior.center(513);
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(UUID.randomUUID(), Era.PANTANO, 0, false, BlockPos.ZERO, BlockPos.ZERO);
        // De la forma nueva a la vieja.
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(1, -1, -25), center.offset(9, 6, -18))) {
            inside.setBlock(pos, air(), 2 | 16);
        }
        for (BlockPos pos : BlockPos.betweenClosed(-18, -1, -18, Interior.FRONT, 27, 18)) {
            BlockPos at = center.offset(pos);
            BlockState now = inside.getBlockState(at);
            if (now.isAir() || now.getDestroySpeed(inside, at) < 0.0F && !now.is(ModBlocks.TIME_MACHINE.get()) && !now.is(ModBlocks.ROOM_CONSOLE.get())) {
                BlockState then = old(pos.getX(), pos.getY(), pos.getZ());
                inside.setBlock(at, then == null ? air() : then, 2 | 16);
            }
        }
        RoomConsoleBlockEntity shop = (RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, Room.WORKSHOP));
        shop.grow();
        for (int i = 0; i < 400 && shop.isGrowing(); i++) {
            RoomConsoleBlockEntity.serverTick(inside, shop.getBlockPos(), shop.getBlockState(), shop);
        }
        BlockPos forge = Interior.at(center, Room.WORKSHOP, 0.0, 0.0).offset(3, 0, -4);
        oldBed(inside, center);
        // Muebles en todos los lugares libres del corazón y del pasillo, cada cofre con algo distinto adentro.
        Interior.stock(inside, center);
        int chests = 0;
        int blocks = 0;
        for (BlockPos pos : BlockPos.betweenClosed(-15, 0, -15, 7, 0, 15)) {
            BlockPos at = center.offset(pos);
            double r = Math.hypot(pos.getX(), pos.getZ());
            if (!inside.isEmptyBlock(at) || r < 4.0 || r > 15.0 || Math.floorMod(pos.getX() * 3 + pos.getZ() * 5, 7) > 1) {
                continue;
            }
            if (Math.floorMod(pos.getX() + pos.getZ(), 2) == 0) {
                inside.setBlock(at, Blocks.BARREL.defaultBlockState(), 2);
                ((Container) inside.getBlockEntity(at)).setItem(3, new ItemStack(Items.DIAMOND, 1 + chests % 60));
                chests++;
            } else {
                inside.setBlock(at, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
                blocks++;
            }
        }
        int diamonds = count(inside, center, Items.DIAMOND);
        int bread = count(inside, center, Items.BREAD);
        int cells = count(inside, center, io.github.yol17.finalera.registry.ModItems.RIFT_CELL.get());
        Lobby.renew(inside, center);
        int gold = count(inside, center, Items.GOLD_BLOCK);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-18, 0, -18), center.offset(Interior.FRONT, 26, 18))) {
            gold += inside.getBlockState(pos).is(Blocks.GOLD_BLOCK) ? 1 : 0;
        }
        helper.assertTrue(chests > 20 && blocks > 20, "La prueba no puso muebles: " + chests + " y " + blocks);
        helper.assertTrue(count(inside, center, Items.DIAMOND) == diamonds, "Se perdieron diamantes: " + count(inside, center, Items.DIAMOND) + " de " + diamonds);
        helper.assertTrue(gold == blocks, "Se perdieron bloques: quedan " + gold + " de " + blocks);
        helper.assertTrue(count(inside, center, Items.BREAD) == bread && bread == 12 && count(inside, center, io.github.yol17.finalera.registry.ModItems.RIFT_CELL.get()) == cells, "Se perdió lo del cofre");
        helper.assertTrue(shop.stage() == 1 && inside.getBlockState(forge).is(ModBlocks.RIFT_FORGE.get()), "Se perdió el taller");
        helper.assertTrue(inside.getBlockEntity(center) == machine && machine.here() == Era.PANTANO, "Se perdió el núcleo");
        helper.assertTrue(inside.getBlockState(Lobby.dial(center)).is(ModBlocks.ERA_DIAL.get()) && inside.isEmptyBlock(center.offset(0, 15, 0)), "No quedó con la forma nueva");
        Set<BlockPos> walked = walk(inside, center);
        helper.assertTrue(walked.stream().anyMatch(pos -> pos.distSqr(forge) < 9), "Se tapió el taller");
        // Otra vez no cambia nada.
        Lobby.renew(inside, center);
        helper.assertTrue(count(inside, center, Items.DIAMOND) == diamonds, "La segunda vez perdió cosas");
        helper.succeed();
    }

    private static int count(ServerLevel level, BlockPos center, Item item) {
        int sum = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-18, 0, -18), center.offset(Interior.FRONT, 26, 18))) {
            sum += level.getBlockEntity(pos) instanceof Container box ? box.countItem(item) : 0;
        }
        for (var drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, Interior.area(center))) {
            sum += drop.getItem().is(item) ? drop.getItem().getCount() : 0;
        }
        return sum;
    }

    // ---------- la forma vieja, para la prueba ----------

    private static BlockState nacre() {
        return ModBlocks.NACRE.get().defaultBlockState();
    }

    private static BlockState rib() {
        return ModBlocks.NACRE_RIB.get().defaultBlockState();
    }

    private static BlockState tile() {
        return ModBlocks.NACRE_FLOOR.get().defaultBlockState();
    }

    private static BlockState lamp() {
        return ModBlocks.NACRE_LAMP.get().defaultBlockState();
    }

    private static BlockState glass() {
        return ModBlocks.NACRE_GLASS.get().defaultBlockState();
    }

    private static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    private static int degrees(double x, double z) {
        return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, x))), 360);
    }

    /** El corazón y el pasillo como los armaba la versión 0.45. */
    private static BlockState old(int x, int y, int z) {
        if (x > Interior.FRONT || y < -1 || y > 11) {
            return null;
        }
        double r = Math.hypot(x, z);
        double wide = x > 0 ? x * 0.55 : x;
        double flat = wide * wide + z * z;
        if (x == Interior.FRONT) {
            if (flat / 132.0 + (double) (y * y) / 112.0 >= 1.0) {
                return null;
            }
            if (y == -1) {
                return tile();
            }
            int side = Math.abs(z);
            if (side == 0 && y <= 1) {
                return ModBlocks.SHELL_DOOR.get().defaultBlockState();
            }
            boolean window = side >= 2 && side <= 7 && y >= 1 && y <= 5 || side <= 1 && y >= 3 && y <= 6 || side >= 2 && side <= 4 && y == 6;
            return window ? glass() : side == 1 || y == 2 && side == 0 ? rib() : nacre();
        }
        int angle = degrees(x, z);
        // Las tres salidas del corazón al pasillo.
        int across = z > 0 && Math.abs(x) <= 2 || z < 0 && Math.abs(x) <= 2 ? Math.abs(x) : x < 0 && Math.abs(z) <= 2 ? Math.abs(z) : 9;
        if (across <= 2 && r >= 8.0 && r < 12.5 && y >= 0 && y <= 3) {
            if (across <= 1 && y <= 2) {
                return air();
            }
            if (r >= 9.5 && r < 11.5) {
                return rib();
            }
        }
        if (y >= 0 && flat / 90.0 + (double) (y * y) / 81.0 < 1.0) {
            return air();
        }
        if (x <= 3 && r >= 11.5 && r < 17.0 && y <= 5) {
            if (y == -1) {
                return tile();
            }
            if (y <= 3 && r < 15.5 && x <= 2) {
                return air();
            }
            if (y == 4 && r >= 13.0 && r < 14.0 && angle % 22 < 4) {
                return lamp();
            }
            if (y >= 0 && y <= 3 && r >= 15.5) {
                for (Room room : Room.values()) {
                    double t = x * room.dx + z * room.dz;
                    double s = z * room.dx - x * room.dz;
                    if (t > 0.0 && Math.abs(s) < 2.6) {
                        // El arco tapiado: ahí va a haber una puerta.
                        return Math.abs(s) < 1.6 && y <= 2 ? nacre() : rib();
                    }
                }
            }
            return angle % 30 < 4 ? rib() : y == 2 && angle % 30 > 13 && angle % 30 < 18 ? ModBlocks.FOSSIL_WALL.get().defaultBlockState() : nacre();
        }
        if (y == -1) {
            return flat >= 132.0 ? null : Math.abs(r - 4.5) < 0.6 ? nacre() : tile();
        }
        boolean gap = x <= 3 && y <= 5 && r < 11.5;
        if (flat / 132.0 + (double) (y * y) / 112.0 < 1.0 || gap) {
            if (y >= 7 && r < 3.6) {
                return glass();
            }
            return y == 4 && angle % 45 < 6 ? lamp() : angle % 30 < 5 ? rib() : y == 2 && angle % 30 > 13 && angle % 30 < 19 ? ModBlocks.FOSSIL_WALL.get().defaultBlockState() : nacre();
        }
        return null;
    }
}
