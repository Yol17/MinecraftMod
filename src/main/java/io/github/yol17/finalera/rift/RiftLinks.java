package io.github.yol17.finalera.rift;

import io.github.yol17.finalera.world.Era;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Recuerda qué punto del presente corresponde a cada grieta de cada época, aunque se rompa el yacimiento. */
public class RiftLinks extends SavedData {
    private static final Factory<RiftLinks> FACTORY = new Factory<>(RiftLinks::new, RiftLinks::load);
    private final Map<Era, Map<BlockPos, BlockPos>> toPast = new EnumMap<>(Era.class);
    private final Map<Era, Map<BlockPos, BlockPos>> toPresent = new EnumMap<>(Era.class);

    public RiftLinks() {
        for (Era era : Era.values()) {
            toPast.put(era, new HashMap<>());
            toPresent.put(era, new HashMap<>());
        }
    }

    public static RiftLinks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_rifts");
    }

    public BlockPos past(Era era, BlockPos present) {
        return toPast.get(era).get(present);
    }

    public BlockPos present(Era era, BlockPos past) {
        return toPresent.get(era).get(past);
    }

    public void link(Era era, BlockPos present, BlockPos past) {
        toPast.get(era).put(present.immutable(), past.immutable());
        toPresent.get(era).put(past.immutable(), present.immutable());
        setDirty();
    }

    /** La primera época guarda con el nombre que se usaba cuando era la única. */
    private static String key(Era era) {
        return era == Era.COSTA ? "Links" : "Links_" + era.millions;
    }

    private static RiftLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        RiftLinks links = new RiftLinks();
        for (Era era : Era.values()) {
            long[] pairs = tag.getLongArray(key(era));
            for (int i = 0; i + 1 < pairs.length; i += 2) {
                links.link(era, BlockPos.of(pairs[i]), BlockPos.of(pairs[i + 1]));
            }
        }
        links.setDirty(false);
        return links;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        for (Era era : Era.values()) {
            long[] pairs = new long[toPast.get(era).size() * 2];
            int i = 0;
            for (Map.Entry<BlockPos, BlockPos> link : toPast.get(era).entrySet()) {
                pairs[i++] = link.getKey().asLong();
                pairs[i++] = link.getValue().asLong();
            }
            tag.putLongArray(key(era), pairs);
        }
        return tag;
    }
}
