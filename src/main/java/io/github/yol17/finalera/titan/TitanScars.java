package io.github.yol17.finalera.titan;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que un titán rompió de su campo, para dejarlo después como estaba. Lo que un jugador haya puesto encima se respeta. */
public final class TitanScars {
    private static final Codec<List<BlockState>> STATES = BlockState.CODEC.listOf();
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    /** Cambia ese bloque y se acuerda de cómo era. */
    public void set(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos at = pos.immutable();
        before.putIfAbsent(at, level.getBlockState(at));
        // Sin avisarles a los vecinos: nada se cae ni se suelta.
        level.setBlock(at, state, 2 | 16 | 32);
    }

    public boolean isEmpty() {
        return before.isEmpty();
    }

    public boolean has(BlockPos pos) {
        return before.containsKey(pos);
    }

    /** Devuelve lo que cumpla. */
    public void heal(ServerLevel level, Predicate<BlockPos> which) {
        List<BlockPos> healed = new ArrayList<>();
        before.forEach((pos, state) -> {
            if (which.test(pos)) {
                BlockState now = level.getBlockState(pos);
                if (now.isAir() || now.canBeReplaced() || now.is(ModBlocks.TITAN_FIRE.get()) || now.is(ModBlocks.FLOOD_MUD.get())) {
                    level.setBlock(pos, state, 2 | 16 | 32);
                }
                healed.add(pos);
            }
        });
        healed.forEach(before::remove);
    }

    public void healAll(ServerLevel level) {
        heal(level, pos -> true);
    }

    CompoundTag save() {
        List<BlockState> palette = new ArrayList<>();
        long[] spots = new long[before.size()];
        int[] states = new int[before.size()];
        int i = 0;
        for (Map.Entry<BlockPos, BlockState> one : before.entrySet()) {
            int at = palette.indexOf(one.getValue());
            if (at < 0) {
                at = palette.size();
                palette.add(one.getValue());
            }
            spots[i] = one.getKey().asLong();
            states[i++] = at;
        }
        CompoundTag tag = new CompoundTag();
        STATES.encodeStart(NbtOps.INSTANCE, palette).result().ifPresent(saved -> tag.put("Palette", saved));
        tag.putLongArray("Spots", spots);
        tag.putIntArray("States", states);
        return tag;
    }

    void load(CompoundTag tag) {
        before.clear();
        Tag saved = tag.get("Palette");
        List<BlockState> palette = saved == null ? List.of() : STATES.parse(NbtOps.INSTANCE, saved).result().orElse(List.of());
        long[] spots = tag.getLongArray("Spots");
        int[] states = tag.getIntArray("States");
        for (int i = 0; i < Math.min(spots.length, states.length); i++) {
            before.put(BlockPos.of(spots[i]), states[i] < palette.size() ? palette.get(states[i]) : Blocks.AIR.defaultBlockState());
        }
    }
}
