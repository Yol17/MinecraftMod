package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Separa lo que puso el jugador, que viaja, del paisaje, que se queda en su época. Todas las posiciones son relativas al núcleo. */
public record Cargo(Map<BlockPos, BlockState> pieces, Set<BlockPos> ground, Set<BlockPos> hollow, Set<BlockPos> columns) {
    /** Alrededor de lo construido, cuánto terreno se empareja en la llegada. */
    private static final int MARGIN = 2;

    /** Con tracked, todo lo que puso un jugador está anotado. Las máquinas de antes no anotaban: ahí un tronco sin hojas cuenta como construido. */
    public static Cargo of(ServerLevel level, Bubble bubble, LongSet placed, boolean tracked) {
        BoundingBox box = bubble.box();
        Map<BlockPos, BlockState> pieces = new HashMap<>();
        Set<BlockPos> liquid = new HashSet<>();
        Set<BlockPos> logs = new HashSet<>();
        Map<BlockPos, BlockState> nature = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            BlockPos offset = pos.subtract(bubble.core());
            if (state.getBlock() instanceof LiquidBlock) {
                if (state.getFluidState().isSource()) {
                    liquid.add(offset);
                }
            } else if (!isNatural(state) || placed.contains(offset.asLong())) {
                pieces.put(offset, state);
            } else {
                nature.put(offset, state);
                if (!tracked && state.is(BlockTags.LOGS)) {
                    logs.add(offset);
                }
            }
        }
        for (Set<BlockPos> trunk : groups(logs)) {
            if (trunk.stream().noneMatch(log -> BlockPos.betweenClosedStream(log.offset(-1, -1, -1), log.offset(1, 1, 1))
                    .map(near -> level.getBlockState(bubble.core().offset(near))).anyMatch(state -> state.is(BlockTags.LEAVES) || state.is(ModBlocks.PALM_CROWN.get())))) {
                trunk.forEach(log -> pieces.put(log, nature.remove(log)));
            }
        }
        // El agua viaja solo si está contenida por algo construido: una pileta sí, un charco no.
        boolean leaked = true;
        while (leaked) {
            leaked = liquid.removeIf(pos -> List.of(Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST).stream()
                    .map(pos::relative).anyMatch(near -> !liquid.contains(near) && !pieces.containsKey(near)));
        }
        liquid.forEach(pos -> pieces.put(pos, level.getBlockState(bubble.core().offset(pos))));

        Set<BlockPos> ground = new HashSet<>();
        Set<BlockPos> hollow = new HashSet<>();
        Set<BlockPos> columns = new HashSet<>();
        Map<BlockPos, TreeSet<Integer>> heights = new HashMap<>();
        pieces.keySet().forEach(pos -> heights.computeIfAbsent(pos.atY(0), key -> new TreeSet<>()).add(pos.getY()));
        heights.forEach((column, built) -> {
            for (int y = 0; y < built.last(); y++) {
                // Lo construido sobre una lomita necesita la misma lomita, pero hecha con el suelo de allá.
                BlockState state = nature.get(column.atY(y));
                if (state != null && Landing.isGround(state)) {
                    ground.add(column.atY(y));
                }
            }
            for (int y = built.first() + 1; y < Math.min(0, built.last()); y++) {
                // Un sótano sigue hueco.
                BlockState state = nature.get(column.atY(y));
                if (!built.contains(y) && (state == null || !Landing.isGround(state))) {
                    hollow.add(column.atY(y));
                }
            }
            for (int dx = -MARGIN; dx <= MARGIN; dx++) {
                for (int dz = -MARGIN; dz <= MARGIN; dz++) {
                    columns.add(column.offset(dx, 0, dz));
                }
            }
        });
        return new Cargo(pieces, ground, hollow, columns);
    }

    /** Grupos de bloques que se tocan, aunque sea por una esquina. */
    private static List<Set<BlockPos>> groups(Set<BlockPos> all) {
        List<Set<BlockPos>> groups = new java.util.ArrayList<>();
        Set<BlockPos> pending = new HashSet<>(all);
        while (!pending.isEmpty()) {
            BlockPos first = pending.iterator().next();
            pending.remove(first);
            Set<BlockPos> group = new HashSet<>();
            ArrayDeque<BlockPos> edge = new ArrayDeque<>(List.of(first));
            while (!edge.isEmpty()) {
                BlockPos pos = edge.poll();
                group.add(pos);
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                    if (pending.remove(near)) {
                        edge.add(near.immutable());
                    }
                }
            }
            groups.add(group);
        }
        return groups;
    }

    /** Cosas que el mundo pone solo. Si las puso un jugador, tienen que estar anotadas para viajar. */
    public static boolean isNatural(BlockState state) {
        Block block = state.getBlock();
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.LOGS) || state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.is(Tags.Blocks.GRAVELS) || state.is(Tags.Blocks.ORES)
                || state.is(BlockTags.LEAVES) && !(block instanceof LeavesBlock && state.getValue(LeavesBlock.PERSISTENT))
                || block instanceof BushBlock && !(block instanceof CropBlock) && !(block instanceof StemBlock) || block instanceof GrowingPlantBlock
                || state.is(Blocks.SANDSTONE) || state.is(Blocks.CLAY) || state.is(Blocks.CALCITE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.BONE_BLOCK)
                || state.is(Blocks.SUSPICIOUS_SAND) || state.is(Blocks.SUSPICIOUS_GRAVEL) || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.VINE) || state.is(Blocks.SUGAR_CANE)
                || state.is(ModBlocks.CALAMITES.get()) || state.is(ModBlocks.PSARONIUS_TRUNK.get()) || state.is(ModBlocks.PALM_TRUNK.get())
                || state.is(ModBlocks.GYPSUM.get()) || state.is(ModBlocks.SULFUR.get()) || state.is(Blocks.BASALT) || state.is(Blocks.SMOOTH_BASALT)
                || state.is(ModBlocks.PETRIFIED_LOG.get()) || state.is(ModBlocks.COQUINA.get()) || state.is(ModBlocks.NEST.get()) || state.is(ModBlocks.RIFT.get());
    }

    /** Lo que hay que seguir recordando como puesto por un jugador. */
    public LongOpenHashSet memory() {
        LongOpenHashSet memory = new LongOpenHashSet();
        pieces.forEach((pos, state) -> {
            if (isNatural(state)) {
                memory.add(pos.asLong());
            }
        });
        return memory;
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (isNatural(event.getPlacedBlock())) {
            note(event, true);
        }
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        note(event, false);
    }

    private static void note(BlockEvent event, boolean placed) {
        if (event.getLevel() instanceof ServerLevel level) {
            GlobalPos near = Fleet.get(level.getServer()).near(level.dimension(), event.getPos());
            if (near != null && level.getBlockEntity(near.pos()) instanceof TimeMachineBlockEntity machine) {
                machine.remember(event.getPos(), placed);
            }
        }
    }
}
