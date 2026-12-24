package io.github.yol17.finalera.ship;

import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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
                    if (fleet.isTaken(level.dimension(), spot, ship) || level.dimension() == Level.OVERWORLD && isBuilt(level, spot, half + 2)) {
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
                        best = spot.atY(Math.max(heights[12] + 1, level.getSeaLevel()));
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

    private static boolean isGround(BlockState state) {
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
    private static void shoo(ServerLevel level, Bubble bubble) {
        BlockPos core = bubble.core();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bubble.area().inflate(1.0))) {
            double away = bubble.half() + 3.0 + mob.getBbWidth();
            boolean alongX = Math.abs(mob.getX() - core.getX()) > Math.abs(mob.getZ() - core.getZ());
            double x = alongX ? core.getX() + 0.5 + (mob.getX() < core.getX() ? -away : away) : mob.getX();
            double z = alongX ? mob.getZ() : core.getZ() + 0.5 + (mob.getZ() < core.getZ() ? -away : away);
            mob.moveTo(x, ground(level, Mth.floor(x), Mth.floor(z)).getY() + 1.0, z);
        }
    }

    /** Saca los árboles de encima y rellena abajo, para que la base no quede flotando. */
    public static void clear(ServerLevel level, Bubble bubble) {
        shoo(level, bubble);
        BlockPos core = bubble.core();
        int reach = bubble.half() + 2;
        BlockState filling = level.getBlockState(ground(level, core.getX(), core.getZ()));
        if (!filling.is(BlockTags.DIRT) && !filling.is(BlockTags.BASE_STONE_OVERWORLD)) {
            filling = Blocks.DIRT.defaultBlockState();
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                boolean inside = Math.max(Math.abs(dx), Math.abs(dz)) <= bubble.half();
                for (int dy = 40; dy >= 0; dy--) {
                    BlockState state = level.getBlockState(pos.setWithOffset(core, dx, dy, dz));
                    if (!state.isAir() && (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || inside && dy <= bubble.up())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET);
                    }
                }
                for (int dy = bubble.down() + 1; inside && dy <= bubble.down() + 12; dy++) {
                    BlockState state = level.getBlockState(pos.setWithOffset(core, dx, -dy, dz));
                    if (state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP) && !state.is(BlockTags.LOGS)) {
                        break;
                    }
                    level.setBlock(pos, filling, Voyage.QUIET);
                }
            }
        }
    }

    private Landing() {
    }
}
