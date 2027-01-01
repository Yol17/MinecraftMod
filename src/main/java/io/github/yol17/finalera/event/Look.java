package io.github.yol17.finalera.event;

/** Cómo se ve y se oye el mundo en cada momento de un evento. Lo manda el servidor; lo dibuja client/EventSky. */
public enum Look {
    NONE,
    /** Antes de la tormenta: silencio, cielo verde oscuro y nada de viento. */
    HUSH,
    /** La tormenta gigante. */
    RAGE,
    /** Antes del temblor: los animales inquietos y un ruido grave. */
    UNEASE,
    /** Tiembla. */
    SHAKE,
    /** La grieta cruje antes de cerrarse: apenas se mueve. */
    CREAK,
    /** Tormenta seca: cielo marrón. */
    GLOOM,
    /** El monte ardiendo: el mismo cielo, con humo. */
    BLAZE,
    /** Sequía: cielo claro, sin una nube. */
    DROUGHT
}
