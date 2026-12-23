package io.github.yol17.finalera.notebook;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.world.Era;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/** Lo que descubrió un jugador. No cambia: descubrir algo devuelve unas notas nuevas. */
public record FieldNotes(Set<Page> pages) {
    public static final FieldNotes EMPTY = new FieldNotes(Set.of());
    /** Se guardan los nombres, para poder agregar páginas sin arruinar partidas. */
    public static final Codec<FieldNotes> CODEC = Codec.STRING.listOf().xmap(FieldNotes::read, FieldNotes::write);
    public static final StreamCodec<ByteBuf, FieldNotes> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(FieldNotes::read, FieldNotes::write);

    private static FieldNotes read(List<String> ids) {
        return new FieldNotes(Set.copyOf(ids.stream().map(FieldNotes::find).filter(Objects::nonNull).toList()));
    }

    private static Page find(String id) {
        return Arrays.stream(Page.values()).filter(page -> page.id().equals(id)).findFirst().orElse(null);
    }

    private List<String> write() {
        return pages.stream().map(Page::id).sorted().toList();
    }

    public static FieldNotes of(Player player) {
        return player.getData(ModAttachments.FIELD_NOTES);
    }

    public boolean has(Page page) {
        return pages.contains(page);
    }

    public FieldNotes with(Page page) {
        Set<Page> more = EnumSet.of(page);
        more.addAll(pages);
        return new FieldNotes(Set.copyOf(more));
    }

    public int count(Era era) {
        return (int) pages.stream().filter(page -> page.era == era).count();
    }

    /** Páginas de un episodio que hacen falta para abrir el siguiente: dos de cada tres. */
    public static int needed(Era era) {
        return (Page.of(era).size() * 2 + 1) / 3;
    }

    /** La primera parada está siempre abierta; las demás, cuando se conoce bien la anterior. */
    public boolean unlocked(Era era) {
        for (int i = 0; i < era.ordinal(); i++) {
            if (count(Era.values()[i]) < needed(Era.values()[i])) {
                return false;
            }
        }
        return true;
    }

    public static boolean canTravel(Player player, Era era) {
        return player.isCreative() || of(player).unlocked(era);
    }
}
