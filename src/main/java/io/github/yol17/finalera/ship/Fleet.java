package io.github.yol17.finalera.ship;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Dónde está cada máquina y quién viaja en ella. Sirve para revivir a su lado y para no perderla. */
public class Fleet extends SavedData {
    private static final Factory<Fleet> FACTORY = new Factory<>(Fleet::new, Fleet::load);
    private final Map<UUID, GlobalPos> ships = new HashMap<>();
    private final Map<UUID, UUID> crew = new HashMap<>();
    /** Qué lugar ocupa cada una en el mundo de los interiores. */
    private final Map<UUID, Integer> slots = new HashMap<>();

    /** Cómo se ve cada una por fuera: ver {@link Shell}. La que no figura es la chica, de versiones anteriores. */
    private final Map<UUID, Integer> shapes = new HashMap<>();

    public static Fleet get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_ships");
    }

    /** Dónde está cada una. */
    public java.util.List<GlobalPos> places() {
        return java.util.List.copyOf(ships.values());
    }

    public void moved(UUID ship, ResourceKey<Level> dimension, BlockPos core) {
        ships.put(ship, GlobalPos.of(dimension, core.immutable()));
        setDirty();
    }

    public int shape(UUID ship) {
        return shapes.getOrDefault(ship, Shell.SMALL);
    }

    public void reshape(UUID ship, int shape) {
        shapes.put(ship, shape);
        setDirty();
    }

    /** La primera que hubo en este mundo, o nulo. */
    public UUID oldest() {
        return slots.entrySet().stream().filter(entry -> ships.containsKey(entry.getKey())).min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    public void board(UUID player, UUID ship) {
        crew.put(player, ship);
        setDirty();
    }

    public GlobalPos at(UUID ship) {
        return ships.get(ship);
    }

    public UUID shipOf(UUID player) {
        return crew.get(player);
    }

    public int slot(UUID ship) {
        return slots.computeIfAbsent(ship, id -> {
            setDirty();
            return slots.values().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1;
        });
    }

    /** Ya tuvo interior alguna vez. */
    public boolean hasPlace(UUID ship) {
        return slots.containsKey(ship);
    }

    /** De quién es ese lugar, o nulo. */
    public UUID tenant(int slot) {
        return slots.entrySet().stream().filter(entry -> entry.getValue() == slot).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** Cuál es la máquina que está ahí cerca, o nulo. */
    public UUID nearest(ResourceKey<Level> dimension, BlockPos pos) {
        GlobalPos near = near(dimension, pos);
        return near == null ? null : ships.entrySet().stream().filter(ship -> ship.getValue().equals(near)).findFirst().orElseThrow().getKey();
    }

    /** La máquina de un jugador, o nulo si nunca viajó en una. */
    public GlobalPos of(UUID player) {
        return ships.get(crew.get(player));
    }

    public boolean belongs(UUID player, UUID ship) {
        return ship.equals(crew.get(player));
    }

    /** La máquina que tiene ese lugar cerca, o nulo. */
    public GlobalPos near(ResourceKey<Level> dimension, BlockPos pos) {
        return ships.values().stream().filter(ship -> ship.dimension() == dimension && Math.abs(ship.pos().getX() - pos.getX()) <= 34
                && Math.abs(ship.pos().getZ() - pos.getZ()) <= 24).min(java.util.Comparator.comparingDouble(ship -> ship.pos().distSqr(pos))).orElse(null);
    }

    /** Hay otra máquina tan cerca que las dos burbujas se tocarían. */
    public boolean isTaken(ResourceKey<Level> dimension, BlockPos spot, UUID self) {
        return ships.entrySet().stream().anyMatch(ship -> !ship.getKey().equals(self) && ship.getValue().dimension() == dimension
                && Math.abs(ship.getValue().pos().getX() - spot.getX()) < 64 && Math.abs(ship.getValue().pos().getZ() - spot.getZ()) < 64);
    }

    private static Fleet load(CompoundTag tag, HolderLookup.Provider registries) {
        Fleet fleet = new Fleet();
        for (Tag any : tag.getList("Ships", Tag.TAG_COMPOUND)) {
            CompoundTag ship = (CompoundTag) any;
            fleet.ships.put(ship.getUUID("Id"), GlobalPos.of(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(ship.getString("Dimension"))),
                    BlockPos.of(ship.getLong("Pos"))));
            if (ship.contains("Shape")) {
                fleet.shapes.put(ship.getUUID("Id"), ship.getInt("Shape"));
            }
            if (ship.contains("Slot")) {
                fleet.slots.put(ship.getUUID("Id"), ship.getInt("Slot"));
            }
        }
        for (Tag any : tag.getList("Crew", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) any;
            fleet.crew.put(member.getUUID("Player"), member.getUUID("Ship"));
        }
        return fleet;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag places = new ListTag();
        ships.forEach((id, pos) -> {
            CompoundTag ship = new CompoundTag();
            ship.putUUID("Id", id);
            ship.putString("Dimension", pos.dimension().location().toString());
            ship.putLong("Pos", pos.pos().asLong());
            if (shapes.containsKey(id)) {
                ship.putInt("Shape", shapes.get(id));
            }
            if (slots.containsKey(id)) {
                ship.putInt("Slot", slots.get(id));
            }
            places.add(ship);
        });
        ListTag members = new ListTag();
        crew.forEach((player, ship) -> {
            CompoundTag member = new CompoundTag();
            member.putUUID("Player", player);
            member.putUUID("Ship", ship);
            members.add(member);
        });
        tag.put("Ships", places);
        tag.put("Crew", members);
        return tag;
    }
}
