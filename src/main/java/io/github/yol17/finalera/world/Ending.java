package io.github.yol17.finalera.world;

import net.minecraft.network.chat.Component;

/**
 * Cómo termina una época. Se ve desde adentro de la burbuja mientras la máquina junta fuerza: afuera los años pasan volando.
 * Es solo una imagen: no rompe ni cambia ningún bloque.
 */
public record Ending(Era era, int millions, int ticks) {
    private static final int LENGTH = 260;

    public static Ending of(Era era) {
        return new Ending(era, switch (era) {
            case PANTANO -> 305;
            // Se saltea el Pérmico, así que muestra lo que lo cerró: la extinción más grande de todas.
            case QUEMADO -> 252;
            case CENIZA -> 227;
            case SALINA -> 201;
            case POLAR -> 183;
            case SABANA -> 145;
            case LLANURA -> 115;
            case BOSQUE -> 96;
            case DESIERTO -> 94;
            case COSTA -> 66;
        }, era == Era.COSTA ? 360 : LENGTH);
    }

    public Component text() {
        return Component.translatable("ending.finalera." + era.millions);
    }
}
