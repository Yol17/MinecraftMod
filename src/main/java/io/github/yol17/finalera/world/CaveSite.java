package io.github.yol17.finalera.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Una cueva del Carbonífero, descrita con cuentas y no con bloques: preguntando por un lugar cualquiera se sabe si es hueco.
 * Así cada chunk hace solo su pedazo y los pedazos coinciden.
 */
public final class CaveSite {
    public enum Kind {
        /** Bajo los árboles gigantes. Se baja por un tocón hueco. */
        ROOTS(210, 34),
        /** Galerías por la veta de carbón, bajo el pantano. Se la encuentra por las burbujas. */
        GAS(240, 72),
        /** En la costa, detrás de una boca medio tapada por el agua. */
        LIMESTONE(200, 78),
        /** Una mina natural en la ladera de la cordillera: galerías que siguen la antracita, y un pozo. */
        MINE(230, 66),
        /** Bajo el Bosque muerto: la veta prendida fuego. Se la encuentra por el humo. */
        EMBERS(220, 70),
        // Las cavernas grandes.
        /** Agua oscura y quieta, con islas de piedra. */
        LAKE(520, 62),
        /** Techo alto, para que crezcan columnas. */
        COLUMNS(520, 56),
        /** El techo se vino abajo: hay cielo, y una rampa para salir. */
        SKYLIGHT(420, 56),
        /** En la pizarra del fondo, donde la roca es más vieja que el Carbonífero. */
        PETRIFIED(560, 70);

        public boolean isCavern() {
            return ordinal() >= LAKE.ordinal();
        }

        /** Una por casilla de este lado, si el lugar da. */
        public final int cell;
        /** Hasta dónde llega desde la boca, en horizontal. */
        public final int reach;

        Kind(int cell, int reach) {
            this.cell = cell;
            this.reach = reach;
        }
    }

    /** Un tramo redondeado entre dos puntos. {@code squash} lo achata de arriba a abajo. */
    record Blob(double ax, double ay, double az, double bx, double by, double bz, double radius, double squash) {
        /** Bloques hacia adentro; negativo si está afuera. */
        double inside(double x, double y, double z) {
            double ex = bx - ax;
            double ey = by - ay;
            double ez = bz - az;
            double length = ex * ex + ey * ey + ez * ez;
            double t = length < 0.01 ? 0.0 : Math.clamp(((x - ax) * ex + (y - ay) * ey + (z - az) * ez) / length, 0.0, 1.0);
            double dx = x - ax - ex * t;
            double dy = (y - ay - ey * t) / squash;
            double dz = z - az - ez * t;
            return radius - Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    public final Kind kind;
    /** La entrada, a la altura del suelo. */
    public final BlockPos mouth;
    /** El medio de la sala principal. */
    public final BlockPos heart;
    final long seed;
    final double shift;
    final List<Blob> blobs = new ArrayList<>();
    /** Los rincones del gas y, en la cueva de raíces, las puntas de las raíces grandes. */
    public final List<BlockPos> nodes = new ArrayList<>();
    /** El ancho de cada isla del lago. */
    final List<Double> sizes = new ArrayList<>();
    /** Las otras salas del mar petrificado. */
    final List<BlockPos> halls = new ArrayList<>();

    CaveSite(Kind kind, BlockPos mouth, BlockPos heart, long seed) {
        this.kind = kind;
        this.mouth = mouth;
        this.heart = heart;
        this.seed = seed;
        this.shift = Math.floorMod(seed, 5000L);
    }

    void add(double ax, double ay, double az, double bx, double by, double bz, double radius, double squash) {
        blobs.add(new Blob(ax, ay, az, bx, by, bz, radius, squash));
    }

    /** Hasta qué altura hay que cuidar: más arriba es cielo abierto. */
    int top() {
        if (kind.isCavern() && kind != Kind.SKYLIGHT) {
            return heart.getY() + 17;
        }
        return kind == Kind.LIMESTONE ? 74 : mouth.getY() + (kind == Kind.MINE ? 9 : 5);
    }

    int bottom() {
        return switch (kind) {
            case ROOTS -> heart.getY() - 8;
            case GAS -> 28;
            case LIMESTONE -> 44;
            case MINE -> heart.getY() - 8;
            case EMBERS -> 44;
            case LAKE, COLUMNS, PETRIFIED, SKYLIGHT -> heart.getY() - 18;
        };
    }

    private double inside(int x, int y, int z) {
        // En la galería la cueva sigue a la veta, que sube y baja.
        double height = kind == Kind.GAS || kind == Kind.EMBERS ? y + BasinRocks.sway(x, z) * followed(y) : y;
        double most = -99.0;
        for (Blob blob : blobs) {
            most = Math.max(most, blob.inside(x, height, z));
        }
        // La rugosidad no llega a cambiar esto: no hace falta calcularla.
        if (Math.abs(most) > 1.6) {
            return most;
        }
        double rough = Dunes.noise(x / 6.0 + shift, z / 6.0 + y / 4.0) * 1.1 + Dunes.noise(x / 2.7, z / 2.7 + y / 2.5 + shift) * 0.35;
        return most + rough;
    }

    /** Cerca de la veta la sigue del todo; subiendo hacia la boca, cada vez menos. */
    private double followed(int y) {
        return kind == Kind.EMBERS ? Math.clamp((heart.getY() + 10 - y) / 6.0, 0.0, 1.0) : Math.clamp((heart.getY() + 14 - y) / 8.0, 0.0, 1.0);
    }

    /** Cuántos bloques arriba de la veta de esta cueva está ese lugar. */
    int aboveSeam(int x, int y, int z) {
        return y - (heart.getY() - BasinRocks.sway(x, z));
    }

    // ---- La senda

    /** Un tramo de senda, con la altura de los pies en cada punta. */
    private record Step(double ax, double ay, double az, double bx, double by, double bz) {
    }

    private final List<Step> trail = new ArrayList<>();
    private static final double TRAIL_WIDE = 1.7;

    /** Sigue la senda hasta ahí. Por la senda siempre se puede caminar, por más rugosas que salgan las paredes. */
    void walk(double ax, double ay, double az, double bx, double by, double bz) {
        trail.add(new Step(ax, ay, az, bx, by, bz));
    }

    /** La altura de los pies en esa columna de la senda, o {@link Integer#MIN_VALUE} si no pasa por ahí. */
    public int trail(int x, int z) {
        double nearest = TRAIL_WIDE;
        int feet = Integer.MIN_VALUE;
        for (Step step : trail) {
            double ex = step.bx - step.ax;
            double ez = step.bz - step.az;
            double t = Math.clamp(((x - step.ax) * ex + (z - step.az) * ez) / (ex * ex + ez * ez), 0.0, 1.0);
            double far = Math.hypot(x - step.ax - ex * t, z - step.az - ez * t);
            if (far < nearest) {
                nearest = far;
                feet = (int) Math.round(step.ay + (step.by - step.ay) * t);
            }
        }
        return feet;
    }

    // ---- El pozo de la mina

    /** El eje del pozo, o nulo si esta cueva no tiene. */
    public BlockPos pit;
    double pitHole = 2.6;
    double pitWide = 6.4;

    /** El piso de la primera sala que quedó sin nada abajo: una cáscara de un bloque alrededor del pozo. */
    boolean isCrust(int x, int y, int z) {
        if (pit == null || y != pit.getY()) {
            return false;
        }
        double far = Math.hypot(x - pit.getX(), z - pit.getZ()) + Dunes.noise(x / 3.0 + shift, z / 3.0) * 0.9;
        return far > pitHole && far < pitWide;
    }

    /** Lo hueco del pozo y lo que hay justo arriba. */
    private boolean isPit(int x, int y, int z) {
        if (pit == null || y > pit.getY() + 3 || y < heart.getY() - 4) {
            return false;
        }
        return Math.hypot(x - pit.getX(), z - pit.getZ()) + Dunes.noise(x / 3.0 + shift, z / 3.0) * 0.9 < (y < pit.getY() ? pitWide : pitWide + 0.6);
    }

    /** La altura de la veta de carbón en ese lugar. Es la misma cuenta que las capas de la cuenca. */
    static int seam(int x, int z) {
        return 39 - BasinRocks.sway(x, z);
    }

    public boolean open(int x, int y, int z) {
        if (y > top() || y < bottom()) {
            return false;
        }
        if (kind == Kind.LIMESTONE && y <= beach(z)) {
            return false;
        }
        int feet = trail.isEmpty() ? Integer.MIN_VALUE : trail(x, z);
        if (feet != Integer.MIN_VALUE && y < feet + 3 && y > feet - (kind == Kind.SKYLIGHT ? 60 : 9)) {
            return y >= feet;
        }
        if (isCrust(x, y, z)) {
            return false;
        }
        if (kind == Kind.COLUMNS && isPillar(x, y, z)) {
            return false;
        }
        if (kind == Kind.SKYLIGHT && isRubble(x, y, z)) {
            return false;
        }
        if (kind == Kind.LAKE && isIsland(x, y, z)) {
            return false;
        }
        return isPit(x, y, z) || inside(x, y, z) > 0.0;
    }

    /** En la segunda sala el fondo sube hasta quedar a ras del agua: ahí se puede salir. Devuelve hasta qué altura es piedra. */
    private int beach(int z) {
        int along = z - mouth.getZ();
        return along >= 53 ? 62 : along > 44 ? 62 - (int) ((53 - along) * 1.3) : 0;
    }

    /** Hasta dónde llega el agua del lago. */
    public static final int LAKE_LEVEL = 9;

    private double pillarShare = 0.42;
    private double pillarThin = 0.7;
    private double pillarMore = 1.5;
    /** Cuántas columnas finas, de punta a punta, por bloque de piso. */
    double slender = 0.012;

    void pillars(double share, double thin, double more, double slender) {
        pillarShare = share;
        pillarThin = thin;
        pillarMore = more;
        this.slender = slender;
    }

    /** Los pilares gruesos del salón: uno cada tanto, más anchos arriba y abajo. */
    boolean isPillar(int x, int y, int z) {
        int column = Math.floorDiv(x, 9);
        int row = Math.floorDiv(z, 9);
        for (int i = 0; i < 9; i++) {
            int c = column + i % 3 - 1;
            int r = row + i / 3 - 1;
            double pick = roll(c, 0, r, 21);
            if (pick > pillarShare) {
                continue;
            }
            double px = c * 9 + 1.5 + roll(c, 1, r, 21) * 6.0;
            double pz = r * 9 + 1.5 + roll(c, 2, r, 21) * 6.0;
            // El medio queda libre.
            if (Math.hypot(px - heart.getX(), pz - heart.getZ()) < 8.0) {
                continue;
            }
            double wide = pillarThin + roll(c, 3, r, 21) * pillarMore;
            double end = Math.abs(y - heart.getY()) / 13.0;
            double far = Math.hypot(x + 0.5 - px, z + 0.5 - pz) + Dunes.noise(x / 3.0 + shift, z / 3.0 + y / 5.0) * 0.35;
            if (far < wide + end * end * end * 2.4) {
                return true;
            }
        }
        return false;
    }

    /** Lo que cayó con el techo: una loma justo abajo del agujero. */
    boolean isRubble(int x, int y, int z) {
        double far = Math.hypot(x - heart.getX(), z - heart.getZ()) + Dunes.noise(x / 5.0 + shift, z / 5.0) * 1.8;
        return y < heart.getY() - 5 - Math.max(0.0, far - 2.0) * 0.75;
    }

    private boolean isIsland(int x, int y, int z) {
        if (y > LAKE_LEVEL + 5) {
            return false;
        }
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos node = nodes.get(i);
            double far = Math.hypot(x - node.getX(), z - node.getZ()) + Dunes.noise(x / 4.0 + shift, z / 4.0) * 1.3;
            if (y < node.getY() - Math.max(0.0, far - sizes.get(i)) * 0.8) {
                return true;
            }
        }
        return false;
    }

    /** Piedra que da a la cueva. */
    boolean isWall(int x, int y, int z) {
        if (open(x, y, z)) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (open(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ())) {
                return true;
            }
        }
        return false;
    }

    public boolean isFlooded(int y) {
        return kind == Kind.LIMESTONE && y <= 62 || kind == Kind.LAKE && y <= LAKE_LEVEL;
    }

    /** Un número fijo para cada lugar, de 0 a 1. {@code salt} separa una pregunta de otra. */
    double roll(int x, int y, int z, int salt) {
        long value = net.minecraft.util.Mth.getSeed(x, y, z) ^ seed + salt * 0x9E3779B97F4A7C15L;
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return ((value ^ value >>> 31) >>> 11) * 0x1.0p-53;
    }

    @Override
    public String toString() {
        return kind + " boca " + mouth.toShortString() + " sala " + heart.toShortString();
    }
}
