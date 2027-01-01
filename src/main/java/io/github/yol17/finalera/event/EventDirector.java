package io.github.yol17.finalera.event;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.EventPayload;
import io.github.yol17.finalera.notebook.Observer;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Decide cuándo pasa algo en el Carbonífero. Hay un solo evento a la vez en todo el juego, cada dos o tres días, y nunca dos veces seguidas el mismo.
 * Todo lo que cambia del terreno queda anotado: si el juego se cierra en el medio, al volver sigue, y lo que falte devolver se devuelve apenas se cargue ese lugar.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class EventDirector extends SavedData {
    private static final Factory<EventDirector> FACTORY = new Factory<>(EventDirector::new, EventDirector::load);
    public static final int DAY = 24000;
    /** Cuánto hay que llevar en una época para que pase algo, en ticks. */
    public static final int SETTLED = 6000;
    /** Cuánto espera a que el momento sea bueno antes de elegir otro. */
    private static final int PATIENCE = DAY;
    /** Cuántos bloques de un evento viejo devuelve por tick. */
    private static final int REPAIRS = 48;
    /** Lo que tardan en irse los animales que todavía se ven. */
    private static final int LINGER = 1200;

    private record Arrival(Era era, long time) {
    }

    private record Debt(ResourceKey<Level> dimension, Patch patch) {
    }

    private WorldEvent now;
    private ResourceKey<Level> where;
    private EventKind last;
    private EventKind next;
    /** Cuánto falta, en ticks de día: dormir también cuenta. */
    private long left = -1L;
    private long waited;
    private long clock = -1L;
    private long number;
    /** Hasta cuándo esperan los animales del último a que nadie los vea. */
    private long lingering;
    private int alone;
    private final Map<UUID, Arrival> arrivals = new HashMap<>();
    private final List<Debt> debts = new ArrayList<>();

    /** El de ahora, para no buscarlo en cada animal. */
    private static EventDirector live;

    public static EventDirector get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_events");
    }

    // ---------- preguntas ----------

    /** El evento que está pasando, o nulo. */
    public WorldEvent now() {
        return now;
    }

    public EventKind last() {
        return last;
    }

    /** Si ese mundo es el del evento. */
    public boolean isHere(ServerLevel level) {
        return now != null && where == level.dimension();
    }

    /** Si ese bloque lo puso un evento que todavía lo va a sacar. */
    public static boolean owns(ServerLevel level, BlockPos pos) {
        EventDirector director = get(level.getServer());
        if (director.isHere(level) && director.now.leftovers() != null && director.now.leftovers().has(pos)) {
            return true;
        }
        return director.debts.stream().anyMatch(debt -> debt.dimension == level.dimension() && debt.patch.has(pos));
    }

    /** Lo que el evento le pide a ese animal, o nulo. */
    public static Herd herd(PathfinderMob mob) {
        EventDirector director = live;
        return director == null || director.now == null || director.where != mob.level().dimension() || director.now.flat(mob.blockPosition()) > WorldEvent.REACH ? null : director.now.herd(mob);
    }

    // ---------- el turno ----------

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        EventDirector director = get(event.getServer());
        live = director;
        director.tick(event.getServer());
    }

    private void tick(MinecraftServer server) {
        long time = server.overworld().getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            arrive(player, time);
        }
        if (now != null) {
            run(server);
        } else {
            repair(server);
            if (time % 20 == 0) {
                plan(server, time);
            }
        }
        if (time % 20 == 0) {
            farewell(server, time);
        }
    }

    /** Anota cuándo llegó a la época en la que está. Entrar y salir de la máquina no cuenta. */
    private void arrive(ServerPlayer player, long time) {
        Era era = Era.of(player.level().dimension());
        Arrival before = arrivals.get(player.getUUID());
        if (era != null && (before == null || before.era != era)) {
            arrivals.put(player.getUUID(), new Arrival(era, time));
            setDirty();
        }
    }

    private void run(MinecraftServer server) {
        ServerLevel level = server.getLevel(where);
        if (level == null) {
            stop(server);
            return;
        }
        now.tick(level);
        setDirty();
        // Se fueron todos: no tiene sentido seguir.
        alone = now.around(level, WorldEvent.REACH + 48).isEmpty() ? alone + 1 : 0;
        if (alone > 400) {
            now.hurry();
        }
        if (now.isOver()) {
            end(level);
        } else if (now.age() % 10 == 1) {
            tell(level);
        }
    }

    private void tell(ServerLevel level) {
        for (ServerPlayer player : now.around(level, WorldEvent.REACH)) {
            // En plena pelea con un titán, el cielo y el viento son los de la pelea.
            Look look = Titan.isFighting(player) ? Look.NONE : now.look();
            PacketDistributor.sendToPlayer(player, new EventPayload(look.ordinal(), EventGround.cover(level, player.blockPosition()).ordinal(), (float) now.wind().x, (float) now.wind().z));
        }
    }

    private void end(ServerLevel level) {
        WorldEvent done = now;
        done.close(level);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (done.lived(player)) {
                Observer.discover(player, done.kind.page());
            }
        }
        for (ServerPlayer player : level.players()) {
            PacketDistributor.sendToPlayer(player, new EventPayload(Look.NONE.ordinal(), 0, 0.0F, 0.0F));
        }
        if (done.leftovers() != null && !done.leftovers().isEmpty()) {
            debts.add(new Debt(level.dimension(), done.leftovers()));
        }
        now = null;
        alone = 0;
        last = done.kind;
        next = null;
        waited = 0;
        lingering = level.getServer().overworld().getGameTime() + LINGER;
        left = 2L * DAY + level.random.nextInt(DAY);
        // Después de tanta lluvia, casi siempre crece el agua.
        if (done.kind == EventKind.STORM && level.random.nextInt(20) < 17) {
            next = EventKind.FLOOD;
            left = 1200 + level.random.nextInt(1200);
        }
        setDirty();
    }

    /** Devuelve lo que quedó de eventos cortados, a medida que se cargan esos lugares. */
    private void repair(MinecraftServer server) {
        if (debts.isEmpty()) {
            return;
        }
        for (Debt debt : debts) {
            ServerLevel level = server.getLevel(debt.dimension);
            if (level != null) {
                debt.patch.heal(level, REPAIRS);
            }
        }
        debts.removeIf(debt -> debt.patch.isEmpty());
        setDirty();
    }

    private void farewell(MinecraftServer server, long time) {
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel level = server.getLevel(era.dimension);
            if (level != null && !level.players().isEmpty()) {
                Guests.leave(level, now == null ? -1L : now.number, time > lingering);
            }
        }
    }

    /** Los que quedaron guardados de un evento que ya no está no vuelven a aparecer. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.loadedFromDisk() && Guests.isGuest(event.getEntity()) && !event.getEntity().hasCustomName()) {
            EventDirector director = get(level.getServer());
            if (director.now == null || !Guests.isGuest(event.getEntity(), director.now.number)) {
                event.setCanceled(true);
            }
        }
    }

    // ---------- elegir ----------

    private void plan(MinecraftServer server, long time) {
        long day = server.overworld().getDayTime();
        // Durmiendo pasa la noche entera; con el reloj parado, el tiempo pasa igual.
        long passed = clock < 0L ? 20L : Math.max(20L, Math.min(day - clock, DAY));
        clock = day;
        if (left < 0L) {
            left = 2L * DAY + server.overworld().random.nextInt(DAY);
        }
        left = Math.max(0L, left - passed);
        setDirty();
        if (left > 0L) {
            return;
        }
        List<ServerPlayer> ready = server.getPlayerList().getPlayers().stream().filter(player -> isReady(player, time)).toList();
        if (ready.isEmpty()) {
            return;
        }
        ServerPlayer host = ready.get(server.overworld().random.nextInt(ready.size()));
        Era era = Era.of(host.level().dimension());
        waited += passed;
        if (next == null || !next.eras.contains(era) || waited > PATIENCE) {
            next = choose(era, last, isInRange(host), server.overworld().random);
            waited = 0;
        }
        // Buscar lugar cuesta: no en cada segundo.
        if (time % 100 == 0 && next.create().suits(host.serverLevel(), era)) {
            start(host.serverLevel(), next, host.blockPosition());
        }
    }

    /** Ni peleando, ni recién llegado, ni adentro de la máquina (que es otro mundo), ni pisando un campo de titán. */
    public boolean isReady(ServerPlayer player, long time) {
        Era era = Era.of(player.level().dimension());
        Arrival arrival = arrivals.get(player.getUUID());
        if (era != Era.PANTANO && era != Era.QUEMADO || !player.isAlive() || player.isSpectator() || arrival == null || arrival.era != era || time - arrival.time < SETTLED) {
            return false;
        }
        return !Spared.of(player.serverLevel()).covers(player.getX(), player.getZ(), 8.0) && player.serverLevel().players().stream().noneMatch(Titan::isFighting);
    }

    private static boolean isInRange(ServerPlayer player) {
        var biome = player.level().getBiome(player.blockPosition());
        return biome.is(ModBiomes.PANGEA_RANGE) || biome.is(ModBiomes.PANGEA_RANGE_305);
    }

    /** Uno de esa época que no sea el último. En la cordillera, lo más común es que tiemble. */
    public static EventKind choose(Era era, EventKind last, boolean range, RandomSource random) {
        List<EventKind> bag = new ArrayList<>();
        for (EventKind kind : EventKind.values()) {
            if (kind != last && kind.eras.contains(era)) {
                int weight = kind == EventKind.QUAKE && range ? 14 : kind.weight;
                for (int i = 0; i < weight; i++) {
                    bag.add(kind);
                }
            }
        }
        return bag.get(random.nextInt(bag.size()));
    }

    // ---------- para el comando y las pruebas ----------

    /** Lo empieza ahí. Falso si ya hay uno, si no es de esa época o si no encuentra lugar. */
    public boolean start(ServerLevel level, EventKind kind, BlockPos origin) {
        Era era = Era.of(level.dimension());
        if (now != null || !kind.eras.contains(era)) {
            return false;
        }
        WorldEvent event = kind.create();
        event.number = ++number;
        event.center = origin.immutable();
        if (!event.prepare(level, origin)) {
            return false;
        }
        now = event;
        where = level.dimension();
        alone = 0;
        next = null;
        live = this;
        setDirty();
        return true;
    }

    /** Lo corta. Lo que haya cambiado del terreno se devuelve enseguida. */
    public boolean stop(MinecraftServer server) {
        if (now == null) {
            return false;
        }
        ServerLevel level = server.getLevel(where);
        if (level != null) {
            end(level);
            // Cortar no encadena nada.
            next = null;
            left = 2L * DAY + level.random.nextInt(DAY);
        } else {
            now = null;
        }
        setDirty();
        return true;
    }

    /** Lo que falta devolver del terreno. */
    public int owed() {
        return debts.stream().mapToInt(debt -> debt.patch.size()).sum();
    }

    /** Hace pasar el evento sin esperar al reloj. */
    public void advance(MinecraftServer server, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (now != null) {
                run(server);
            } else {
                repair(server);
            }
        }
    }

    // ---------- guardar ----------

    public static EventDirector load(CompoundTag tag, HolderLookup.Provider registries) {
        EventDirector director = new EventDirector();
        director.number = tag.getLong("Number");
        director.left = tag.contains("Left") ? tag.getLong("Left") : -1L;
        director.waited = tag.getLong("Waited");
        director.lingering = tag.getLong("Lingering");
        director.last = EventKind.find(tag.getString("Last"));
        director.next = EventKind.find(tag.getString("Next"));
        if (tag.contains("Now")) {
            director.now = WorldEvent.load(tag.getCompound("Now"));
            director.where = dimension(tag.getString("Where"));
        }
        for (Tag any : tag.getList("Debts", Tag.TAG_COMPOUND)) {
            CompoundTag debt = (CompoundTag) any;
            director.debts.add(new Debt(dimension(debt.getString("Dimension")), Patch.load(debt.getCompound("Patch"))));
        }
        for (Tag any : tag.getList("Arrivals", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            Era era = Era.at(one.getInt("Era"));
            if (era != null) {
                director.arrivals.put(one.getUUID("Player"), new Arrival(era, one.getLong("Time")));
            }
        }
        return director;
    }

    private static ResourceKey<Level> dimension(String name) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(name));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Number", number);
        tag.putLong("Left", left);
        tag.putLong("Waited", waited);
        tag.putLong("Lingering", lingering);
        if (last != null) {
            tag.putString("Last", last.id);
        }
        if (next != null) {
            tag.putString("Next", next.id);
        }
        if (now != null) {
            tag.put("Now", now.save());
            tag.putString("Where", where.location().toString());
        }
        ListTag owed = new ListTag();
        for (Debt debt : debts) {
            CompoundTag one = new CompoundTag();
            one.putString("Dimension", debt.dimension.location().toString());
            one.put("Patch", debt.patch.save());
            owed.add(one);
        }
        tag.put("Debts", owed);
        ListTag known = new ListTag();
        arrivals.forEach((player, arrival) -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Player", player);
            one.putInt("Era", arrival.era.millions);
            one.putLong("Time", arrival.time);
            known.add(one);
        });
        tag.put("Arrivals", known);
        return tag;
    }
}
