package io.github.yol17.finalera.entity;

import software.bernie.geckolib.animatable.GeoEntity;

/** Los animales salvajes con modelo de GeckoLib que comparten movimiento, dibujo y animaciones. */
public interface Wildlife extends GeoEntity {
    Motion motion();

    /** Si es de agua, pero en tierra camina en vez de coletear. */
    default boolean walksAshore() {
        return false;
    }

    /** Una pose que manda sobre la marcha ("hide", "curl"...), o nulo. */
    default String pose() {
        return null;
    }
}
