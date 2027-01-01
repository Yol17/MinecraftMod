package io.github.yol17.finalera.world.relief;

/** Todo lo que se sabe de una columna. */
public final class Spot {
    public enum Zone { DEEP_SEA, SHELF, SHALLOWS, BEACH, PLAIN, HILLS, RANGE }

    public enum Shore { SAND, MUD, ROCK }

    int x;
    int z;
    /** Altura del suelo, con decimales. El primer lugar libre es la parte entera. */
    public double height;
    /** El primer lugar libre arriba del agua, o cero si está seco. */
    public int water;
    public Zone zone;
    /** Qué tipo de costa toca acá. */
    public Shore shore;
    /** Cuánto de esta costa es barro y cuánto es piedra, de cero a uno. El resto es arena. */
    public double mud;
    public double stony;
    /** Bloques hasta la costa: positivos en tierra. */
    public double coast;
    /** Bloques hasta la línea de cumbres: positivos al norte. */
    public double spine;
    /** Bloques hasta la orilla del río más cercano: negativos adentro del agua. */
    public double river;
    /** Qué tan ancho es ese río. */
    public double wide;
    /** Qué tan empinado es, en bloques por bloque, y para dónde sube. */
    public double slope;
    public double upX;
    public double upZ;
    /** De cero a uno: qué tan pantanoso. */
    public double wet;
    /** Cuánto de playa y cuánto de llanura, de cero a uno. */
    public double beach;
    /** Cuánta altura de médano hay. */
    public double dune;
    /** Altura general del lugar, sin las ondulaciones ni los ríos. */
    public double base;
    /** Un bajo ancho del pantano: ahí va el cañaveral. */
    public boolean reedy;
    /** Que no se abra ninguna cueva cerca de la superficie: abajo del agua y en la llanura. */
    public boolean firm;
    /** Un canal o un claro del cañaveral: ahí no crece nada alto. */
    public boolean clear;
    /** Cuánto pedregal hay, de cero a uno, y si justo ahí quedó un bloque caído. */
    public double scree;
    public boolean boulder;
    /** Un charco de marea: se llena y se vacía. */
    public boolean pool;
    /** La altura antes de gastar las paredes finitas. */
    double solid;
    final double[] worn = {Double.NaN, Double.NaN, Double.NaN};
    boolean trimmed;
    /** Adentro de un brazo abandonado o una laguna, no de un río que corre. */
    public boolean still;

    public int feet() {
        return (int) Math.floor(height);
    }
}
