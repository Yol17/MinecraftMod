package io.github.yol17.finalera.ship;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.StemBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

/** Elige y prepara un lugar parejo para que baje la máquina. */
public final class Landing {
    private static final int SEARCH = 32;
    private static final int CHUNKS = 4;

    /** Pide los chunks de la zona sin frenar el juego. */
    public static void load(ServerLevel level, BlockPos near) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(near), CHUNKS, near);
    }

    /** Con hasChunk no alcanza: dice que sí apenas se lo pide, aunque falte generarlo, y el juego se congela. */
    public static boolean isLoaded(ServerLevel level, BlockPos near) {
        for (int x = -CHUNKS + 1; x < CHUNKS; x++) {
            for (int z = -CHUNKS + 1; z < CHUNKS; z++) {
                if (level.getChunkSource().getChunkNow((near.getX() >> 4) + x, (near.getZ() >> 4) + z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Dónde queda el núcleo: el lugar más plano y seco de los alrededores. */
    public static BlockPos find(ServerLevel level, BlockPos near, int half, UUID ship) {
        Fleet fleet = Fleet.get(level.getServer());
        BlockPos best = null;
        double least = Double.MAX_VALUE;
        for (int widen = 0; best == null && widen < 12; widen++) {
            BlockPos center = near.offset(widen * 64, 0, 0);
            for (int dx = -SEARCH; dx <= SEARCH; dx += 8) {
                for (int dz = -SEARCH; dz <= SEARCH; dz += 8) {
                    BlockPos spot = center.offset(dx, 0, dz);
                    if (fleet.isTaken(level.dimension(), spot, ship) || level.dimension() == Level.OVERWORLD && isBuilt(level, spot, half + 2)
                            || widen < 8 && io.github.yol17.finalera.world.Sights.isNear(level, spot, half + 6)) {
                        continue;
                    }
                    int[] heights = new int[25];
                    int wet = 0;
                    for (int i = 0; i < 25; i++) {
                        BlockPos ground = ground(level, spot.getX() + (i % 5 - 2) * half / 2, spot.getZ() + (i / 5 - 2) * half / 2);
                        heights[i] = ground.getY();
                        wet += level.getFluidState(ground.above()).isEmpty() ? 0 : 1;
                    }
                    Arrays.sort(heights);
                    double cost = heights[24] - heights[0] + (heights[20] - heights[4]) * 2.0 + wet * 1.5 + Math.hypot(dx, dz) / 16.0;
                    if (cost < least) {
                        least = cost;
                        best = spot.atY(wet > 0 ? Math.max(heights[12] + 1, level.getSeaLevel()) : heights[12] + 1);
                    }
                }
            }
        }
        if (best == null) {
            best = near.atY(Math.max(ground(level, near.getX(), near.getZ()).getY() + 1, level.getSeaLevel()));
        }
        return best;
    }

    /** El último bloque de suelo, sin contar árboles, plantas ni agua. */
    public static BlockPos ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
        while (pos.getY() > level.getMinBuildHeight() + 1 && !isGround(level.getBlockState(pos))) {
            pos.move(0, -1, 0);
        }
        return pos.immutable();
    }

    static boolean isGround(BlockState state) {
        return state.isSolid() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.canBeReplaced();
    }

    /** En el presente puede haber una casa: ahí no se baja. */
    private static boolean isBuilt(ServerLevel level, BlockPos center, int reach) {
        for (int dx = -reach; dx <= reach; dx += 2) {
            for (int dz = -reach; dz <= reach; dz += 2) {
                BlockState top = level.getBlockState(ground(level, center.getX() + dx, center.getZ() + dz));
                if (!top.is(BlockTags.DIRT) && !top.is(BlockTags.SAND) && !top.is(BlockTags.BASE_STONE_OVERWORLD) && !top.is(BlockTags.TERRACOTTA)
                        && !top.is(BlockTags.ICE) && !top.is(BlockTags.SNOW) && !top.is(Tags.Blocks.GRAVELS) && !top.is(Tags.Blocks.SANDSTONE_BLOCKS)
                        && !top.is(Tags.Blocks.ORES) && !top.is(Blocks.CLAY) && !top.is(Blocks.CALCITE) && !top.is(Blocks.BEDROCK)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Los animales que ya estaban ahí se corren para afuera, o quedarían metidos en las paredes. */
    static void shoo(ServerLevel level, Bubble bubble) {
        BlockPos core = bubble.core();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bubble.area().inflate(1.0))) {
            double away = bubble.half() + 3.0 + mob.getBbWidth();
            boolean alongX = Math.abs(mob.getX() - core.getX()) > Math.abs(mob.getZ() - core.getZ());
            double x = alongX ? core.getX() + 0.5 + (mob.getX() < core.getX() ? -away : away) : mob.getX();
            double z = alongX ? mob.getZ() : core.getZ() + 0.5 + (mob.getZ() < core.getZ() ? -away : away);
            mob.moveTo(x, ground(level, Mth.floor(x), Mth.floor(z)).getY() + 1.0, z);
        }
    }

    /** Dónde queda el núcleo de la concha grande: la concha se extiende hacia atrás, así que lo parejo se busca ahí. */
    public static BlockPos site(ServerLevel level, BlockPos near, UUID ship) {
        return find(level, near.offset(-10, 0, 0), 13, ship).offset(10, 0, 0);
    }

    /** Empareja lo que pisa la concha y el camino de la boca. Con cuidado, no toca nada de alrededor. Devuelve qué suelo hay. */
    public static BlockState prepare(ServerLevel level, BlockPos core, Set<BlockPos> footprint, boolean careful) {
        Bubble around = new Bubble(core.offset(-10, 0, 0), 16);
        shoo(level, around);
        Set<BlockPos> columns = new HashSet<>(footprint);
        if (!careful) {
            BlockPos.betweenClosed(5, 0, -5, 14, 0, 5).forEach(pos -> {
                if (Math.abs(pos.getZ()) < 6 - (pos.getX() - 5) / 3) {
                    columns.add(pos.immutable());
                }
            });
        }
        return level(level, core, columns, 26, !careful);
    }

    /** Un tronco de un árbol y no de una casa: en algún lado toca hojas que nacieron solas. */
    static boolean isTree(ServerLevel level, BlockPos start) {
        ArrayDeque<BlockPos> edge = new ArrayDeque<>(Set.of(start));
        Set<BlockPos> seen = new HashSet<>(edge);
        while (!edge.isEmpty() && seen.size() < 600) {
            BlockPos pos = edge.poll();
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(near);
                if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT) || state.is(ModBlocks.PALM_CROWN.get()) || state.is(ModBlocks.PSARONIUS_CROWN.get())) {
                    return true;
                }
                if (state.is(BlockTags.LOGS) && seen.add(near.immutable())) {
                    edge.add(near.immutable());
                }
            }
        }
        return false;
    }

    /** Prepara toda la zona de la casita. */
    public static void clear(ServerLevel level, Bubble bubble) {
        shoo(level, bubble);
        Set<BlockPos> columns = new HashSet<>();
        int reach = bubble.half() + 1;
        BlockPos.betweenClosed(-reach, 0, -reach, reach, 0, reach).forEach(pos -> columns.add(pos.immutable()));
        // Delante de la puerta queda un claro: se sale sin chocar con un árbol y por la ventana se ve lejos.
        BlockPos.betweenClosed(reach, 0, -5, reach + 9, 0, 5).forEach(pos -> {
            if (Math.abs(pos.getZ()) < 6 - (pos.getX() - reach) / 3) {
                columns.add(pos.immutable());
            }
        });
        level(level, bubble.core(), columns, bubble.up());
    }

    /** Empareja esas columnas a la altura del piso, con el suelo del lugar. El resto del terreno no lo toca. Devuelve qué suelo usó. */
    static BlockState level(ServerLevel level, BlockPos core, Set<BlockPos> columns, int up) {
        return level(level, core, columns, up, true);
    }

    private static BlockState level(ServerLevel level, BlockPos core, Set<BlockPos> columns, int up, boolean slope) {
        BlockState top = level.getBlockState(ground(level, core.getX(), core.getZ()));
        BlockState below = top.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : top;
        if (!isNatural(top)) {
            top = below = Blocks.DIRT.defaultBlockState();
        }
        Set<BlockPos> trunks = new HashSet<>();
        for (BlockPos column : columns) {
            BlockPos floor = core.offset(column);
            boolean cut = false;
            for (int dy = 40; dy >= 0; dy--) {
                BlockPos pos = floor.above(dy);
                BlockState state = level.getBlockState(pos);
                if (isTrunk(state)) {
                    trunks.add(pos);
                } else if (!state.isAir() && (dy <= up || state.is(BlockTags.LEAVES))) {
                    cut |= isGround(state);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET);
                }
            }
            BlockPos surface = floor.below();
            // Un tronco que nace justo ahí se va a caer con el resto del árbol.
            if (cut || isTrunk(level.getBlockState(surface)) || !level.getBlockState(surface).isFaceSturdy(level, surface, Direction.UP)) {
                level.setBlock(surface, top, Voyage.QUIET);
            }
            for (int dy = 2; dy <= 14; dy++) {
                BlockPos pos = floor.below(dy);
                BlockState state = level.getBlockState(pos);
                if (state.isFaceSturdy(level, pos, Direction.UP) && !state.is(BlockTags.LOGS)) {
                    break;
                }
                level.setBlock(pos, below, Voyage.QUIET);
            }
        }
        if (slope) {
            slope(level, core, columns, top, below, trunks);
        }
        fell(level, trunks);
        return top;
    }

    /** Alrededor el terreno baja o sube de a un bloque, en vez de quedar un pozo con paredes. */
    private static void slope(ServerLevel level, BlockPos core, Set<BlockPos> columns, BlockState top, BlockState below, Set<BlockPos> trunks) {
        Set<BlockPos> done = new HashSet<>(columns);
        Set<BlockPos> edge = columns;
        for (int step = 1; step <= 5; step++) {
            Set<BlockPos> next = new HashSet<>();
            for (BlockPos column : edge) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos near = column.relative(side);
                    if (done.add(near)) {
                        next.add(near);
                    }
                }
            }
            for (BlockPos column : next) {
                BlockPos ground = ground(level, core.getX() + column.getX(), core.getZ() + column.getZ());
                int highest = core.getY() - 1 + step;
                int lowest = core.getY() - 1 - step;
                if (ground.getY() > highest && ground.getY() < highest + 24) {
                    for (int y = ground.getY() + 2; y > highest; y--) {
                        BlockState state = level.getBlockState(ground.atY(y));
                        if (isTrunk(state)) {
                            trunks.add(ground.atY(y));
                        } else if (!state.isAir()) {
                            level.setBlock(ground.atY(y), Blocks.AIR.defaultBlockState(), Voyage.QUIET);
                        }
                    }
                    level.setBlock(ground.atY(highest), top, Voyage.QUIET);
                } else if (ground.getY() < lowest && ground.getY() > lowest - 10 && level.getFluidState(ground.above()).isEmpty()) {
                    for (int y = ground.getY(); y <= lowest; y++) {
                        level.setBlock(ground.atY(y), y == lowest ? top : below, Voyage.QUIET);
                    }
                }
            }
            edge = next;
        }
    }

    private static boolean isTrunk(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(ModBlocks.CALAMITES.get()) || state.is(ModBlocks.PALM_CROWN.get()) || state.is(ModBlocks.PSARONIUS_CROWN.get());
    }

    /** Voltea el árbol entero, no solo la parte que molesta. Las hojas que quedan sin tronco se caen solas. */
    private static void fell(ServerLevel level, Set<BlockPos> trunks) {
        ArrayDeque<BlockPos> edge = new ArrayDeque<>(trunks);
        Set<BlockPos> seen = new HashSet<>(trunks);
        Set<BlockPos> leaves = new HashSet<>();
        while (!edge.isEmpty() && seen.size() < 3000) {
            BlockPos pos = edge.poll();
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!seen.contains(near) && isTrunk(level.getBlockState(near))) {
                    seen.add(near.immutable());
                    edge.add(near.immutable());
                }
            }
        }
        seen.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET));
        seen.forEach(pos -> BlockPos.betweenClosedStream(pos.offset(-3, -3, -3), pos.offset(3, 3, 3))
                .filter(near -> level.getBlockState(near).getBlock() instanceof LeavesBlock).forEach(near -> leaves.add(near.immutable())));
        leaves.forEach(pos -> level.scheduleTick(pos, level.getBlockState(pos).getBlock(), 1 + level.random.nextInt(20)));
    }

    /** Cosas que el mundo pone solo. */
    static boolean isNatural(BlockState state) {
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

    private Landing() {
    }
}
