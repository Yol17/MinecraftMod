package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.entity.Dinosaur;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Lo que se ve por los ventanales: una copia del terreno que hay delante de la puerta, puesta del otro lado del vidrio y
 * repasada todo el tiempo, con los animales que andan por ahí. Está solo para mirarla; a la época se sale por la puerta.
 */
public final class Lookout {
    public static final String MIRROR = "finalera_reflejo";
    private static final int DEPTH = 64;
    private static final int SIDE = 56;
    private static final int WIDE = SIDE * 2 + 1;
    private static final int DOWN = -16;
    private static final int UP = 40;
    /** Dónde empieza la copia, contando desde el núcleo: adentro, pegada al vidrio; afuera, en el labio de la concha. */
    private static final int INNER = Interior.FRONT + 1;
    private static final int OUTER = 5;
    private static final int UNKNOWN = Integer.MIN_VALUE;
    private static final int CROWD = 14;

    private final int[] grounds = new int[DEPTH * WIDE];
    private final Map<UUID, Entity> mirrors = new HashMap<>();
    private int index;
    private boolean missed;
    private boolean full;
    private boolean clearing;

    /** Empieza de nuevo, porque cambió lo que hay afuera. */
    public void show() {
        clearing = full = missed = false;
        index = 0;
        Arrays.fill(grounds, UNKNOWN);
    }

    /** Deshace la vista, de cerca hacia lejos. */
    public void dissolve() {
        if (!clearing) {
            show();
            clearing = true;
        }
    }

    public boolean isFull() {
        return full;
    }

    /** Pide que afuera siga habiendo mundo mientras alguien mira. */
    public static void keep(ServerLevel outside, BlockPos ship) {
        outside.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(ship.offset(32, 0, 0)), 7, ship);
        outside.resetEmptyTime();
    }

    public void tick(ServerLevel inside, BlockPos center, ServerLevel outside, BlockPos ship) {
        if (index == 0 && !clearing && !full && !missed) {
            air(inside, center, outside.getBiome(ship));
        }
        int many = clearing ? 260 : full ? 40 : 130;
        for (int i = 0; i < many && (index < DEPTH * WIDE); i++, index++) {
            int ahead = index / WIDE;
            int aside = index % WIDE - SIDE;
            if (clearing) {
                wipe(inside, center.offset(INNER + ahead, 0, aside));
            } else {
                copy(inside, center.offset(INNER + ahead, 0, aside), outside, ship.offset(OUTER + ahead, 0, aside), ahead, aside);
            }
        }
        if (index >= DEPTH * WIDE && !clearing) {
            full |= !missed;
            index = 0;
            missed = false;
            Arrays.fill(grounds, UNKNOWN);
        }
        if (full && !clearing) {
            reflect(inside, center, outside, ship);
        } else {
            mirrors.values().forEach(Entity::discard);
            mirrors.clear();
        }
    }

    private static void wipe(ServerLevel inside, BlockPos to) {
        LevelChunk chunk = inside.getChunkAt(to);
        for (int y = Math.min(UP, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, to.getX(), to.getZ()) - to.getY()); y >= DOWN - 1; y--) {
            BlockPos pos = to.above(y);
            if (!chunk.getBlockState(pos).isAir()) {
                inside.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET);
            }
        }
    }

    private void copy(ServerLevel inside, BlockPos to, ServerLevel outside, BlockPos from, int ahead, int aside) {
        LevelChunk source = outside.getChunkSource().getChunkNow(from.getX() >> 4, from.getZ() >> 4);
        if (source == null) {
            missed = true;
            return;
        }
        LevelChunk copy = inside.getChunkAt(to);
        // Lo que está bien enterrado no se ve: alcanza con la piel del terreno.
        int deep = Math.min(ground(outside, from, ahead, aside), Math.min(
                Math.min(ground(outside, from.offset(1, 0, 0), ahead + 1, aside), ground(outside, from.offset(-1, 0, 0), ahead - 1, aside)),
                Math.min(ground(outside, from.offset(0, 0, 1), ahead, aside + 1), ground(outside, from.offset(0, 0, -1), ahead, aside - 1))));
        int low = Math.clamp(deep - from.getY() - 2, DOWN, UP);
        int high = Math.min(UP, Math.max(source.getHeight(Heightmap.Types.WORLD_SURFACE, from.getX(), from.getZ()) - from.getY(),
                copy.getHeight(Heightmap.Types.WORLD_SURFACE, to.getX(), to.getZ()) - to.getY()));
        boolean edge = ahead == 0 || ahead == DEPTH - 1 || Math.abs(aside) == SIDE;
        BlockState first = view(source.getBlockState(from.above(low)), edge);
        for (int y = DOWN - 1; y <= high; y++) {
            BlockPos pos = to.above(y);
            BlockState state = y >= low ? view(source.getBlockState(from.above(y)), edge)
                    // Un tope invisible, para que la arena y el agua del borde no se caigan.
                    : y == low - 1 && (first.getBlock() instanceof FallingBlock || !first.getFluidState().isEmpty()) ? Blocks.BARRIER.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
            if (copy.getBlockState(pos) != state) {
                inside.setBlock(pos, state, Voyage.QUIET);
            }
        }
    }

    private int ground(ServerLevel outside, BlockPos pos, int ahead, int aside) {
        if (ahead < 0 || ahead >= DEPTH || Math.abs(aside) > SIDE || outside.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return Integer.MAX_VALUE;
        }
        int key = ahead * WIDE + aside + SIDE;
        if (grounds[key] == UNKNOWN) {
            grounds[key] = Landing.ground(outside, pos.getX(), pos.getZ()).getY();
        }
        return grounds[key];
    }

    /** Cómo se muestra un bloque de afuera. */
    private static BlockState view(BlockState state, boolean edge) {
        if (state.hasBlockEntity() && !(state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BedBlock || state.getBlock() instanceof AbstractFurnaceBlock)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (edge && !state.getFluidState().isEmpty()) {
            return Blocks.BARRIER.defaultBlockState();
        }
        return state.hasProperty(BlockStateProperties.PERSISTENT) ? state.setValue(BlockStateProperties.PERSISTENT, true) : state;
    }

    /** El cielo, la neblina y el color del pasto son los de afuera. */
    private static void air(ServerLevel inside, BlockPos center, Holder<Biome> biome) {
        List<ChunkAccess> chunks = new ArrayList<>();
        ChunkPos.rangeClosed(new ChunkPos(center.offset(-100, 0, -SIDE)), new ChunkPos(center.offset(INNER + DEPTH, 0, SIDE))).forEach(at -> {
            LevelChunk chunk = inside.getChunk(at.x, at.z);
            chunk.fillBiomesFromNoise((x, y, z, sampler) -> biome, inside.getChunkSource().randomState().sampler());
            chunk.setUnsaved(true);
            chunks.add(chunk);
        });
        inside.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
    }

    /** Los animales de afuera, en la misma posición y haciendo lo mismo. */
    private void reflect(ServerLevel inside, BlockPos center, ServerLevel outside, BlockPos ship) {
        double shiftX = center.getX() + INNER - ship.getX() - OUTER;
        double shiftY = center.getY() - ship.getY();
        double shiftZ = center.getZ() - ship.getZ();
        AABB area = new AABB(ship.getX() + OUTER + 1, ship.getY() + DOWN, ship.getZ() - SIDE, ship.getX() + OUTER + DEPTH, ship.getY() + UP, ship.getZ() + SIDE);
        List<LivingEntity> around = outside.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && !(entity instanceof Player));
        around.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(ship.getX(), ship.getY(), ship.getZ())));
        Set<UUID> seen = new HashSet<>();
        for (LivingEntity real : around.subList(0, Math.min(CROWD, around.size()))) {
            seen.add(real.getUUID());
            Entity mirror = mirrors.get(real.getUUID());
            boolean fresh = mirror == null || mirror.isRemoved();
            if (fresh) {
                mirror = real.getType().create(inside);
                if (mirror == null) {
                    continue;
                }
                CompoundTag tag = real.saveWithoutId(new CompoundTag());
                List.of("UUID", "Passengers", "Owner", "leash", "Tags").forEach(tag::remove);
                mirror.load(tag);
                mirror.addTag(MIRROR);
                mirror.setInvulnerable(true);
                mirror.setSilent(true);
                mirror.setNoGravity(true);
            }
            mirror.setPos(real.getX() + shiftX, real.getY() + shiftY, real.getZ() + shiftZ);
            mirror.setYRot(real.getYRot());
            mirror.setXRot(real.getXRot());
            if (mirror instanceof LivingEntity copy) {
                copy.yBodyRot = real.yBodyRot;
                copy.yHeadRot = real.yHeadRot;
            }
            if (fresh || real.tickCount % 4 == 0) {
                imitate(real, mirror);
            }
            if (fresh && inside.addFreshEntity(mirror)) {
                mirrors.put(real.getUUID(), mirror);
            }
        }
        mirrors.entrySet().removeIf(entry -> {
            if (!seen.contains(entry.getKey())) {
                entry.getValue().discard();
                return true;
            }
            return false;
        });
    }

    private static void imitate(Entity real, Entity mirror) {
        List<SynchedEntityData.DataValue<?>> values = real.getEntityData().getNonDefaultValues();
        if (values != null) {
            values.forEach(value -> set(mirror, value));
        }
        // Los valores de fábrica no vienen en la lista: el que se despierta tiene que despertarse también acá.
        if (real instanceof Dinosaur dinosaur && mirror instanceof Dinosaur copy) {
            copy.setAction(dinosaur.getAction());
        }
        mirror.setSilent(true);
        mirror.setNoGravity(true);
        if (mirror instanceof Mob mob) {
            mob.setNoAi(true);
        }
    }

    private static <T> void set(Entity mirror, SynchedEntityData.DataValue<T> value) {
        mirror.getEntityData().set(new EntityDataAccessor<>(value.id(), value.serializer()), value.value());
    }
}
