package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.entity.FallingTree;
import io.github.yol17.finalera.entity.FallingTree.Piece;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** En una tormenta fuerte, muy de vez en cuando, se cae un árbol. Solo uno natural entero, y solo si donde va a caer no hay nada hecho por nadie. */
public final class TreeFall {
    private static final int MOST_LOGS = 320;
    /** Uno cada tantos intentos, y hay un intento cada diez segundos. */
    private static final int ODDS = 40;

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 200 != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Era era = Era.of(level.dimension());
        if (era == null || !PaleoMap.covers(era) || !level.isThundering() || level.random.nextInt(ODDS) != 0) {
            return;
        }
        int tried = 0;
        for (int i = 0; i < 160 && tried < 14; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double far = 20.0 + level.random.nextDouble() * 24.0;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            if (level.getBlockState(top).is(BlockTags.LOGS)) {
                // Pocos troncos por vez: si ninguno sirve, será la próxima.
                tried++;
                if (start(level, top) != null) {
                    return;
                }
            }
        }
    }

    /** Empieza a caer el árbol de ese tronco, o nulo si no se puede. */
    public static FallingTree start(ServerLevel level, BlockPos log) {
        BlockPos foot = foot(level, log);
        List<Piece> pieces = tree(level, foot);
        if (pieces == null) {
            return null;
        }
        double first = level.random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < 8; i++) {
            double way = first + i * Math.PI / 4.0;
            if (isFree(level, foot, pieces, way)) {
                FallingTree falling = ModEntities.FALLING_TREE.get().create(level);
                falling.setUp(pieces, way);
                falling.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0.0F, 0.0F);
                level.addFreshEntity(falling);
                return falling;
            }
        }
        return null;
    }

    /** Dónde se quiebra: un bloque por arriba de las raíces, que quedan en el suelo con el tocón. */
    public static BlockPos foot(ServerLevel level, BlockPos log) {
        BlockPos foot = log;
        while (level.getBlockState(foot.below()).is(BlockTags.LOGS) && log.getY() - foot.getY() < 60) {
            foot = foot.below();
            int earth = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState next = level.getBlockState(foot.relative(side));
                earth += next.isSolid() && !next.is(BlockTags.LOGS) && !next.is(BlockTags.LEAVES) ? 1 : 0;
            }
            if (earth > 0) {
                // Ya está adentro de la tierra.
                return foot.above(2);
            }
        }
        return foot.above();
    }

    /** El árbol entero contado desde el pie, sin el primer bloque, que queda de tocón. Nulo si no es un árbol natural suelto. */
    public static List<Piece> tree(ServerLevel level, BlockPos foot) {
        if (!level.getBlockState(foot).is(BlockTags.LOGS)) {
            return null;
        }
        Set<BlockPos> logs = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(foot);
        logs.add(foot);
        int top = foot.getY();
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            top = Math.max(top, at.getY());
            for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (logs.contains(near)) {
                    continue;
                }
                BlockState state = level.getBlockState(near);
                if (!isWild(state) || PlayerBuilt.isBuilt(level, near)) {
                    return null;
                }
                if (state.is(BlockTags.LOGS) && near.getY() > foot.getY()) {
                    BlockPos found = near.immutable();
                    int aside = Math.max(Math.abs(found.getX() - foot.getX()), Math.abs(found.getZ() - foot.getZ()));
                    // En el bosque tupido las ramas se tocan: el tronco de al lado, y lo que cuelga de él, no es de este árbol.
                    if (aside > 6 || aside > 1 && level.getBlockState(found.atY(foot.getY() + 1)).is(BlockTags.LOGS)) {
                        continue;
                    }
                    if (logs.size() >= MOST_LOGS) {
                        return null;
                    }
                    logs.add(found);
                    next.add(found);
                }
            }
        }
        if (top - foot.getY() < 7) {
            return null;
        }
        Map<BlockPos, Integer> leaves = new HashMap<>();
        for (BlockPos log : logs) {
            next.add(log);
        }
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            int steps = leaves.getOrDefault(at, 0);
            if (steps >= 4 || leaves.size() > 900) {
                continue;
            }
            for (Direction side : Direction.values()) {
                BlockPos near = at.relative(side);
                BlockState state = level.getBlockState(near);
                if (state.is(BlockTags.LEAVES) && !leaves.containsKey(near)) {
                    if (state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT)) {
                        return null;
                    }
                    leaves.put(near, steps + 1);
                    next.add(near);
                }
            }
        }
        // Sin hojas puede ser un poste o el marco de una casa.
        if (leaves.size() < 12) {
            return null;
        }
        List<Piece> pieces = new ArrayList<>();
        for (BlockPos log : logs) {
            if (log.getY() > foot.getY()) {
                pieces.add(new Piece(log.subtract(foot), level.getBlockState(log)));
            }
        }
        for (BlockPos leaf : leaves.keySet()) {
            pieces.add(new Piece(leaf.subtract(foot), level.getBlockState(leaf)));
        }
        return pieces;
    }

    /** Algo que puede estar ahí sin que lo haya puesto nadie. */
    private static boolean isWild(BlockState state) {
        return state.isAir() || state.is(BlockTags.LOGS) && !state.is(BlockTags.PLANKS) || state.is(BlockTags.LEAVES) || state.getBlock() instanceof BushBlock || !state.getFluidState().isEmpty() && state.canBeReplaced()
                || state.canBeReplaced() || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.VINE) || GroundLayerBlock.isPastGround(state) || state.is(ModTags.NATURAL_GROUND) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.MOSS_BLOCK)
                || state.getBlock().builtInRegistryHolder().key().location().getNamespace().equals("finalera") && !state.isSolid() && !state.hasBlockEntity() && !(state.getBlock() instanceof net.minecraft.world.level.block.BaseTorchBlock);
    }

    private static int tall(List<Piece> pieces) {
        int tall = 0;
        for (Piece piece : pieces) {
            tall = Math.max(tall, piece.at().getY());
        }
        return tall;
    }

    private static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        while (pos.getY() > level.getMinBuildHeight() + 1) {
            BlockState state = level.getBlockState(pos.move(0, -1, 0));
            if (state.isSolid() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
                break;
            }
        }
        return pos.getY() + 1;
    }

    /** Nadie cerca, nada construido ni a los costados, y el suelo más o menos parejo. */
    public static boolean isFree(ServerLevel level, BlockPos foot, List<Piece> pieces, double way) {
        int tall = tall(pieces);
        Vec3 from = Vec3.atBottomCenterOf(foot);
        Vec3 to = from.add(Math.cos(way) * (tall + 4), 0.0, Math.sin(way) * (tall + 4));
        if (!level.getEntitiesOfClass(Player.class, new AABB(from, to).inflate(9.0, 40.0, 9.0), player -> !player.isSpectator()).isEmpty() || Sights.isNear(level, foot, 12)) {
            return false;
        }
        for (TitanField field : TitanSites.fields(level)) {
            if (Math.min(field.far(from.x, from.z), field.far(to.x, to.z)) < field.end() + 20.0) {
                return false;
            }
        }
        Era era = Era.of(level.dimension());
        if (era != null && io.github.yol17.finalera.ship.Sources.get(level.getServer()).near(era, foot, 70) != null || io.github.yol17.finalera.ship.Fleet.get(level.getServer()).isTaken(level.dimension(), foot, null)) {
            return false;
        }
        int last = foot.getY();
        for (int i = 0; i <= tall + 4; i++) {
            for (int side = -5; side <= 5; side++) {
                int x = (int) Math.floor(from.x + Math.cos(way) * i - Math.sin(way) * side);
                int z = (int) Math.floor(from.z + Math.sin(way) * i + Math.cos(way) * side);
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    return false;
                }
                int ground = ground(level, x, z);
                if (side == 0) {
                    if (Math.abs(ground - last) > 3 || Math.abs(ground - foot.getY()) > 7) {
                        return false;
                    }
                    last = ground;
                }
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                for (int y = ground - 2; y < Math.max(ground, foot.getY()) + Math.min(tall, 14); y++) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!isWild(state) || state.hasBlockEntity() || PlayerBuilt.isBuilt(level, pos)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Saca el árbol del mundo, si sigue igual que cuando empezó a crujir. */
    public static boolean lift(ServerLevel level, BlockPos foot, List<Piece> pieces) {
        for (Piece piece : pieces) {
            if (piece.state().is(BlockTags.LOGS) && !level.getBlockState(foot.offset(piece.at())).is(piece.state().getBlock())) {
                return false;
            }
        }
        for (Piece piece : pieces) {
            BlockPos pos = foot.offset(piece.at());
            if (level.getBlockState(pos).is(piece.state().getBlock())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        return true;
    }

    /** Deja el tronco acostado siguiendo el suelo. Solo ocupa lugares vacíos, con plantas o con hojas. */
    public static int land(ServerLevel level, BlockPos foot, List<Piece> pieces, double way) {
        int tall = tall(pieces);
        Direction.Axis axis = Math.abs(Math.cos(way)) > Math.abs(Math.sin(way)) ? Direction.Axis.X : Direction.Axis.Z;
        int laid = 0;
        int before = Integer.MIN_VALUE;
        Map<Integer, List<BlockState>> floors = new HashMap<>();
        for (Piece piece : pieces) {
            if (piece.state().is(BlockTags.LOGS) && Math.abs(piece.at().getX()) <= 1 && Math.abs(piece.at().getZ()) <= 1) {
                floors.computeIfAbsent(piece.at().getY(), any -> new ArrayList<>()).add(piece.state());
            }
        }
        for (int i = 1; i <= tall; i++) {
            List<BlockState> floor = floors.get(i);
            if (floor == null) {
                continue;
            }
            int wide = floor.size() >= 4 ? 2 : 1;
            int x = (int) Math.floor(foot.getX() + 0.5 + Math.cos(way) * (i + 1));
            int z = (int) Math.floor(foot.getZ() + 0.5 + Math.sin(way) * (i + 1));
            int ground = ground(level, x, z);
            // Los troncos no se quiebran en cada pozo: de un bloque al otro cambia uno a lo sumo.
            ground = before == Integer.MIN_VALUE ? ground : Math.clamp(ground, before - 1, before + 1);
            before = ground;
            BlockState log = floor.getFirst();
            log = log.hasProperty(RotatedPillarBlock.AXIS) ? log.setValue(RotatedPillarBlock.AXIS, axis) : log;
            for (int a = 0; a < wide; a++) {
                for (int y = 0; y < wide; y++) {
                    BlockPos pos = new BlockPos(x + (axis == Direction.Axis.Z ? a : 0), ground + y, z + (axis == Direction.Axis.X ? a : 0));
                    BlockState old = level.getBlockState(pos);
                    if ((old.isAir() || old.canBeReplaced() || old.getBlock() instanceof BushBlock || old.is(BlockTags.LEAVES)) && level.getEntitiesOfClass(Player.class, new AABB(pos)).isEmpty()) {
                        level.setBlock(pos, log, Block.UPDATE_ALL);
                        laid++;
                    }
                }
            }
        }
        return laid;
    }

    private TreeFall() {
    }
}
