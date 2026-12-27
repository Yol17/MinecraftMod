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
        ROOTS(150, 34),
        /** Galerías por la veta de carbón, bajo el pantano. Se la encuentra por las burbujas. */
        GAS(180, 66),
        /** En la costa, detrás de una boca medio tapada por el agua. */
        LIMESTONE(230, 78);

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
    final List<BlockPos> nodes = new ArrayList<>();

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
        return kind == Kind.LIMESTONE ? 74 : mouth.getY() + 5;
    }

    int bottom() {
        return switch (kind) {
            case ROOTS -> heart.getY() - 8;
            case GAS -> 28;
            case LIMESTONE -> 44;
        };
    }

    private double inside(int x, int y, int z) {
        // En la galería la cueva sigue a la veta, que sube y baja.
        double height = kind == Kind.GAS ? y - (seam(x, z) - heart.getY()) * followed(x, y, z) : y;
        double most = -99.0;
        for (Blob blob : blobs) {
            most = Math.max(most, blob.inside(x, height, z));
        }
        double rough = Dunes.noise(x / 6.0 + shift, z / 6.0 + y / 4.0) * 1.1 + Dunes.noise(x / 2.7, z / 2.7 + y / 2.5 + shift) * 0.35;
        return most + rough;
    }

    /** Cerca de la veta la sigue del todo; subiendo hacia la boca, cada vez menos. */
    private double followed(int x, int y, int z) {
        return Math.clamp((heart.getY() + 14 - y) / 8.0, 0.0, 1.0);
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
        return inside(x, y, z) > 0.0;
    }

    /** En la segunda sala el fondo sube hasta quedar a ras del agua: ahí se puede salir. Devuelve hasta qué altura es piedra. */
    private int beach(int z) {
        int along = z - mouth.getZ();
        return along >= 53 ? 62 : along > 44 ? 62 - (int) ((53 - along) * 1.3) : 0;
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
        return kind == Kind.LIMESTONE && y <= 62;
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
