package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.FinalEra;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Los campos de batalla de un mundo: cuáles hay, quién los cuida y cuáles ya se ganaron. */
public class TitanArenas extends SavedData {
    private static final Factory<TitanArenas> FACTORY = new Factory<>(TitanArenas::new, TitanArenas::load);

    /** Un campo y lo que pasó en él. */
    public static final class Site {
        private TitanArena arena;
        private UUID guard;
        private boolean beaten;
        private boolean test;
        /** Lo que rompió la pelea. */
        public final TitanScars scars = new TitanScars();
        /** Ticks que hace que no se encuentra al titán, con el lugar ya cargado. */
        int missing;

        private Site(TitanArena arena) {
            this.arena = arena;
        }

        public TitanArena arena() {
            return arena;
        }

        /** El titán que vive ahí, o nulo si todavía no apareció. */
        public UUID guard() {
            return guard;
        }

        public boolean isBeaten() {
            return beaten;
        }

        /** Lo armó el comando de prueba. */
        public boolean isTest() {
            return test;
        }
    }

    private final List<Site> sites = new ArrayList<>();

    public static TitanArenas get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "finalera_titan_arenas");
    }

    /** Anota un campo. Si ya estaba, le suma los puntos nuevos. */
    public Site add(TitanArena arena) {
        setDirty();
        for (Site site : sites) {
            if (site.arena.isSame(arena)) {
                TitanArena joined = new TitanArena(arena.titan(), arena.center(), arena.radius(), site.arena.points());
                for (String name : arena.points().keySet()) {
                    joined = joined.with(name, arena.points(name));
                }
                site.arena = joined;
                return site;
            }
        }
        Site site = new Site(arena);
        sites.add(site);
        return site;
    }

    public List<Site> all() {
        return List.copyOf(sites);
    }

    /** El de ese titán con ese centro, o nulo. */
    public Site find(TitanKind titan, BlockPos center) {
        return sites.stream().filter(site -> site.arena.titan() == titan && site.arena.center().equals(center)).findFirst().orElse(null);
    }

    /** El más cercano de ese titán, o nulo si todavía no se generó ninguno. */
    public Site nearest(TitanKind titan, BlockPos from) {
        return sites.stream().filter(site -> site.arena.titan() == titan)
                .min(java.util.Comparator.comparingDouble(site -> site.arena.center().distSqr(from))).orElse(null);
    }

    void setGuard(Site site, UUID guard) {
        site.guard = guard;
        site.missing = 0;
        setDirty();
    }

    void setBeaten(Site site, boolean beaten) {
        site.beaten = beaten;
        site.guard = null;
        setDirty();
    }

    void setTest(Site site) {
        site.test = true;
        setDirty();
    }

    void remove(Site site) {
        sites.remove(site);
        setDirty();
    }

    private static TitanArenas load(CompoundTag tag, HolderLookup.Provider registries) {
        TitanArenas all = new TitanArenas();
        for (Tag any : tag.getList("Sites", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) any;
            TitanArena.CODEC.parse(NbtOps.INSTANCE, saved.get("Arena")).resultOrPartial(FinalEra.LOGGER::error).ifPresent(arena -> {
                Site site = new Site(arena);
                site.beaten = saved.getBoolean("Beaten");
                site.test = saved.getBoolean("Test");
                site.guard = saved.hasUUID("Guard") ? saved.getUUID("Guard") : null;
                site.scars.load(saved.getCompound("Scars"));
                all.sites.add(site);
            });
        }
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Site site : sites) {
            CompoundTag saved = new CompoundTag();
            TitanArena.CODEC.encodeStart(NbtOps.INSTANCE, site.arena).resultOrPartial(FinalEra.LOGGER::error).ifPresent(arena -> saved.put("Arena", arena));
            saved.putBoolean("Beaten", site.beaten);
            saved.putBoolean("Test", site.test);
            if (site.guard != null) {
                saved.putUUID("Guard", site.guard);
            }
            if (!site.scars.isEmpty()) {
                saved.put("Scars", site.scars.save());
            }
            list.add(saved);
        }
        tag.put("Sites", list);
        return tag;
    }
}
