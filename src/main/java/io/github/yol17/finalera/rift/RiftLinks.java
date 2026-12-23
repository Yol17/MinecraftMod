package io.github.yol17.finalera.rift;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Recuerda qué punto del presente corresponde a cada grieta del pasado, aunque se rompa el yacimiento. */
public class RiftLinks extends SavedData {
    private static final Factory<RiftLinks> FACTORY = new Factory<>(RiftLinks::new, RiftLinks::load);
    private final Map<BlockPos, BlockPos> toPast = new HashMap<>();
    private final Map<BlockPos, BlockPos> toPresent = new HashMap<>();

    public static RiftLinks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_rifts");
    }

    public BlockPos past(BlockPos present) {
        return toPast.get(present);
    }

    public BlockPos present(BlockPos past) {
        return toPresent.get(past);
    }

    public void link(BlockPos present, BlockPos past) {
        toPast.put(present.immutable(), past.immutable());
        toPresent.put(past.immutable(), present.immutable());
        setDirty();
    }

    private static RiftLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        RiftLinks links = new RiftLinks();
        long[] pairs = tag.getLongArray("Links");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            links.link(BlockPos.of(pairs[i]), BlockPos.of(pairs[i + 1]));
        }
        links.setDirty(false);
        return links;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long[] pairs = new long[toPast.size() * 2];
        int i = 0;
        for (Map.Entry<BlockPos, BlockPos> link : toPast.entrySet()) {
            pairs[i++] = link.getKey().asLong();
            pairs[i++] = link.getValue().asLong();
        }
        tag.putLongArray("Links", pairs);
        return tag;
    }
}
