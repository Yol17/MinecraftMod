package io.github.yol17.finalera.notebook;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * Lo que un jugador aprendió de los titanes. Todo va en una lista de nombres con un número: así se pueden sumar ataques sin arruinar partidas, y lo
 * que una versión no conoce, igual lo conserva.
 *
 * @param fresh lo anotado que todavía no miró
 * @param glows si el cuaderno ya avisa que hay algo nuevo
 */
public record TitanLore(Map<String, Integer> marks, List<String> fresh, boolean glows) {
    public static final TitanLore EMPTY = new TitanLore(Map.of(), List.of(), false);
    /** Lo que se sabe de un ataque: que existe, una pista, y cómo evitarlo. */
    public static final int SEEN = 1;
    public static final int CLUE = 2;
    public static final int KNOWN = 3;
    /** Lo que se sabe de un punto débil: una pista, o que es ese. */
    public static final int HINT = 1;
    public static final int FOUND = 2;
    /** Cuántas veces hay que morir en la misma fase para que aparezca la pista. */
    public static final int STUBBORN = 3;

    public static final Codec<TitanLore> CODEC = RecordCodecBuilder.create(all -> all.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("marks").forGetter(TitanLore::marks),
            Codec.STRING.listOf().optionalFieldOf("fresh", List.of()).forGetter(TitanLore::fresh),
            Codec.BOOL.optionalFieldOf("glows", false).forGetter(TitanLore::glows)).apply(all, TitanLore::new));
    public static final StreamCodec<ByteBuf, TitanLore> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), TitanLore::marks,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), TitanLore::fresh, ByteBufCodecs.BOOL, TitanLore::glows, TitanLore::new);

    public TitanLore {
        marks = Map.copyOf(marks);
        fresh = List.copyOf(fresh);
    }

    public static TitanLore of(Player player) {
        return player.getData(ModAttachments.TITAN_LORE);
    }

    public static String key(TitanMove move) {
        return "move." + move.id();
    }

    public static String key(TitanSecret secret) {
        return "secret." + secret.id();
    }

    public static String key(TitanKind titan) {
        return "titan." + titan.getSerializedName();
    }

    private static String deaths(TitanMove move) {
        return "deaths." + move.id();
    }

    private static String deaths(TitanKind titan, int phase) {
        return "deaths." + titan.getSerializedName() + "." + phase;
    }

    private int get(String key) {
        return marks.getOrDefault(key, 0);
    }

    public int level(TitanMove move) {
        return get(key(move));
    }

    public int level(TitanSecret secret) {
        return get(key(secret));
    }

    public boolean beat(TitanKind titan) {
        return get(key(titan)) > 0;
    }

    public int deaths(TitanKind titan) {
        return get(deaths(titan, 1)) + get(deaths(titan, 2)) + get(deaths(titan, 3));
    }

    /** Sube esa marca, nunca la baja. Si cambia algo que se lee, queda como nuevo. */
    private TitanLore raise(String key, int level, boolean shown) {
        if (get(key) >= level) {
            return this;
        }
        Map<String, Integer> more = new HashMap<>(marks);
        more.put(key, level);
        List<String> news = new ArrayList<>(fresh);
        if (shown) {
            news.remove(key);
            news.add(key);
        }
        return new TitanLore(more, news, glows);
    }

    public TitanLore seen(TitanMove move) {
        return raise(key(move), SEEN, true);
    }

    /** Lo esquivó bien: ya sabe cómo. */
    public TitanLore dodged(TitanMove move) {
        return raise(key(move), KNOWN, true);
    }

    public TitanLore found(TitanSecret secret) {
        return raise(key(secret), FOUND, true);
    }

    /** Lo mató. "move" es nulo si no se sabe con qué. */
    public TitanLore killed(TitanKind titan, int phase, TitanMove move) {
        TitanLore more = this;
        if (move != null) {
            int times = get(deaths(move)) + 1;
            more = more.raise(deaths(move), times, false).raise(key(move), times >= 2 ? KNOWN : CLUE, true);
        }
        int times = get(deaths(titan, phase)) + 1;
        more = more.raise(deaths(titan, phase), times, false);
        return times >= STUBBORN ? more.raise(key(TitanSecret.of(titan, phase)), HINT, true) : more;
    }

    /** Lo venció: la página se completa. */
    public TitanLore won(TitanKind titan) {
        TitanLore more = this;
        for (TitanMove move : TitanMove.of(titan)) {
            more = more.raise(key(move), KNOWN, true);
        }
        for (TitanSecret secret : TitanSecret.of(titan)) {
            more = more.raise(key(secret), FOUND, true);
        }
        return more.raise(key(titan), 1, true);
    }

    public TitanLore glowing() {
        return glows || fresh.isEmpty() ? this : new TitanLore(marks, fresh, true);
    }

    public TitanLore read() {
        return !glows ? this : new TitanLore(marks, List.of(), false);
    }
}
