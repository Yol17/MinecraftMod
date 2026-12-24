package io.github.yol17.finalera.world;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Las partes del viaje, de la más antigua a la más nueva, con todas las paradas previstas. Termina en el meteorito. */
public enum Period {
    CARBONIFEROUS(310, 305),
    TRIASSIC(230, 205),
    JURASSIC(190, 150),
    CRETACEOUS(125, 100, 95, 70);

    /** Hace cuántos millones de años fue cada parada. Las que todavía no tienen mundo no están en {@link Era}. */
    public final List<Integer> stops;

    Period(Integer... stops) {
        this.stops = List.of(stops);
    }

    public static Period of(Era era) {
        return Arrays.stream(values()).filter(period -> period.stops.contains(era.millions)).findFirst().orElseThrow();
    }

    public Component title() {
        return Component.translatable("period.finalera." + name().toLowerCase(java.util.Locale.ROOT));
    }

    public Component description() {
        return Component.translatable("period.finalera." + name().toLowerCase(java.util.Locale.ROOT) + ".text");
    }
}
