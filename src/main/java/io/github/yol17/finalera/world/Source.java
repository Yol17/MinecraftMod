package io.github.yol17.finalera.world;

import net.minecraft.network.chat.Component;

/** De dónde sale la fuerza para viajar. Cada época tiene un lugar fijo donde la naturaleza la da, y no todos dan lo mismo. */
public enum Source {
    STORM("storm", 35),
    DUST("dust", 40),
    FIRE("fire", 45),
    GEYSER("geyser", 50),
    AURORA("aurora", 55),
    FISSURE("fissure", 75),
    VOLCANO("volcano", 80);

    public final String id;
    /** Hasta dónde puede llenar una celda, de 0 a 100. */
    public final int limit;

    Source(String id, int limit) {
        this.id = id;
        this.limit = limit;
    }

    public static Source of(Era era) {
        return switch (era) {
            case PANTANO, BOSQUE -> STORM;
            case QUEMADO, LLANURA -> FIRE;
            case CENIZA, COSTA -> VOLCANO;
            case SALINA -> FISSURE;
            case POLAR -> AURORA;
            case SABANA -> GEYSER;
            case DESIERTO -> DUST;
        };
    }

    public Component title() {
        return Component.translatable("source.finalera." + id);
    }
}
