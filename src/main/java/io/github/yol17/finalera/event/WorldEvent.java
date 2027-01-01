package io.github.yol17.finalera.event;

import io.github.yol17.finalera.world.Era;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Un evento del mundo. Lleva su propia cuenta de ticks, así que se guarda y sigue donde estaba. */
public abstract class WorldEvent {
    /** Hasta dónde se vive, desde el centro. */
    static final int REACH = 112;
    /** Cuánto hay que estar para que el cuaderno lo anote, en ticks. */
    private static final int LIVED = 400;

    public final EventKind kind;
    /** El número de este evento. Lo llevan los animales que trae. */
    long number;
    protected BlockPos center = BlockPos.ZERO;
    protected int age;
    /** Hacia dónde sopla el viento. */
    protected Vec3 wind = Vec3.ZERO;
    private boolean over;
    private final Map<UUID, Integer> witnesses = new HashMap<>();

    protected WorldEvent(EventKind kind) {
        this.kind = kind;
    }

    // ---------- lo que define cada uno ----------

    /** Si el momento es bueno: la hora y el clima. No lo mira el comando. */
    protected boolean suits(ServerLevel level, Era era) {
        return true;
    }

    /** Busca lugar y deja todo listo. Falso si ahí no se puede. */
    protected abstract boolean prepare(ServerLevel level, BlockPos origin);

    protected abstract void step(ServerLevel level);

    /** Cómo se ve ahora. */
    public abstract Look look();

    /** Qué hace ese animal, o nulo. */
    protected Herd herd(PathfinderMob mob) {
        return null;
    }

    /** Terminó, o lo cortaron. Lo que falte devolver del terreno queda en {@link #leftovers}. */
    protected void close(ServerLevel level) {
    }

    /** Lo que cambió del terreno y todavía no volvió, o nulo. */
    protected Patch leftovers() {
        return null;
    }

    protected void write(CompoundTag tag) {
    }

    protected void read(CompoundTag tag) {
    }

    /** Ya no queda nadie mirando: que termine lo antes posible. */
    protected void hurry() {
        finish();
    }

    // ---------- lo común ----------

    public final void tick(ServerLevel level) {
        age++;
        for (ServerPlayer player : around(level, REACH)) {
            witnesses.merge(player.getUUID(), 1, Integer::sum);
        }
        step(level);
    }

    protected final void finish() {
        over = true;
    }

    public final boolean isOver() {
        return over;
    }

    public final int age() {
        return age;
    }

    public final BlockPos center() {
        return center;
    }

    public final Vec3 wind() {
        return wind;
    }

    /** Lo vivió: estuvo un buen rato. */
    final boolean lived(Player player) {
        return witnesses.getOrDefault(player.getUUID(), 0) >= LIVED;
    }

    /** Los jugadores a esa distancia, sin contar a los que solo miran. */
    protected final List<ServerPlayer> around(ServerLevel level, double reach) {
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && flat(player.blockPosition()) < reach).toList();
    }

    protected final double flat(BlockPos pos) {
        return Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ());
    }

    protected static Vec3 heading(double angle) {
        return new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
    }

    final CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind.id);
        tag.putLong("Number", number);
        tag.putLong("Center", center.asLong());
        tag.putInt("Age", age);
        tag.putDouble("WindX", wind.x);
        tag.putDouble("WindZ", wind.z);
        CompoundTag seen = new CompoundTag();
        witnesses.forEach((who, ticks) -> seen.putInt(who.toString(), ticks));
        tag.put("Witnesses", seen);
        write(tag);
        return tag;
    }

    /** Nulo si es de una versión que tenía otros. */
    static WorldEvent load(CompoundTag tag) {
        EventKind kind = EventKind.find(tag.getString("Kind"));
        if (kind == null) {
            return null;
        }
        WorldEvent event = kind.create();
        event.number = tag.getLong("Number");
        event.center = BlockPos.of(tag.getLong("Center"));
        event.age = tag.getInt("Age");
        event.wind = new Vec3(tag.getDouble("WindX"), 0.0, tag.getDouble("WindZ"));
        CompoundTag seen = tag.getCompound("Witnesses");
        for (String who : seen.getAllKeys()) {
            event.witnesses.put(UUID.fromString(who), seen.getInt(who));
        }
        event.read(tag);
        return event;
    }
}
