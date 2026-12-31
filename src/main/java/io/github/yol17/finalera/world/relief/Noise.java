package io.github.yol17.finalera.world.relief;

/** Ruido suave propio, para no depender del juego. */
final class Noise {
    private final long seed;

    Noise(long seed) {
        this.seed = seed * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL;
    }

    private long mix(int x, int z, int salt) {
        long h = seed + x * 0xBF58476D1CE4E5B9L + z * 0x94D049BB133111EBL + salt * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    /** Un número fijo de 0 a 1 para cada lugar. */
    double hash(int x, int z, int salt) {
        return (mix(x, z, salt) >>> 11) * 0x1.0p-53;
    }

    private double slope(int x, int z, int salt, double dx, double dz) {
        int turn = (int) (mix(x, z, salt) & 15);
        return switch (turn & 7) {
            case 0 -> dx + dz;
            case 1 -> dx - dz;
            case 2 -> -dx + dz;
            case 3 -> -dx - dz;
            case 4 -> dx * 1.4142;
            case 5 -> -dx * 1.4142;
            case 6 -> dz * 1.4142;
            default -> -dz * 1.4142;
        };
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private double cell(double x, double z, int px, int pz, int salt) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double u = x - x0;
        double v = z - z0;
        int x1 = x0 + 1;
        int z1 = z0 + 1;
        if (px > 0) {
            x0 = Math.floorMod(x0, px);
            x1 = Math.floorMod(x1, px);
            z0 = Math.floorMod(z0, pz);
            z1 = Math.floorMod(z1, pz);
        }
        double a = fade(u);
        double b = fade(v);
        double low = slope(x0, z0, salt, u, v) * (1 - a) + slope(x1, z0, salt, u - 1, v) * a;
        double high = slope(x0, z1, salt, u, v - 1) * (1 - a) + slope(x1, z1, salt, u - 1, v - 1) * a;
        return low * (1 - b) + high * b;
    }

    /** De -1 a 1, más o menos. "size" es el tamaño de las manchas, en bloques. */
    double at(double x, double z, double size, int salt) {
        return cell(x / size + salt * 17.31, z / size - salt * 9.7, 0, 0, salt) * 1.35;
    }

    /** Igual, pero se repite con la grilla. Se dice cuántas manchas entran de cada lado. */
    double loop(double x, double n, int across, int along, int salt) {
        return cell(x / Relief.WX * across, n / Relief.WZ * along, across, along, salt) * 1.35;
    }
}
