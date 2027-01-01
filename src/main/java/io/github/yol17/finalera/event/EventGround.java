package io.github.yol17.finalera.event;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.world.ModBiomes;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

/** Lo que los eventos miran del terreno: qué construyó un jugador, dónde está el suelo y qué tapa a alguien. */
public final class EventGround {
    public enum Cover {
        /** A cielo abierto: el viento empuja. */
        OPEN,
        /** Bajo los árboles: no hay viento, pero caen ramas. */
        TREES,
        /** Cueva, techo o tronco hueco: a salvo. */
        ROOF
    }

    public static boolean isLoaded(ServerLevel level, int x, int z) {
        return level.hasChunk(x >> 4, z >> 4);
    }

    // ---------- lo construido ----------

    /** Cosas que no están en el paisaje de esa época. Sirve para lo que se construyó antes de que el juego empezara a anotarlo. */
    public static boolean isCrafted(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        var block = state.getBlock();
        return state.is(BlockTags.PLANKS) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.BEDS) || state.is(BlockTags.WOOL) || state.is(BlockTags.FENCES)
                || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS) || state.is(BlockTags.ALL_SIGNS) || state.is(BlockTags.CROPS) || state.is(BlockTags.RAILS)
                || state.is(Tags.Blocks.GLASS_BLOCKS) || block instanceof TorchBlock || block instanceof LadderBlock || block instanceof LanternBlock
                || block instanceof BaseEntityBlock && !(block instanceof BrushableBlock) && !BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(FinalEra.MOD_ID);
    }

    public static boolean isBuilt(ServerLevel level, BlockPos pos) {
        return PlayerBuilt.isBuilt(level, pos) || isCrafted(level.getBlockState(pos));
    }

    /** Si hay algo construido a esa distancia o menos, a lo largo del suelo y hasta "high" bloques más arriba o más abajo. */
    public static boolean isBuiltNear(ServerLevel level, BlockPos center, int reach, int high) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = center.getX() - reach >> 4; cx <= center.getX() + reach >> 4; cx++) {
            for (int cz = center.getZ() - reach >> 4; cz <= center.getZ() + reach >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                if (chunk.hasData(ModAttachments.PLAYER_BUILT)) {
                    for (LongIterator all = chunk.getData(ModAttachments.PLAYER_BUILT).iterator(); all.hasNext(); ) {
                        pos.set(all.nextLong());
                        if (isIn(pos, center, reach, high) && !chunk.getBlockState(pos).isAir()) {
                            return true;
                        }
                    }
                }
                for (int i = Math.max(0, chunk.getSectionIndex(Math.max(center.getY() - high, level.getMinBuildHeight()))); i < chunk.getSectionsCount(); i++) {
                    int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
                    if (bottom > center.getY() + high) {
                        break;
                    }
                    LevelChunkSection section = chunk.getSection(i);
                    if (section.hasOnlyAir() || !section.maybeHas(EventGround::isCrafted)) {
                        continue;
                    }
                    for (int at = 0; at < 4096; at++) {
                        pos.set((cx << 4) + (at & 15), bottom + (at >> 8), (cz << 4) + (at >> 4 & 15));
                        if (isIn(pos, center, reach, high) && isCrafted(section.getBlockState(at & 15, at >> 8, at >> 4 & 15))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean isIn(BlockPos pos, BlockPos center, int reach, int high) {
        int dx = pos.getX() - center.getX();
        int dz = pos.getZ() - center.getZ();
        return dx * dx + dz * dz <= reach * reach && Math.abs(pos.getY() - center.getY()) <= high;
    }

    // ---------- el suelo ----------

    /** El último bloque de suelo, sin árboles, plantas ni agua; nulo si ese lugar no está cargado. */
    public static BlockPos ground(ServerLevel level, int x, int z) {
        return isLoaded(level, x, z) ? Landing.ground(level, x, z) : null;
    }

    /** Roca o tierra del lugar, que nadie puso. */
    public static boolean isNatural(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // El suelo seco de 305 es casi todo barro compactado.
        return (state.is(ModTags.NATURAL_GROUND) || state.is(Blocks.PACKED_MUD)) && !PlayerBuilt.isBuilt(level, pos);
    }

    public static boolean isWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** Madera o copa de un árbol, o una caña gigante. */
    public static boolean isTree(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(ModBlocks.PSARONIUS_TRUNK.get()) || state.is(ModBlocks.PSARONIUS_CROWN.get()) || state.is(ModBlocks.CALAMITES.get());
    }

    /** El bloque de agua de la superficie de esa columna, o nulo si no tiene agua a cielo abierto. */
    public static BlockPos surfaceWater(ServerLevel level, int x, int z) {
        if (!isLoaded(level, x, z)) {
            return null;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos pos = new BlockPos(x, top, z);
        return level.getFluidState(pos).isSource() && isWater(level, pos) ? pos : null;
    }

    /** Cuánta agua a cielo abierto hay alrededor, de 0 a 1. Se fija en un cuadrado de lado 2 x reach + 1. */
    public static double wetness(ServerLevel level, BlockPos water, int reach) {
        int wet = 0;
        int all = 0;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                BlockPos at = surfaceWater(level, water.getX() + dx, water.getZ() + dz);
                wet += at != null && Math.abs(at.getY() - water.getY()) <= 1 ? 1 : 0;
                all++;
            }
        }
        return wet / (double) all;
    }

    /** Lo mismo, pero una laguna o un río: el mar no sirve. */
    public static BlockPos findPool(ServerLevel level, BlockPos from, int least, int most, double wet) {
        BlockPos water = findWater(level, from, least, most, wet);
        if (water == null) {
            return null;
        }
        var biome = level.getBiome(water);
        return biome.is(ModBiomes.CRINOID_SEA) || biome.is(ModBiomes.PANTHALASSA) || biome.is(ModBiomes.TIDAL_SHORE) || wetness(level, water, 16) > 0.85 ? null : water;
    }

    /** El agua a cielo abierto más cercana que esté entre esas dos distancias y que no sea un charquito, o nulo. */
    public static BlockPos findWater(ServerLevel level, BlockPos from, int least, int most, double wet) {
        Spared spared = Spared.of(level);
        for (int ring = Math.max(1, least); ring <= most; ring += 3) {
            int around = Math.max(8, (int) (ring * Math.PI * 2.0 / 4.0));
            for (int i = 0; i < around; i++) {
                double angle = i * Math.PI * 2.0 / around;
                BlockPos water = surfaceWater(level, from.getX() + Mth.floor(Math.cos(angle) * ring), from.getZ() + Mth.floor(Math.sin(angle) * ring));
                if (water != null && Math.abs(water.getY() - from.getY()) < 24 && !spared.covers(water) && wetness(level, water, 2) >= wet) {
                    return water;
                }
            }
        }
        return null;
    }

    public static boolean isNearWater(Entity entity, int reach) {
        BlockPos at = entity.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-reach, -2, -reach), at.offset(reach, 0, reach))) {
            if (isWater(entity.level(), pos)) {
                return true;
            }
        }
        return false;
    }

    // ---------- el reparo ----------

    /** Qué tapa a alguien que está parado ahí. */
    public static Cover cover(ServerLevel level, BlockPos feet) {
        if (level.getBlockState(feet).is(ModBlocks.HOLLOW_LOG.get())) {
            return Cover.ROOF;
        }
        boolean trees = false;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = feet.getY() + 1; y < top; y++) {
            BlockState state = level.getBlockState(pos.set(feet.getX(), y, feet.getZ()));
            if (state.isAir()) {
                continue;
            }
            if (isTree(state)) {
                // Una cabaña de troncos sí es un techo.
                if (PlayerBuilt.isBuilt(level, pos)) {
                    return Cover.ROOF;
                }
                trees = true;
            } else if (state.blocksMotion()) {
                return Cover.ROOF;
            }
        }
        // Un tocón hueco no tiene techo, pero las paredes paran todo.
        int walls = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && level.getBlockState(pos.set(feet.getX() + dx, feet.getY(), feet.getZ() + dz)).blocksMotion()
                        && level.getBlockState(pos.move(0, 1, 0)).blocksMotion()) {
                    walls++;
                }
            }
        }
        return walls >= 6 ? Cover.ROOF : trees ? Cover.TREES : Cover.OPEN;
    }

    private EventGround() {
    }
}
