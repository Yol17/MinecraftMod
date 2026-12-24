package io.github.yol17.finalera.entity;

import software.bernie.geckolib.animatable.GeoEntity;

/** Los animales salvajes con modelo de GeckoLib que comparten movimiento, dibujo y animaciones. */
public interface Wildlife extends GeoEntity {
    Motion motion();

    /** Una pose que manda sobre la marcha ("hide", "curl"...), o nulo. */
    default String pose() {
        return null;
    }
}
