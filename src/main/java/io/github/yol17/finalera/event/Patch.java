package io.github.yol17.finalera.event;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

/** Lo que un evento cambió del terreno, para dejarlo después como estaba. Lo que un jugador haya puesto encima se respeta. */
public final class Patch {
    private static final Codec<List<BlockState>> STATES = BlockState.CODEC.listOf();
    /** Sin avisarles a los vecinos: nada se cae, se suelta ni empieza a correr. */
    public static final int QUIET = 2 | 16 | 32;

    private record Change(BlockState before, BlockState after) {
    }

    private final Map<BlockPos, Change> changes = new LinkedHashMap<>();

    /** Cambia ese bloque y se acuerda de cómo era. */
    public void set(ServerLevel level, BlockPos at, BlockState state) {
        BlockPos pos = at.immutable();
        Change old = changes.get(pos);
        changes.put(pos, new Change(old == null ? level.getBlockState(pos) : old.before, state));
        level.setBlock(pos, state, QUIET);
    }

    public boolean has(BlockPos pos) {
        return changes.containsKey(pos);
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    public int size() {
        return changes.size();
    }

    public List<BlockPos> spots() {
        return List.copyOf(changes.keySet());
    }

    /** Devuelve ese bloque. Falso si todavía no se puede: no está cargado, o hay alguien parado ahí. */
    public boolean heal(ServerLevel level, BlockPos pos) {
        Change change = changes.get(pos);
        if (change == null) {
            return true;
        }
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState before = change.before;
        BlockState now = level.getBlockState(pos);
        if (now.is(change.after.getBlock()) || now.canBeReplaced()) {
            // Una capa de barro no aplasta a nadie; un bloque entero, sí.
            if (before.isCollisionShapeFullBlock(level, pos) && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).deflate(0.05), LivingEntity::isAlive).isEmpty()) {
                return false;
            }
            // Una planta a la que le sacaron el suelo no vuelve al aire.
            boolean lost = before.getBlock() instanceof BushBlock && level.isEmptyBlock(pos.below());
            level.setBlock(pos, lost ? Blocks.AIR.defaultBlockState() : before, QUIET);
            settle(level, pos);
            for (Direction side : Direction.values()) {
                settle(level, pos.relative(side));
            }
        }
        changes.remove(pos);
        return true;
    }

    /** El agua que corría se acomoda sola. */
    private static void settle(ServerLevel level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.isEmpty() && !fluid.isSource() && level.getBlockState(pos).is(fluid.createLegacyBlock().getBlock())) {
            level.scheduleTick(pos, fluid.getType(), 5);
        }
    }

    /** Devuelve hasta tantos bloques de los que se puedan. */
    public void heal(ServerLevel level, int most) {
        int done = 0;
        for (BlockPos pos : spots()) {
            if (done >= most) {
                return;
            }
            if (level.isLoaded(pos) && heal(level, pos)) {
                done++;
            }
        }
    }

    public CompoundTag save() {
        List<BlockState> palette = new ArrayList<>();
        Map<BlockState, Integer> index = new LinkedHashMap<>();
        long[] spots = new long[changes.size()];
        int[] before = new int[changes.size()];
        int[] after = new int[changes.size()];
        int i = 0;
        for (Map.Entry<BlockPos, Change> one : changes.entrySet()) {
            spots[i] = one.getKey().asLong();
            before[i] = number(one.getValue().before, palette, index);
            after[i++] = number(one.getValue().after, palette, index);
        }
        CompoundTag tag = new CompoundTag();
        STATES.encodeStart(NbtOps.INSTANCE, palette).result().ifPresent(saved -> tag.put("Palette", saved));
        tag.putLongArray("Spots", spots);
        tag.putIntArray("Before", before);
        tag.putIntArray("After", after);
        return tag;
    }

    private static int number(BlockState state, List<BlockState> palette, Map<BlockState, Integer> index) {
        return index.computeIfAbsent(state, one -> {
            palette.add(one);
            return palette.size() - 1;
        });
    }

    public static Patch load(CompoundTag tag) {
        Patch patch = new Patch();
        Tag saved = tag.get("Palette");
        List<BlockState> palette = saved == null ? List.of() : STATES.parse(NbtOps.INSTANCE, saved).result().orElse(List.of());
        long[] spots = tag.getLongArray("Spots");
        int[] before = tag.getIntArray("Before");
        int[] after = tag.getIntArray("After");
        for (int i = 0; i < Math.min(spots.length, Math.min(before.length, after.length)); i++) {
            if (before[i] < palette.size() && after[i] < palette.size()) {
                patch.changes.put(BlockPos.of(spots[i]), new Change(palette.get(before[i]), palette.get(after[i])));
            }
        }
        return patch;
    }
}
