package io.github.yol17.finalera.ship;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** El depósito de cada máquina. */
public class Depots extends SavedData {
    private static final Factory<Depots> FACTORY = new Factory<>(Depots::new, Depots::load);
    private final Map<UUID, Depot> all = new HashMap<>();

    public static Depots get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_depots");
    }

    public Depot of(UUID ship) {
        return all.computeIfAbsent(ship, id -> new Depot(this::setDirty));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.forEach((ship, depot) -> {
            CompoundTag one = depot.save(registries);
            one.putUUID("Ship", ship);
            list.add(one);
        });
        tag.put("Depots", list);
        return tag;
    }

    public static Depots load(CompoundTag tag, HolderLookup.Provider registries) {
        Depots depots = new Depots();
        for (Tag any : tag.getList("Depots", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            depots.all.put(one.getUUID("Ship"), Depot.load(one, registries, depots::setDirty));
        }
        return depots;
    }
}
