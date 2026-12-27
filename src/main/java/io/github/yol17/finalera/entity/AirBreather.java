package io.github.yol17.finalera.entity;

/** Los que viven en el agua pero tienen pulmones: cada tanto suben a tomar aire. */
public interface AirBreather {
    /** Si ya tiene que ir subiendo. */
    boolean needsAir();

    /** Llenó los pulmones. */
    void breathed();
}
