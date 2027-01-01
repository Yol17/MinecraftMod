package io.github.yol17.finalera.ship;

import net.neoforged.neoforge.event.level.BlockEvent;
import io.github.yol17.finalera.item.FieldNotebookItem;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * La máquina por dentro. Es un mundo aparte donde cada máquina tiene su lugar, lejos de las demás: el lobby con el núcleo
 * y las salas que se le van sumando. Al viajar no se mueve; lo que cambia de época es el amonite de afuera.
 */
public final class Interior {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "interior"));
    private static final int APART = 2048;
    private static final int FLOOR = 64;
    /** El frente es plano: ahí están la puerta y los ventanales. */
    public static final int FRONT = 9;
    private static final int[][] SPARE = {{-5, 6}, {-4, 6}, {-3, 7}, {3, 7}, {4, 7}, {5, 6}};

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(LEVEL);
    }

    public static BlockPos center(int slot) {
        return new BlockPos(slot * APART, FLOOR, 0);
    }

    public static int slot(BlockPos pos) {
        return Math.round(pos.getX() / (float) APART);
    }

    /** El núcleo de la máquina en la que está ese lugar. */
    public static BlockPos centerOf(BlockPos pos) {
        return center(slot(pos));
    }

    public static AABB area(BlockPos center) {
        return new AABB(center).inflate(130.0, 60.0, 90.0);
    }

    /** El núcleo de esa máquina, o nulo si todavía no tiene interior. */
    public static TimeMachineBlockEntity machine(MinecraftServer server, UUID ship) {
        BlockPos center = center(Fleet.get(server).slot(ship));
        return level(server).getBlockEntity(center) instanceof TimeMachineBlockEntity machine && machine.isShip() ? machine : null;
    }

    /** Igual, pero si es una máquina de una versión anterior le hace el interior. */
    public static TimeMachineBlockEntity ready(MinecraftServer server, UUID ship) {
        GlobalPos place = Fleet.get(server).at(ship);
        ServerLevel outside = place == null ? null : server.getLevel(place.dimension());
        if (outside != null && machine(server, ship) == null) {
            outside.getChunk(place.pos());
            if (outside.getBlockEntity(place.pos()) instanceof TimeMachineBlockEntity old && old.isShip()) {
                Migration.run(outside, old);
            } else if (Fleet.get(server).hasPlace(ship)) {
                rescue(server, ship, null);
            }
        }
        return machine(server, ship);
    }

    // ---------- la forma ----------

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

    /** Cómo es una sala en ese nivel, con el pasaje que la une al pasillo. */
    static BlockState room(Room room, int level, int x, int y, int z) {
        if (level == 0) {
            return null;
        }
        if (room == Room.GALLERY) {
            return Gallery.shape(level, x, y, z);
        }
        BlockPos foot = at(BlockPos.ZERO, room, 0.0, 0.0);
        if (room == Room.LABORATORY && level > Lab.OPEN && y < -1) {
            return Lab.below(x - foot.getX(), y, z - foot.getZ());
        }
        BlockState base = dome(room, level, x, y, z);
        if (base == null || room == Room.CORRAL || room == Room.INCUBATOR) {
            return base;
        }
        double t = x * room.dx + z * room.dz;
        double s = z * room.dx - x * room.dz;
        int radius = room.radius(level);
        double far = Math.hypot(t - room.start - radius, s);
        // El pasaje de entrada queda libre.
        if (far >= radius + 1.6 || t <= room.start + 2 && Math.abs(s) < 1.6) {
            return base;
        }
        BlockState piece = room == Room.LABORATORY ? Lab.piece(level, x - foot.getX(), y, z - foot.getZ(), base, far, degrees(t - room.start - radius, s), radius)
                : base.isAir() ? Foundry.piece(level, x - foot.getX(), y, z - foot.getZ()) : null;
        return piece == null ? base : piece;
    }

    /** Un lugar de una sala que no se corre cuando la sala crece: cuánto hacia el fondo y cuánto hacia el costado desde su punto fijo. */
    public static BlockPos at(BlockPos center, Room room, double ahead, double aside) {
        double t = room.start + 7.0 + ahead;
        return center.offset((int) Math.round(room.dx * t - room.dz * aside), 0, (int) Math.round(room.dz * t + room.dx * aside));
    }

    /** Las paredes, el piso y el pasaje. */
    private static BlockState dome(Room room, int level, int x, int y, int z) {
        double t = x * room.dx + z * room.dz;
        double s = z * room.dx - x * room.dz;
        int radius = room.radius(level);
        int height = room.height(level);
        if (t >= 15.0 && t <= room.start + 2 && Math.abs(s) < 1.6 && y >= -1 && y <= 2) {
            return y == -1 ? tile() : air();
        }
        double far = Math.hypot(t - room.start - radius, s);
        int angle = degrees(t - room.start - radius, s);
        boolean corral = room == Room.CORRAL;
        if (y >= 0) {
            if (far * far / (radius * radius) + (double) (y * y) / (height * height) < 1.0) {
                return air();
            }
            double out = radius + 1.6;
            double up = height + 1.6;
            if (far * far / (out * out) + y * y / (up * up) < 1.0) {
                boolean ribbed = angle % 24 < (corral ? 3 : 5);
                if (corral) {
                    return y == 4 && ribbed ? lamp() : ribbed || y < 3 ? ribbed ? rib() : nacre() : glass();
                }
                if (y >= 1 && y <= 2 && !ribbed && angle % 24 > 10 && angle % 24 < 18) {
                    return (room == Room.WORKSHOP ? ModBlocks.TOOL_WALL : ModBlocks.FOSSIL_WALL).get().defaultBlockState();
                }
                return (y == 3 || y == 8 && room == Room.WORKSHOP) && angle % 30 < 6 ? lamp() : ribbed ? rib() : nacre();
            }
        } else if (far < radius + 1.6 && y >= (corral ? -4 : -1)) {
            if (!corral) {
                return Math.abs(far - radius * 0.6) < 0.6 ? nacre() : tile();
            }
            if (far >= radius) {
                return nacre();
            }
            return y == -4 ? tile() : ground(level, t - room.start - radius, s, y);
        }
        if (t >= 16.5 && t <= room.start + 1.5 && Math.abs(s) < 3.1 && y >= -1 && y <= 4) {
            return y == -1 ? tile() : y == 3 && Math.abs(s) < 0.6 && Math.floorMod((int) t, 4) == 0 ? lamp() : nacre();
        }
        return null;
    }

    /** El suelo del corral. Desde el segundo nivel tiene agua. */
    private static BlockState ground(int level, double t, double s, int y) {
        double pond = level == 2 ? Math.hypot(t - 11.0, (s + 7.0) * 0.8) / 4.5 : level == 3 ? Math.hypot((t - 14.0) * 0.8, s + 14.0) / 9.0 : 9.0;
        if (pond < 1.0) {
            return y == -1 || y == -2 && pond < 0.75 ? Blocks.WATER.defaultBlockState() : Blocks.SAND.defaultBlockState();
        }
        return y == -1 ? pond < 1.25 ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState();
    }

    public record Change(BlockPos pos, BlockState state) {
    }

    /** Lo que hay que cambiar para llevar una sala a ese nivel, desde la puerta hacia el fondo. Lo que ya había adentro no se toca. */
    public static List<Change> changes(BlockPos center, Room room, int level) {
        List<Change> changes = new ArrayList<>();
        int radius = room.radius(level);
        int cx = (int) Math.round(room.dx * (room.start + radius));
        int cz = (int) Math.round(room.dz * (room.start + radius));
        int reach = radius + 3;
        int far = room.start + 4;
        int minX = Math.min(cx - reach, (int) Math.min(0, room.dx * far) - 4);
        int maxX = Math.max(cx + reach, (int) Math.max(0, room.dx * far) + 4);
        int minZ = Math.min(cz - reach, (int) Math.min(0, room.dz * far) - 4);
        int maxZ = Math.max(cz + reach, (int) Math.max(0, room.dz * far) + 4);
        int low = -4;
        int high = room.height(level) + 2;
        if (room == Room.GALLERY) {
            minX = Gallery.BOX[0];
            minZ = Gallery.BOX[1];
            maxX = Gallery.BOX[2];
            maxZ = Gallery.BOX[3];
        } else if (room == Room.LABORATORY && level > Lab.OPEN) {
            // La cámara de abajo sobresale para el fondo.
            minX -= 18;
            maxZ += 18;
            low = -30;
        }
        boolean corral = room == Room.CORRAL;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = low; y <= high; y++) {
                    BlockState after = room(room, level, x, y, z);
                    BlockState before = room(room, level - 1, x, y, z);
                    if (after == null && before == null) {
                        continue;
                    }
                    BlockState wanted = after == null ? air() : after;
                    boolean lived = !corral ? wanted.isAir() && (before == null ? after == null : before.isAir()) : before != null && (before.isAir() || y < 0 && !before.is(ModBlocks.NACRE.get()) && !(room == Room.CORRAL && pondHere(room, level, x, y, z)));
                    if (!lived && wanted != before) {
                        changes.add(new Change(center.offset(x, y, z), wanted));
                    }
                }
            }
        }
        changes.sort(Comparator.comparingDouble(change -> {
            BlockPos offset = change.pos.subtract(center);
            return offset.getX() * room.dx + offset.getZ() * room.dz + offset.getY() * 0.3;
        }));
        return changes;
    }

    /** Lo que el jugador haya puesto contra la pared vieja cae al piso en vez de perderse. */
    public static void apply(ServerLevel level, Room room, int stage, Change change) {
        BlockState now = level.getBlockState(change.pos);
        if (now == change.state || now.is(ModBlocks.WARM_FLOOR.get())) {
            return;
        }
        if (room != Room.CORRAL && isTheirs(level, change.pos, now)) {
            if (change.state.isAir()) {
                return;
            }
            relocate(level, room, stage, change.pos, null);
        } else if (now.getDestroySpeed(level, change.pos) >= 0.0F && !now.isAir() && now.getFluidState().isEmpty() && !now.is(Blocks.DIRT) && !now.is(Blocks.GRASS_BLOCK) && !now.is(Blocks.SAND)) {
            level.destroyBlock(change.pos, true);
        }
        level.setBlock(change.pos, change.state, Voyage.QUIET);
    }

    /** Lo nuestro no se puede romper: todo lo demás es del jugador. */
    private static boolean isTheirs(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    /**
     * Corre un mueble del jugador al lugar libre más cercano de la misma sala, con todo lo que tenga adentro y siga haciendo. Si no hay dónde, o es
     * de los que ocupan dos lugares, se guarda en la lista; sin lista, cae ahí mismo.
     */
    static void relocate(ServerLevel level, Room room, int stage, BlockPos from, List<ItemStack> kept) {
        BlockPos center = centerOf(from);
        BlockState state = level.getBlockState(from);
        boolean pair = state.getBlock() instanceof BedBlock || state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || state.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock;
        BlockPos best = null;
        for (BlockPos pos : BlockPos.withinManhattan(from.atY(center.getY()), 14, 0, 14)) {
            BlockPos offset = pos.subtract(center);
            double t = offset.getX() * room.dx + offset.getZ() * room.dz;
            BlockState shape = pair || t < room.start + 2.5 ? null : room(room, stage, offset.getX(), 0, offset.getZ());
            BlockState over = shape == null ? null : room(room, stage, offset.getX(), 1, offset.getZ());
            if (shape != null && shape.isAir() && over != null && over.isAir() && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()) && state.canSurvive(level, pos)) {
                best = pos.immutable();
                break;
            }
        }
        if (best == null) {
            List<ItemStack> drops = kept == null ? new ArrayList<>() : kept;
            Lobby.take(level, from, state, drops);
            level.setBlock(from, air(), Voyage.QUIET);
            if (kept == null) {
                drops.forEach(stack -> Block.popResource(level, at(center, room, -5.0, 0.0), stack));
            }
            return;
        }
        net.minecraft.world.level.block.entity.BlockEntity old = level.getBlockEntity(from);
        net.minecraft.nbt.CompoundTag tag = old == null ? null : old.saveWithoutMetadata(level.registryAccess());
        // Primero se va de acá: así nunca está en dos lados.
        level.removeBlockEntity(from);
        level.setBlock(from, air(), Voyage.QUIET);
        if (state.hasProperty(net.minecraft.world.level.block.ChestBlock.TYPE)) {
            state = state.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE);
        }
        level.setBlock(best, state, 3);
        if (tag != null && level.getBlockEntity(best) instanceof net.minecraft.world.level.block.entity.BlockEntity moved) {
            moved.loadWithComponents(tag, level.registryAccess());
            moved.setChanged();
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = from.relative(side);
            BlockState half = level.getBlockState(next);
            if (half.hasProperty(net.minecraft.world.level.block.ChestBlock.TYPE)) {
                level.setBlock(next, half.updateShape(side.getOpposite(), air(), level, next, from), 3);
            }
        }
    }

    /** Las barandas de una sala se enganchan entre sí, y al que quedó adentro de una pared nueva se lo saca a la puerta. */
    public static void settleIn(ServerLevel level, BlockPos center, Room room, int stage) {
        if (room == Room.LABORATORY) {
            BlockPos foot = at(center, room, 0.0, 0.0);
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-14, 0, -14), foot.offset(14, 8, 14))) {
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.SHELL_RAIL.get())) {
                    level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Voyage.QUIET);
                }
            }
        }
        for (ServerPlayer player : level.players()) {
            if (area(center).contains(player.position()) && !level.noCollision(player)) {
                Vec3 door = threshold(center);
                player.connection.teleport(door.x, door.y, door.z, 90.0F, 0.0F);
            }
        }
    }

    private static final int[] FORMER = {5, 7, 9};

    /**
     * Pasa el taller y el laboratorio de una versión anterior a la forma nueva. Son más grandes que antes, así que lo de adentro queda donde estaba;
     * solo se corre lo que está justo donde ahora hay un horno, una máquina o una rampa.
     */
    static void remodel(ServerLevel level, BlockPos center, int from, List<ItemStack> kept) {
        for (Room room : Room.values()) {
            if (!(level.getBlockEntity(console(center, room)) instanceof RoomConsoleBlockEntity console)) {
                continue;
            }
            if (from < 4 && (console.stage() == 0 || room == Room.INCUBATOR)) {
                kept.addAll(console.refund(room == Room.LABORATORY || room == Room.INCUBATOR));
            }
            if (room != Room.WORKSHOP && room != Room.LABORATORY || console.stage() == 0) {
                continue;
            }
            int stage = Math.min(console.stage(), room.levels());
            pieces(center, room, stage, FORMER[Math.min(stage, 3) - 1]).forEach(piece -> remove(level, piece));
            BlockPos foot = at(center, room, 0.0, 0.0);
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-14, -1, -14), foot.offset(14, room.height(stage) + 2, 14))) {
                BlockPos offset = pos.subtract(center);
                BlockState wanted = Math.hypot(offset.getX(), offset.getZ()) < 17.0 ? null : room(room, stage, offset.getX(), offset.getY(), offset.getZ());
                BlockState now = level.getBlockState(pos);
                if (wanted == null || now == wanted || now.is(ModBlocks.WARM_FLOOR.get()) || now.is(ModBlocks.DEPOT_MOUTH.get()) || now.is(ModBlocks.FOUNDRY_MOUTH.get()) && wanted.is(now.getBlock())) {
                    continue;
                }
                if (isTheirs(level, pos, now)) {
                    if (wanted.isAir()) {
                        continue;
                    }
                    relocate(level, room, stage, pos.immutable(), kept);
                }
                level.setBlock(pos, wanted, Voyage.QUIET);
            }
            console.settle();
            if (room == Room.LABORATORY && stage >= 2 && BlockPos.betweenClosedStream(foot.offset(-10, 0, -10), foot.offset(10, 0, 10)).noneMatch(pos -> level.getBlockState(pos).is(ModBlocks.INCUBATOR.get()))) {
                nests(level, center);
            }
            dress(level, center, room, stage);
            settleIn(level, center, room, stage);
        }
    }

    /** Las dos incubadoras del laboratorio, sobre piso caliente. */
    private static void nests(ServerLevel level, BlockPos center) {
        for (int side = -3; side <= 3; side += 6) {
            BlockPos pos = at(center, Room.LABORATORY, 4.5, side);
            if (level.isEmptyBlock(pos)) {
                level.setBlock(pos.below(), ModBlocks.WARM_FLOOR.get().defaultBlockState(), 3);
                level.setBlock(pos, ModBlocks.INCUBATOR.get().defaultBlockState(), 3);
            }
        }
    }

    private static boolean pondHere(Room room, int level, int x, int y, int z) {
        BlockState state = room(room, level, x, y, z);
        return state != null && (state.is(Blocks.WATER) || state.is(Blocks.SAND));
    }

    // ---------- armarla ----------

    /** Dónde está la consola de cada sala: en la pared del pasillo, al lado de su puerta. */
    public static BlockPos console(BlockPos center, Room room) {
        double side = room.dz > 0.0 ? 3.4 : -3.4;
        double x = room.dx * 15.6 - room.dz * side;
        double z = room.dz * 15.6 + room.dx * side;
        double out = 16.0 / Math.hypot(x, z);
        return center.offset((int) Math.round(x * out), 1, (int) Math.round(z * out));
    }

    /** El lobby, con lo básico para vivir. */
    public static TimeMachineBlockEntity build(ServerLevel level, BlockPos center) {
        Lobby.build(level, center);
        for (Room room : Room.values()) {
            if (!room.isOpen()) {
                continue;
            }
            BlockPos pos = console(center, room);
            level.setBlock(pos, ModBlocks.ROOM_CONSOLE.get().defaultBlockState(), 2);
            if (level.getBlockEntity(pos) instanceof RoomConsoleBlockEntity console) {
                console.assign(room);
            }
        }
        Cabin.furnish(level, center);
        level.setBlock(center.offset(-7, 0, 3), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(center.offset(-7, 0, 4), Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), 2);
        level.setBlock(center.offset(-6, 0, 5), Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST), 2);
        level.setBlock(center, ModBlocks.TIME_MACHINE.get().defaultBlockState().setValue(TimeMachineBlock.LIT, true).setValue(TimeMachineBlock.FACING, Direction.EAST), 2);
        TimeMachineBlockEntity machine = (TimeMachineBlockEntity) level.getBlockEntity(center);
        machine.furnished();
        return machine;
    }

    public static ChestBlockEntity chest(ServerLevel level, BlockPos center) {
        return (ChestBlockEntity) level.getBlockEntity(center.offset(-6, 0, 5));
    }

    /** Dónde va cada luz del medidor, en ronda alrededor del núcleo. */
    public static BlockPos gauge(BlockPos center, int light) {
        double angle = Math.PI * 0.2 * light;
        return center.offset((int) Math.round(Math.cos(angle) * 3.0), -1, (int) Math.round(Math.sin(angle) * 3.0));
    }

    /** Deja algo en el cofre del corazón, o al lado del núcleo si el cofre no está o no tiene lugar. */
    public static void give(ServerLevel level, BlockPos center, ItemStack stack) {
        if (level.getBlockEntity(center.offset(-6, 0, 5)) instanceof ChestBlockEntity chest) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (chest.getItem(slot).isEmpty()) {
                    chest.setItem(slot, stack);
                    return;
                }
            }
        }
        Block.popResource(level, center.offset(2, 0, 2), stack);
    }

    /** Lo que queda en el cofre después de la caída. */
    public static void stock(ServerLevel level, BlockPos center) {
        ItemStack[] kit = {new ItemStack(Items.STONE_AXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_SHOVEL),
            new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 16), ModItems.RIFT_CELL.toStack(), ModItems.RIFT_CELL.toStack()};
        for (int i = 0; i < kit.length; i++) {
            chest(level, center).setItem(11 + i, kit[i]);
        }
    }

    /** Guarda todo eso en cofres nuevos contra la pared. Lo que no entra queda en el piso. */
    public static void store(ServerLevel level, BlockPos center, List<ItemStack> items) {
        int next = 0;
        for (int i = 0; i < SPARE.length && next < items.size(); i++) {
            BlockPos pos = center.offset(SPARE[i][0], 0, SPARE[i][1]);
            if (!level.isEmptyBlock(pos)) {
                continue;
            }
            level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 2);
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container barrel) {
                for (int slot = 0; slot < barrel.getContainerSize() && next < items.size(); slot++) {
                    barrel.setItem(slot, items.get(next++));
                }
            }
        }
        for (; next < items.size(); next++) {
            Block.popResource(level, center.offset(4, 0, 0), items.get(next));
        }
    }

    /** Los muebles de cada nivel. Son del jugador: los puede romper o mover. */
    public static void furnish(ServerLevel level, BlockPos center, Room room, int stage) {
        switch (room) {
            case WORKSHOP -> {
                if (stage == 1) {
                    BlockPos foot = at(center, room, 0.0, 0.0);
                    put(level, foot.offset(3, 0, -4), ModBlocks.RIFT_FORGE.get());
                    put(level, foot.offset(-3, 0, -4), Blocks.SMITHING_TABLE);
                    put(level, foot.offset(4, 0, -3), Blocks.ANVIL);
                    put(level, foot.offset(-4, 0, -3), Blocks.CRAFTING_TABLE);
                }
            }
            case LABORATORY -> {
                if (stage == 1) {
                    put(level, at(center, room, -1.0, 4.2), ModBlocks.PREPARATION_TABLE.get());
                    put(level, at(center, room, -1.5, -4.0), ModBlocks.DNA_EXTRACTOR.get());
                } else if (stage == 2) {
                    nests(level, center);
                } else if (stage == 3) {
                    put(level, at(center, room, 5.8, -1.2), ModBlocks.GENE_TABLE.get());
                }
            }
            case INCUBATOR -> {
                int[][] nests = stage == 1 ? new int[][] {{3, -2}, {3, 2}} : stage == 2 ? new int[][] {{5, 0}, {1, -5}, {1, 5}} : new int[][] {{7, 0}, {4, -6}, {4, 6}};
                for (int[] nest : nests) {
                    BlockPos pos = spot(center, room, stage, nest[0], nest[1]);
                    // El piso caliente: arriba va una incubadora y ya anda.
                    level.setBlock(pos.below(), ModBlocks.WARM_FLOOR.get().defaultBlockState(), 3);
                    level.setBlock(pos, ModBlocks.INCUBATOR.get().defaultBlockState(), 3);
                }
            }
            case CORRAL -> plant(level, center, stage);
            case GALLERY -> {
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        if (level.isEmptyBlock(pos)) {
            level.setBlock(pos, block.defaultBlockState(), 3);
        }
    }

    // ---------- los adornos ----------

    private record Piece(BlockPos pos, Block block, boolean hangs) {
    }

    /** Contando desde el medio de la sala: cero grados es el fondo, 180 la puerta. */
    private static BlockPos around(BlockPos center, Room room, int radius, double degrees, double far) {
        double angle = Math.toRadians(degrees);
        return point(center, room, radius, Math.cos(angle) * far, Math.sin(angle) * far);
    }

    private static List<Piece> pieces(BlockPos center, Room room, int stage) {
        return stage == 0 ? List.of() : pieces(center, room, stage, room.radius(stage));
    }

    private static List<Piece> pieces(BlockPos center, Room room, int stage, int radius) {
        List<Piece> pieces = new ArrayList<>();
        if (stage == 0 || room == Room.CORRAL || room == Room.GALLERY) {
            return pieces;
        }
        double wall = radius - 1.3;
        for (int i = 0; i < 4; i++) {
            pieces.add(new Piece(around(center, room, radius, 45 + i * 90, radius * 0.5), ModBlocks.AMBER_LANTERN.get(), true));
        }
        int step = stage == 1 ? 40 : stage == 2 ? 26 : 20;
        int i = 0;
        for (int angle = -130; angle <= 130; angle += step, i++) {
            BlockPos pos = around(center, room, radius, angle, wall);
            switch (room) {
                case WORKSHOP -> {
                    if (i % 3 == 0) {
                        for (int y = 0; y < 3; y++) {
                            pieces.add(new Piece(pos.above(y), ModBlocks.COPPER_PIPE.get(), false));
                        }
                    } else if (i % 3 == 1) {
                        pieces.add(new Piece(pos, i % 2 == 0 ? Blocks.COAL_BLOCK : ModBlocks.PEAT.get(), false));
                        pieces.add(new Piece(pos.above(), i % 2 == 0 ? ModBlocks.AMBER_LANTERN.get() : Blocks.COAL_BLOCK, false));
                    } else {
                        pieces.add(new Piece(pos, Blocks.WATER_CAULDRON, false));
                    }
                }
                case LABORATORY -> {
                    if (i % 4 == 3) {
                        pieces.add(new Piece(pos, ModBlocks.PLANTER.get(), false));
                    } else if (i % 4 == 1) {
                        pieces.add(new Piece(pos, Blocks.BOOKSHELF, false));
                        pieces.add(new Piece(pos.above(), ModBlocks.SPECIMEN_JAR.get(), false));
                    } else {
                        pieces.add(new Piece(pos, Blocks.CUT_COPPER, false));
                        pieces.add(new Piece(pos.above(), ModBlocks.SPECIMEN_JAR.get(), false));
                    }
                }
                default -> {
                    pieces.add(new Piece(pos, i % 2 == 0 ? ModBlocks.PLANTER.get() : Blocks.HAY_BLOCK, false));
                    if (i % 4 == 1) {
                        pieces.add(new Piece(pos.above(), ModBlocks.AMBER_LANTERN.get(), false));
                    }
                }
            }
        }
        if (room == Room.INCUBATOR) {
            // Paja en todo el medio.
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double far = Math.hypot(x, z);
                    if (far < wall - 1.2 && Math.floorMod(x * 7 + z * 13 + x * z, 5) < 3) {
                        pieces.add(new Piece(point(center, room, radius, 0, 0).offset(x, 0, z), ModBlocks.STRAW.get(), false));
                    }
                }
            }
        }
        return pieces;
    }

    private static void place(ServerLevel level, Piece piece) {
        BlockPos pos = piece.pos;
        if (piece.hangs) {
            int up = 0;
            while (up < 24 && level.isEmptyBlock(pos.above(up))) {
                up++;
            }
            if (up < 5 || up == 24) {
                return;
            }
            level.setBlock(pos.above(up - 1), Blocks.CHAIN.defaultBlockState(), Voyage.QUIET);
            pos = pos.above(up - 2);
        }
        if (level.isEmptyBlock(pos)) {
            BlockState state = piece.block.defaultBlockState();
            level.setBlock(pos, state.is(Blocks.WATER_CAULDRON) ? state.setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3) : state, Voyage.QUIET);
        }
    }

    /** Adorna una sala. Solo usa los lugares vacíos. */
    public static void dress(ServerLevel level, BlockPos center, Room room, int stage) {
        pieces(center, room, stage).forEach(piece -> place(level, piece));
    }

    /** Antes de agrandarla saca los adornos de las paredes viejas, si siguen ahí. */
    public static void undress(ServerLevel level, BlockPos center, Room room, int stage) {
        pieces(center, room, stage).forEach(piece -> remove(level, piece));
    }

    private static void remove(ServerLevel level, Piece piece) {
        for (int up = 0; up < (piece.hangs ? 20 : 1); up++) {
            BlockPos pos = piece.pos.above(up);
            BlockState state = level.getBlockState(pos);
            if (state.is(piece.block) || piece.hangs && state.is(Blocks.CHAIN)) {
                level.setBlock(pos, air(), Voyage.QUIET);
            }
        }
    }

    /** Pone al día una sala construida en una versión anterior. */
    public static void renew(ServerLevel level, BlockPos center, Room room, int stage) {
        if (room == Room.WORKSHOP) {
            swap(level, point(center, room, 7, 3, -5), Blocks.GRINDSTONE);
            swap(level, point(center, room, 7, 3, 5), Blocks.STONECUTTER);
            BlockPos oven = point(center, room, 7, 6, 0);
            if (level.getBlockEntity(oven) instanceof net.minecraft.world.Container box && box.isEmpty()) {
                swap(level, oven, Blocks.BLAST_FURNACE);
            }
            settle(level, at(center, room, -4.0, -3.0), ModBlocks.RIFT_FORGE.get());
        } else if (room == Room.LABORATORY && stage >= 2) {
            settle(level, at(center, room, 5.8, -1.2), ModBlocks.GENE_TABLE.get());
        }
        for (int x = -90; x <= FRONT; x++) {
            for (int z = -50; z <= 50; z++) {
                for (int y = 1; y <= 2; y++) {
                    paper(level, center.offset(x, y, z), room(room, stage, x, y, z));
                }
            }
        }
        dress(level, center, room, stage);
    }

    private static void swap(ServerLevel level, BlockPos pos, Block old) {
        if (level.getBlockState(pos).is(old)) {
            level.setBlock(pos, air(), Voyage.QUIET);
        }
    }

    /** Ahí o en el lugar libre más cercano. */
    private static void settle(ServerLevel level, BlockPos pos, Block block) {
        for (int far = 0; far <= 4; far++) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-far, 0, -far), pos.offset(far, 0, far))) {
                if (level.isEmptyBlock(near) && level.isEmptyBlock(near.above())) {
                    level.setBlock(near, block.defaultBlockState(), 3);
                    return;
                }
            }
        }
    }

    /** Cambia una pared lisa por una con adorno, donde toca. */
    private static void paper(ServerLevel level, BlockPos pos, BlockState wanted) {
        if (wanted != null && (wanted.is(ModBlocks.FOSSIL_WALL.get()) || wanted.is(ModBlocks.TOOL_WALL.get())) && level.getBlockState(pos).is(ModBlocks.NACRE.get())) {
            level.setBlock(pos, wanted, Voyage.QUIET);
        }
    }

    private static void hang(ServerLevel level, BlockPos pos, Block lantern) {
        int up = 0;
        while (up < 12 && level.isEmptyBlock(pos.above(up))) {
            up++;
        }
        for (int i = 1; i < up && up < 12; i++) {
            level.setBlock(pos.above(i), Blocks.CHAIN.defaultBlockState(), Voyage.QUIET);
        }
        if (up > 1 && up < 12) {
            level.setBlock(pos, lantern.defaultBlockState(), Voyage.QUIET);
        }
    }

    /** El lobby. */
    public static void dressHeart(ServerLevel level, BlockPos center) {
        Block planter = ModBlocks.PLANTER.get();
        Block jar = ModBlocks.SPECIMEN_JAR.get();
        Block lantern = ModBlocks.AMBER_LANTERN.get();
        for (int side = -1; side <= 1; side += 2) {
            place(level, new Piece(center.offset(8, 0, side * 7), planter, false));
            place(level, new Piece(center.offset(8, 0, side * 2), planter, false));
            // Faroles que cuelgan del techo, a distinta altura.
            hang(level, center.offset(5, 15, side * 4), lantern);
            hang(level, center.offset(-3, 17, side * 6), lantern);
            place(level, new Piece(center.offset(5, 0, side * 7), Blocks.BOOKSHELF, false));
            place(level, new Piece(center.offset(5, 1, side * 7), jar, false));
        }
        place(level, new Piece(center.offset(-4, 0, -7), planter, false));
        for (int angle : new int[] {114, 157, 203, 244}) {
            place(level, new Piece(center.offset((int) Math.round(Math.cos(Math.toRadians(angle)) * 14.6), 0, (int) Math.round(Math.sin(Math.toRadians(angle)) * 14.6)), planter, false));
        }
    }

    // ---------- cuidarla ----------

    /** En qué nivel está esa sala, si el lugar queda adentro de ella. Afuera de la máquina, cero. */
    public static int stage(Level level, BlockPos pos, Room room) {
        if (level.dimension() != LEVEL) {
            return 0;
        }
        BlockPos center = centerOf(pos);
        if (!(level.getBlockEntity(console(center, room)) instanceof RoomConsoleBlockEntity console) || console.stage() == 0) {
            return 0;
        }
        BlockPos offset = pos.subtract(center);
        BlockState shape = room(room, console.stage(), offset.getX(), Math.max(0, offset.getY()), offset.getZ());
        return shape != null && shape.isAir() ? console.stage() : 0;
    }

    /** Cuánto ayuda a incubar ese lugar: la sala de antes, o el laboratorio desde el segundo nivel. */
    public static int nursery(Level level, BlockPos pos) {
        int lab = stage(level, pos, Room.LABORATORY);
        return Math.max(stage(level, pos, Room.INCUBATOR), lab < 2 ? 0 : Math.min(lab, 3));
    }

    /** Todos los niveles construidos, sumados. */
    public static int upgrades(Level level, BlockPos center) {
        int sum = 0;
        for (Room room : Room.values()) {
            sum += level.getBlockEntity(console(center, room)) instanceof RoomConsoleBlockEntity console ? console.stage() : 0;
        }
        return sum;
    }

    /** Ni en creativo: sin el núcleo no se puede salir, y detrás de las paredes no hay nada. */
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL
                && (event.getPos().equals(centerOf(event.getPos())) || event.getState().getDestroySpeed(level, event.getPos()) < 0.0F)) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.finalera.shell_hard"), true);
            }
        }
    }

    /** Si el núcleo no está, lo vuelve a armar en la época donde quedó el amonite. */
    public static TimeMachineBlockEntity rescue(MinecraftServer server, UUID ship, ServerPlayer player) {
        Fleet fleet = Fleet.get(server);
        GlobalPos place = fleet.at(ship);
        if (place == null) {
            return null;
        }
        ServerLevel inside = level(server);
        BlockPos center = center(fleet.slot(ship));
        Era era = Era.of(place.dimension());
        int farthest = era == null ? Era.values().length - 1 : era.ordinal();
        for (Era any : Era.values()) {
            if (player != null && FieldNotes.of(player).visited(any)) {
                farthest = Math.max(farthest, any.ordinal());
            }
        }
        inside.removeBlockEntity(center);
        inside.setBlock(center, ModBlocks.TIME_MACHINE.get().defaultBlockState().setValue(TimeMachineBlock.LIT, true).setValue(TimeMachineBlock.FACING, Direction.EAST), 3);
        TimeMachineBlockEntity machine = (TimeMachineBlockEntity) inside.getBlockEntity(center);
        machine.rescue();
        machine.launch(ship, era, farthest, era == null, server.overworld().getSharedSpawnPos(), place.pos());
        if (player != null) {
            player.sendSystemMessage(Component.translatable("message.finalera.rescued"));
        }
        return machine;
    }

    /** Un lugar de la sala: tanto hacia el fondo y tanto al costado, desde el medio. */
    private static BlockPos spot(BlockPos center, Room room, int stage, double ahead, double aside) {
        return point(center, room, room.radius(stage), ahead, aside);
    }

    private static BlockPos point(BlockPos center, Room room, int radius, double ahead, double aside) {
        double t = room.start + radius + ahead;
        return center.offset((int) Math.round(room.dx * t - room.dz * aside), 0, (int) Math.round(room.dz * t + room.dx * aside));
    }

    private static void put(ServerLevel level, BlockPos center, Room room, int stage, int ahead, int aside, Block block) {
        BlockPos pos = spot(center, room, stage, ahead, aside);
        if (level.isEmptyBlock(pos)) {
            level.setBlock(pos, block.defaultBlockState(), 3);
        }
    }

    /** Las plantas del corral, solo en la parte nueva. */
    private static void plant(ServerLevel level, BlockPos center, int stage) {
        Room room = Room.CORRAL;
        int radius = room.radius(stage);
        java.util.Random random = new java.util.Random(stage * 77L);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = spot(center, room, stage, x, z);
                BlockPos offset = pos.subtract(center);
                BlockState old = room(room, stage - 1, offset.getX(), 0, offset.getZ());
                double edge = Math.hypot(x, z) / radius;
                if (edge > 0.93 || old != null && old.isAir() || !level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) || Math.abs(z) < 3 && x < 0) {
                    continue;
                }
                int dice = random.nextInt(100);
                Block plant = dice < 9 ? Blocks.SHORT_GRASS : dice < 16 ? Blocks.FERN : dice < 18 ? ModBlocks.CYCAD.get() : dice < 20 ? ModBlocks.TREE_FERN.get() : null;
                if (stage > 1 && edge > 0.45 && edge < 0.82 && random.nextInt(stage == 2 ? 70 : 90) == 0) {
                    tree(level, pos, stage == 2 ? 5 : 6 + random.nextInt(4));
                } else if (plant != null) {
                    level.setBlock(pos, plant.defaultBlockState(), Voyage.QUIET);
                }
            }
        }
    }

    private static void tree(ServerLevel level, BlockPos foot, int height) {
        BlockState leaves = ModBlocks.ARAUCARIA_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = height - 3; y <= height + 1; y++) {
            int wide = y >= height ? 1 : 2;
            for (int x = -wide; x <= wide; x++) {
                for (int z = -wide; z <= wide; z++) {
                    BlockPos pos = foot.offset(x, y, z);
                    if (Math.abs(x) + Math.abs(z) <= wide + (y == height - 1 ? 1 : 0) && level.isEmptyBlock(pos)) {
                        level.setBlock(pos, leaves, Voyage.QUIET);
                    }
                }
            }
        }
        for (int y = 0; y < height; y++) {
            level.setBlock(foot.above(y), ModBlocks.ARAUCARIA_LOG.get().defaultBlockState(), Voyage.QUIET);
        }
    }

    // ---------- entrar y salir ----------

    /** El que está en el puente maneja el núcleo desde ahí. */
    public static boolean isAtHelm(net.minecraft.world.entity.player.Player player, BlockPos machine) {
        return player.level().dimension() == LEVEL && player.position().distanceTo(Lobby.dial(machine).getCenter()) < 7.0;
    }

    /** Del lado de adentro de la puerta. */
    public static Vec3 threshold(BlockPos center) {
        return Vec3.atBottomCenterOf(center.offset(6, 0, 0));
    }

    /** El dueño entra o sale, y los dinosaurios que lo están siguiendo van con él. */
    public static void cross(ServerPlayer player, ServerLevel to, Vec3 spot, float yaw) {
        List<Dinosaur> pack = player.serverLevel().getEntitiesOfClass(Dinosaur.class, player.getBoundingBox().inflate(12.0),
                pet -> player.getUUID().equals(pet.getOwnerUUID()) && !pet.isOrderedToSit() && !pet.isSleeping() && !pet.isVehicle() && !pet.isLeashed());
        player.stopRiding();
        player.setPortalCooldown();
        player.changeDimension(new DimensionTransition(to, spot, Vec3.ZERO, yaw, 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
        if (to.dimension() == LEVEL) {
            FieldNotebookItem.give(player);
        }
        for (Dinosaur pet : pack) {
            if (to.dimension() == LEVEL && pet.getBbHeight() > 7.5F) {
                player.displayClientMessage(Component.translatable("message.finalera.too_big"), true);
                continue;
            }
            Vec3 place = to.dimension() == LEVEL ? spot.add(-2.5, 0.0, 0.0) : spot.add(3.0 + pet.getBbWidth(), 0.0, 0.0);
            pet.changeDimension(new DimensionTransition(to, place, Vec3.ZERO, yaw, 0.0F, DimensionTransition.DO_NOTHING));
        }
    }

    public static void enter(ServerPlayer player, UUID ship) {
        BlockPos center = center(Fleet.get(player.server).slot(ship));
        cross(player, level(player.server), threshold(center), 90.0F);
    }

    /** Sale por la puerta del amonite. Falso si la máquina está en medio de un viaje. */
    public static boolean leave(ServerPlayer player) {
        TimeMachineBlockEntity machine = player.serverLevel().getBlockEntity(centerOf(player.blockPosition())) instanceof TimeMachineBlockEntity found ? found : null;
        GlobalPos ship = machine == null ? null : Fleet.get(player.server).at(machine.ship());
        ServerLevel outside = ship == null ? null : player.server.getLevel(ship.dimension());
        if (outside == null || machine.isInTransit()) {
            player.displayClientMessage(Component.translatable("message.finalera.door_closed"), true);
            return false;
        }
        cross(player, outside, Shell.threshold(ship.pos()), -90.0F);
        return true;
    }

    /** Adentro la vida sigue aunque el jugador esté afuera: se cocina, se incuba y crecen los animales. */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel inside = level(server);
        if (inside == null || server.getTickCount() % 100 != 0) {
            return;
        }
        Fleet fleet = Fleet.get(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID ship = fleet.shipOf(player.getUUID());
            if (ship != null) {
                BlockPos middle = center(fleet.slot(ship)).offset(-40, 0, 0);
                inside.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(middle), 8, middle);
                inside.resetEmptyTime();
            }
            UUID aboard = player.level() == inside ? fleet.tenant(slot(player.blockPosition())) : null;
            if (aboard != null && machine(server, aboard) == null) {
                rescue(server, aboard, player);
            }
            if (player.level() == inside && player.getY() < FLOOR - 32) {
                Vec3 back = threshold(centerOf(player.blockPosition()));
                player.resetFallDistance();
                player.connection.teleport(back.x, back.y, back.z, 90.0F, 0.0F);
            }
        }
    }

    /** Nada nace solo adentro, aunque el aire sea el de la época. */
    public static void onSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == LEVEL) {
            event.setCanceled(true);
        }
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().dimension() != LEVEL || event.getLevel().isClientSide) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof LightningBolt bolt) {
            bolt.setVisualOnly(true);
        } else if (event.loadedFromDisk() && entity.getTags().contains(Lookout.MIRROR)) {
            event.setCanceled(true);
        }
    }

    private Interior() {
    }
}
