package io.github.yol17.finalera.client.fall;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * La coreografía de la caída: dónde está la cámara, cada vidrio, cada rayo y cada número en cada instante. Es solo matemática, sin nada del
 * juego, así la misma cuenta sirve para jugar, para filmar cuadro por cuadro y para probarla suelta.
 *
 * <p>El pozo baja por el eje Z y se curva de a poco. Hay dos relojes: "story", que va de cero a {@link #END}, y "extra", que es cuánto se
 * estiró el último tramo esperando que cargue el otro lado. El tramo es siempre nuevo: los vidrios salen de su número de orden, no se repiten.
 */
public final class Descent {
    /** Cuándo se atraviesa el vidrio de cada época: Cretácico, Jurásico, Triásico, la erupción y el Carbonífero. */
    public static final float[] HITS = {1.9F, 3.75F, 5.35F, 6.75F, 8.0F};
    /** Acá se puede quedar cayendo lo que haga falta. */
    public static final float HOLD = 8.75F;
    public static final float END = 10.4F;
    /** De acá en adelante ya es todo blanco. */
    public static final float WHITE = 10.1F;
    public static final int ERAS = 6;
    /** La luz del fondo, el tono medio y la sombra del pozo en cada época. */
    private static final int[][] PALETTE = {{0xCFEBFF, 0x3F7FB0, 0x081626}, {0xFFD28A, 0xA8682A, 0x1C0F06}, {0xA8FFE0, 0x1F8A78, 0x03171A},
            {0xFFB48C, 0xA9502C, 0x200B06}, {0xFF6A26, 0x8E1C0A, 0x120303}, {0xB9D2AE, 0x3E6650, 0x060F0C}};
    /** Los años que quedan marcados en el pozo: cuáles, y en qué parte de cada tramo. */
    private static final int[][] YEARS = {{10, 40}, {70, 100}, {150, 190}, {205, 230}, {252}, {310}};
    private static final float STEP = 1.0F / 240.0F;
    private static final float GAP = 2.1F;
    private static final float SIGHT = 78.0F;
    private static final double[] DEPTH = new double[(int) (END / STEP) + 3];
    /** La boca de cada vidrio grande, y en cuántos pedazos se parte. */
    private static final float WIDE = 12.5F;
    private static final float TALL = 8.4F;

    /** Una forma ya armada: posición, distancia al borde, cara, color y normal de cada vértice, de a tres por triángulo. */
    public static final class Shape {
        public static final int STRIDE = 12;
        public final float[] data;
        public final float restX;
        public final float restY;

        Shape(List<float[]> vertices, float restX, float restY) {
            data = new float[vertices.size() * STRIDE];
            for (int i = 0; i < vertices.size(); i++) {
                System.arraycopy(vertices.get(i), 0, data, i * STRIDE, STRIDE);
            }
            this.restX = restX;
            this.restY = restY;
        }
    }

    /** Un vidrio en un instante. */
    public static final class Glass {
        public int shape;
        /** De qué época es la ventana, o menos uno si es una astilla transparente. */
        public int era;
        public int photo;
        /** De la forma a la cámara, sin girar la mirada. Por columnas. */
        public final float[] model = new float[16];
        /** Desde dónde se mira el paisaje de adentro. */
        public final float[] eye = new float[3];
        /** Cuánto se achica la forma para entrar en la foto. */
        public float scale;
        public float alpha;
        /** Hasta dónde llegaron las rajaduras desde el golpe, y cuánto brillan los bordes. */
        public float crack;
        public float rim;
        public float distance;
        /** Del vidrio grande o uno de sus pedazos: todos muestran partes de una misma ventana. */
        public boolean big;

        public float restX() {
            return big ? SHAPES.get(shape).restX : 0.0F;
        }

        /** Los sueltos apuntan un poco para abajo: si no, mostrarían casi todo cielo. */
        public float restY() {
            return big ? SHAPES.get(shape).restY - 1.3F : -0.3F;
        }
    }

    /** Un número colgado en el pozo. */
    public static final class Mark {
        public int text;
        public final float[] model = new float[16];
        public float alpha;
        /** Cuánto se desarmó, de cero a uno. */
        public float burst;
        public float distance;
    }

    /** Todo lo que hay que dibujar en un instante. */
    public static final class Frame {
        public final List<Glass> glasses = new ArrayList<>();
        public final List<Mark> marks = new ArrayList<>();
        /** Los rayos: x, y, z, a los costados (menos uno a uno) y fuerza, de a tres vértices. */
        public final List<float[]> bolts = new ArrayList<>();
        public final float[] camera = new float[3];
        /** La mirada, por columnas. */
        public final float[] view = new float[16];
        public float fov;
        public float depth;
        public float speed;
        public float clock;
        /** Las dos épocas que se ven y dónde cambia una a otra. */
        public int era;
        public float border;
        public float flash;
        public int flashColor;
        public float white;
        public float storm;
        public float embers;
        public float aberration;
        public float rush;
        public int beast = -1;
    }

    public static final List<Shape> SHAPES = new ArrayList<>();
    /** Dónde empiezan los pedazos de los vidrios grandes, las formas sueltas y las astillas. */
    private static final int PANES = 3;
    private static final int[] PANE_FROM = new int[PANES + 1];
    private static final int LOOSE = 14;
    private static final int looseFrom;
    /** Los carteles, en el orden en que se ven. */
    public static final List<String> TEXTS = new ArrayList<>();

    static {
        double at = 0.0;
        for (int i = 0; i < DEPTH.length; i++) {
            DEPTH[i] = at;
            at += speed(i * STEP) * STEP;
        }
        for (int pane = 0; pane < PANES; pane++) {
            PANE_FROM[pane] = SHAPES.size();
            shatter(new Random(900L + pane * 17L));
        }
        PANE_FROM[PANES] = looseFrom = SHAPES.size();
        Random random = new Random(41L);
        for (int i = 0; i < LOOSE; i++) {
            SHAPES.add(loose(random, i));
        }
        for (int[] years : YEARS) {
            for (int year : years) {
                TEXTS.add(String.valueOf(year));
            }
        }
    }

    // ---------- el tiempo

    private static double ease(double from, double to, double value) {
        double k = Math.clamp((value - from) / (to - from), 0.0, 1.0);
        return k * k * k * (k * (k * 6.0 - 15.0) + 10.0);
    }

    /** Bloques por segundo. Arranca suave, acelera hacia el final y se frena apenas en cada golpe, para que se alcance a ver. */
    private static double speed(double t) {
        double base = 5.0 + 10.5 * ease(0.0, 1.1, t) + 5.0 * ease(3.0, 7.0, t) + 17.0 * ease(8.2, 10.2, t);
        for (float hit : HITS) {
            double since = (t - hit - 0.1) / (t < hit + 0.1 ? 0.16 : 0.34);
            base *= 1.0 - 0.62 * Math.exp(-since * since);
        }
        return base;
    }

    private static double depth(double story) {
        double at = Math.clamp(story, 0.0, END) / STEP;
        int i = (int) at;
        return DEPTH[i] + (DEPTH[i + 1] - DEPTH[i]) * (at - i);
    }

    private static double hitDepth(int pane) {
        return depth(HITS[pane]);
    }

    /** Qué época le toca a esa profundidad. */
    private static int eraAt(double s) {
        int era = 0;
        while (era < HITS.length && s >= hitDepth(era)) {
            era++;
        }
        return era;
    }

    /** El centro del pozo. La misma cuenta está en fall_well.vsh. */
    private static double[] center(double s) {
        return new double[] {3.4 * Math.sin(0.043 * s) + 1.7 * Math.sin(0.101 * s + 1.3), 2.9 * Math.cos(0.037 * s) + 1.5 * Math.sin(0.089 * s), s};
    }

    /** Un número fijo entre cero y uno para cada cosa. */
    private static double dice(long i, int which) {
        long h = i * 0x9E3779B97F4A7C15L + which * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    public static int glow(int era) {
        return PALETTE[era][0];
    }

    public static int middle(int era) {
        return PALETTE[era][1];
    }

    public static int shadow(int era) {
        return PALETTE[era][2];
    }

    // ---------- un instante

    /** comfort: cuánto se mueve la cámara, de cero a uno, según la opción del juego. */
    public static Frame at(double story, double extra, float comfort) {
        Frame frame = new Frame();
        double clock = story + extra;
        double s = depth(story) + extra * speed(HOLD);
        frame.depth = (float) s;
        frame.clock = (float) clock;
        frame.speed = (float) speed(Math.min(story, END));
        // La cámara va un poco suelta alrededor del centro.
        double[] middle = center(s);
        double loose = 0.55 * ease(0.0, 1.5, clock);
        double x = middle[0] + loose * (Math.sin(clock * 0.9) + 0.5 * Math.sin(clock * 2.1 + 1.0));
        double y = middle[1] + loose * (Math.cos(clock * 0.7) + 0.4 * Math.sin(clock * 1.7));
        double shock = 0.0;
        double roll = 0.0;
        for (int i = 0; i < HITS.length; i++) {
            double since = story - HITS[i];
            if (since > 0.0) {
                double left = Math.exp(-since * 4.2) * (1.0 - Math.exp(-since * 60.0));
                shock += left;
                roll += left * (i % 2 == 0 ? 0.16 : -0.16) * Math.sin(since * 13.0);
            }
        }
        double end = ease(8.6, 10.0, story);
        double shake = (shock * 0.16 + end * 0.045) * comfort;
        x += shake * (Math.sin(clock * 61.0) + 0.6 * Math.sin(clock * 97.0));
        y += shake * (Math.cos(clock * 53.0) + 0.6 * Math.sin(clock * 83.0));
        roll = (roll + 0.16 * Math.sin(clock * 0.62) + 0.07 * Math.sin(clock * 1.31) + end * 0.5 * (clock - 8.6) * 0.5) * comfort;
        double[] ahead = center(s + 13.0);
        double[] forward = unit(ahead[0] - x + 0.9 * Math.sin(clock * 0.8) * comfort, ahead[1] - y + 0.7 * Math.sin(clock * 0.57 + 2.0) * comfort, 13.0);
        double[] side = unit(cross(forward, new double[] {Math.sin(roll), Math.cos(roll), 0.0}));
        double[] up = cross(side, forward);
        frame.camera[0] = (float) x;
        frame.camera[1] = (float) y;
        frame.camera[2] = (float) s;
        for (int i = 0; i < 3; i++) {
            frame.view[i * 4] = (float) side[i];
            frame.view[i * 4 + 1] = (float) up[i];
            frame.view[i * 4 + 2] = (float) -forward[i];
        }
        frame.view[15] = 1.0F;
        frame.fov = (float) (74.0 + (Math.min(shock, 1.0) * 7.0 + 5.0 * ease(0.0, 1.2, clock) + 17.0 * end) * comfort);
        frame.era = eraAt(s);
        frame.border = frame.era < HITS.length ? (float) (hitDepth(frame.era) - s) : 1000.0F;
        frame.rush = (float) (0.12 + 0.25 * Math.min(shock, 1.0) + 0.75 * end) * (0.35F + 0.65F * comfort);
        frame.aberration = (float) (0.25 + 1.1 * Math.min(shock, 1.2) + 0.8 * end) * comfort;
        frame.storm = (float) ease(7.75, 8.3, story);
        frame.embers = (float) (ease(6.3, 6.9, story) * (1.0 - ease(7.9, 8.3, story)));
        frame.white = (float) Math.max(1.0 - ease(-0.1, 0.55, clock), Math.pow(ease(9.35, WHITE + 0.2, story), 1.7));
        frame.flashColor = glow(Math.min(frame.era, ERAS - 1));
        for (float hit : HITS) {
            double since = story - hit;
            if (since > -0.03 && since < 1.0) {
                frame.flash = Math.max(frame.flash, (float) (0.5 * (since < 0.0 ? 1.0 + since / 0.03 : Math.exp(-since * 9.0))));
            }
        }
        panes(frame, story, s, clock);
        shards(frame, s, clock);
        marks(frame, s);
        storm(frame, story, clock, s);
        frame.glasses.sort((one, two) -> Float.compare(two.distance, one.distance));
        frame.marks.sort((one, two) -> Float.compare(two.distance, one.distance));
        // Qué animal anda por los paisajes en este momento.
        frame.beast = story < HITS[0] + 0.75 ? 0 : story < HITS[1] ? 1 : story > HITS[3] - 0.2 ? story < HITS[4] + 0.55 ? 2 : 3 : -1;
        return frame;
    }

    /** Los vidrios grandes, uno por época: se acercan enteros, se rajan y se parten al atravesarlos. */
    private static void panes(Frame frame, double story, double s, double clock) {
        for (int pane = 0; pane < HITS.length; pane++) {
            double place = hitDepth(pane);
            double since = story - HITS[pane];
            if (place - s > SIGHT || since > 2.6) {
                continue;
            }
            double[] middle = center(place);
            double[] before = center(place - 1.0);
            double[] forward = unit(middle[0] - before[0], middle[1] - before[1], 1.0);
            double[] right = unit(cross(forward, new double[] {0.0, 1.0, 0.0}));
            double[] up = cross(right, forward);
            // Se hamaca apenas, y queda derecho justo para el golpe.
            double sway = Math.clamp(-since * 0.11, 0.0, 0.3);
            double[][] basis = turn(new double[][] {right, up, forward}, unit(0.5, 1.0, 0.25), sway * Math.sin(clock * 1.3 + pane * 2.0));
            float alpha = (float) ease(SIGHT, SIGHT - 26.0, place - s);
            double impact = depth(HITS[pane]);
            double push = 1.0 - Math.exp(-Math.max(since, 0.0) * 1.5);
            double spread = 1.0 - Math.exp(-Math.max(since, 0.0) * 1.15);
            int kind = pane % PANES;
            for (int i = PANE_FROM[kind]; i < PANE_FROM[kind + 1]; i++) {
                Shape shape = SHAPES.get(i);
                Glass glass = new Glass();
                glass.shape = i;
                glass.era = pane + 1;
                glass.photo = 0;
                glass.big = true;
                glass.alpha = alpha;
                glass.rim = 1.0F;
                glass.crack = (float) (since > 0.0 ? 99.0 : 15.0 * Math.pow(ease(-0.62, 0.0, since), 1.4));
                long key = pane * 1000L + i;
                double px = shape.restX;
                double py = shape.restY;
                double pz = 0.0;
                double[][] own = basis;
                if (since > 0.0) {
                    // Salen para afuera y para adelante, girando: la cámara pasa entre ellos.
                    double far = Math.hypot(px, py) + 0.01;
                    double out = (4.6 + 4.5 * dice(key, 1) + 3.4 / (0.45 + far * 0.5)) * spread;
                    px += px / far * out;
                    py += py / far * out;
                    pz = (9.5 + 15.0 * dice(key, 2) * (1.0 - Math.min(far / 16.0, 0.7))) * push;
                    double spin = (2.2 + 5.5 * dice(key, 3)) * (1.0 - Math.exp(-since * 0.9));
                    own = turn(basis, unit(dice(key, 4) - 0.5 + py / far, dice(key, 5) - 0.5 - px / far, (dice(key, 6) - 0.5) * 0.8), spin);
                }
                double wx = middle[0] + basis[0][0] * px + basis[1][0] * py + basis[2][0] * pz;
                double wy = middle[1] + basis[0][1] * px + basis[1][1] * py + basis[2][1] * pz;
                double wz = impact + basis[0][2] * px + basis[1][2] * py + basis[2][2] * pz;
                place(frame, glass, own, wx, wy, wz, 1.0, 10.0, since > 0.0 ? null : basis, middle[0], middle[1], impact);
            }
        }
    }

    /** Los sueltos: cada uno tiene su número y siempre queda en el mismo lugar del pozo, que no se termina nunca. */
    private static void shards(Frame frame, double s, double clock) {
        for (long i = (long) Math.floor((s - 6.0) / GAP); i < (s + SIGHT) / GAP; i++) {
            double at = i * GAP + dice(i, 1) * 1.4;
            int era = eraAt(at);
            boolean near = i % 6 == 2;
            boolean clear = i % 4 == 1;
            boolean blocked = false;
            for (int pane = 0; pane < HITS.length; pane++) {
                // Nada delante del vidrio grande justo antes del golpe.
                double before = hitDepth(pane) - at;
                blocked |= before > -3.0 && before < 9.0;
            }
            if (i < 2 || blocked) {
                continue;
            }
            Glass glass = new Glass();
            glass.shape = looseFrom + (int) (dice(i, 2) * LOOSE);
            glass.era = clear ? -1 : dice(i, 3) < 0.2 && era < ERAS - 1 ? era + 1 : era;
            glass.photo = 1 + (int) (dice(i, 4) * 2.0);
            double size = near ? 0.8 + 0.5 * dice(i, 5) : clear ? 0.5 + 0.8 * dice(i, 5) : 1.7 + 2.3 * dice(i, 5);
            double far = near ? size * 0.9 + 1.25 : size + 2.5 + 5.5 * dice(i, 6);
            double angle = i * 2.39996 + dice(i, 7) * 0.9 + (i % 2 == 0 ? 0.28 : -0.28) * Math.sin(clock * 0.7 + i);
            double[] middle = center(at);
            double x = middle[0] + Math.cos(angle) * far;
            double y = middle[1] + Math.sin(angle) * far * 0.9;
            double z = at + 1.3 * Math.sin(clock * 0.5 + i * 1.7);
            double[][] basis = {{-1.0, 0.0, 0.0}, {0.0, 1.0, 0.0}, {0.0, 0.0, 1.0}};
            // Miran más o menos hacia el que cae, y se van dando vuelta.
            basis = turn(basis, unit(Math.sin(angle), -Math.cos(angle), 0.0), (near ? 0.5 : 0.35) + 0.45 * Math.sin(clock * (0.5 + dice(i, 8) * 0.8) + i));
            basis = turn(basis, unit(dice(i, 9) - 0.5, dice(i, 10) - 0.5, 0.35), (dice(i, 11) - 0.5) * 1.5 * clock * (near ? 1.6 : 1.0));
            glass.alpha = (float) ease(SIGHT, SIGHT - 24.0, at - s);
            glass.crack = 99.0F;
            glass.rim = clear ? 0.75F : 1.0F;
            place(frame, glass, basis, x, y, z, size, size * 1.25, null, x, y, z);
        }
    }

    /** Ubica un vidrio y calcula desde dónde se mira su paisaje. "window" es el marco de la ventana entera, si todavía no se partió. */
    private static void place(Frame frame, Glass glass, double[][] basis, double x, double y, double z, double size, double window, double[][] whole, double wx, double wy, double wz) {
        float[] camera = frame.camera;
        double dx = x - camera[0];
        double dy = y - camera[1];
        double dz = z - camera[2];
        double ahead = -(frame.view[2] * dx + frame.view[6] * dy + frame.view[10] * dz);
        double away = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (ahead < -3.0 - size * (glass.big ? 1.0 : 1.3)) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            glass.model[i] = (float) (basis[0][i] * size);
            glass.model[4 + i] = (float) (basis[1][i] * size);
            glass.model[8 + i] = (float) (basis[2][i] * size);
        }
        glass.model[12] = (float) dx;
        glass.model[13] = (float) dy;
        glass.model[14] = (float) dz;
        glass.model[15] = 1.0F;
        glass.distance = (float) away;
        // El ojo, contado desde el medio de la ventana. En los pedazos, desde donde estaría el medio de la ventana entera.
        double[][] at = whole != null ? whole : basis;
        double ex = camera[0] - (whole != null ? wx : x);
        double ey = camera[1] - (whole != null ? wy : y);
        double ez = camera[2] - (whole != null ? wz : z);
        double a = ex * at[0][0] + ey * at[0][1] + ez * at[0][2];
        double b = ex * at[1][0] + ey * at[1][1] + ez * at[1][2];
        double c = ex * at[2][0] + ey * at[2][1] + ez * at[2][2];
        double long_ = Math.sqrt(a * a + b * b + c * c) + 1.0E-4;
        // De costado la foto no alcanza: se mira como mucho así de torcido.
        double flat = Math.hypot(a, b);
        double tilt = Math.min(Math.atan2(flat, Math.abs(c)), 1.5);
        double kept = 0.72 * Math.tanh(tilt / 0.72);
        // De lejos se mira como si se estuviera más cerca; si no, adentro se vería solo el medio del paisaje.
        double reach = long_ < window ? 0.38 + 0.62 * long_ / window : Math.pow(long_ / window, 0.3);
        double e = 3.5 * reach;
        glass.eye[0] = (float) (flat < 1.0E-5 ? 0.0 : a / flat * Math.sin(kept) * e);
        glass.eye[1] = (float) (flat < 1.0E-5 ? 0.0 : b / flat * Math.sin(kept) * e);
        glass.eye[2] = (float) (3.5 - Math.cos(kept) * e);
        glass.scale = (float) (3.5 / window * size);
        frame.glasses.add(glass);
    }

    /** Los años, colgados a un costado y a otro. Al pasarles al lado se desarman. */
    private static void marks(Frame frame, double s) {
        int text = 0;
        for (int era = 0; era < ERAS; era++) {
            double from = era == 0 ? 9.0 : hitDepth(era - 1);
            double to = era < HITS.length ? hitDepth(era) : from + 42.0;
            for (int i = 0; i < YEARS[era].length; i++, text++) {
                double at = era == ERAS - 1 ? from + 25.0 : from + (to - from) * (YEARS[era].length == 1 ? 0.62 : i == 0 ? 0.3 : 0.78);
                if (at - s > 18.5 || at - s < -4.0) {
                    continue;
                }
                Mark mark = new Mark();
                mark.text = text;
                double[] middle = center(at);
                double hand = text % 2 == 0 ? -1.0 : 1.0;
                double x = middle[0] + hand * 3.3;
                double y = middle[1] + (text % 4 < 2 ? -0.9 : 1.0);
                double[][] basis = turn(new double[][] {{-1.0, 0.0, 0.0}, {0.0, 1.0, 0.0}, {0.0, 0.0, 1.0}}, new double[] {0.0, 1.0, 0.0}, -hand * 0.3);
                for (int k = 0; k < 3; k++) {
                    mark.model[k] = (float) (basis[0][k] * 0.36);
                    mark.model[4 + k] = (float) (basis[1][k] * 0.36);
                    mark.model[8 + k] = (float) (basis[2][k] * 0.36);
                }
                mark.model[12] = (float) (x - frame.camera[0]);
                mark.model[13] = (float) (y - frame.camera[1]);
                mark.model[14] = (float) (at - frame.camera[2]);
                mark.model[15] = 1.0F;
                mark.distance = (float) Math.abs(at - s);
                mark.alpha = (float) ease(18.5, 12.0, at - s);
                mark.burst = (float) Math.pow(ease(6.0, -4.0, at - s), 1.5);
                frame.marks.add(mark);
            }
        }
    }

    /** Los rayos del final, de una pared a la otra. */
    private static void storm(Frame frame, double story, double clock, double s) {
        double[] times = {6.95, 7.45, 8.28, 8.5, 8.82, 9.0, 9.22, 9.4, 9.6};
        for (int i = 0; i < times.length; i++) {
            double since = story - times[i];
            // En el tramo que se estira, los rayos siguen cayendo.
            if (since >= 0.0 && since < 0.42 && !(story >= HOLD && clock - story > 0.01 && times[i] < HOLD)) {
                bolt(frame, i, since, s);
            }
        }
        if (clock - story > 0.05) {
            double since = (clock * 1.6) % 1.0 / 1.6;
            long turn = (long) (clock * 1.6);
            if (since < 0.42 && dice(turn, 31) < 0.7) {
                bolt(frame, 100 + turn, since, s);
            }
        }
    }

    private static void bolt(Frame frame, long key, double since, double s) {
        double force = Math.exp(-since * 7.0) * (0.62 + 0.38 * Math.cos(since * 75.0));
        frame.flash = Math.max(frame.flash, (float) (0.34 * Math.exp(-since * 15.0)));
        Random random = new Random(key * 7919L + 13L);
        double angle = random.nextDouble() * Math.PI * 2.0;
        double other = angle + Math.PI + (random.nextDouble() - 0.5) * 1.5;
        // Queda clavado en su lugar del pozo, no viaja con la cámara.
        double at = s - since * frame.speed + 16.0 + random.nextDouble() * 8.0;
        double[] one = center(at);
        double[] two = center(at + 9.0);
        double[] from = {one[0] + Math.cos(angle) * 13.0, one[1] + Math.sin(angle) * 13.0, at};
        double[] to = {two[0] + Math.cos(other) * 13.0, two[1] + Math.sin(other) * 13.0, at + 9.0 * random.nextDouble()};
        branch(frame, random, from, to, 0.23, force, 4);
    }

    private static void branch(Frame frame, Random random, double[] from, double[] to, double width, double force, int forks) {
        List<double[]> points = new ArrayList<>(List.of(from, to));
        double bend = Math.sqrt(square(to[0] - from[0]) + square(to[1] - from[1]) + square(to[2] - from[2])) * 0.17;
        for (int level = 0; level < 5; level++, bend *= 0.52) {
            List<double[]> next = new ArrayList<>();
            for (int i = 0; i < points.size() - 1; i++) {
                double[] a = points.get(i);
                double[] b = points.get(i + 1);
                next.add(a);
                next.add(new double[] {(a[0] + b[0]) / 2.0 + random.nextGaussian() * bend * 0.6, (a[1] + b[1]) / 2.0 + random.nextGaussian() * bend * 0.6, (a[2] + b[2]) / 2.0 + random.nextGaussian() * bend * 0.6});
            }
            next.add(points.getLast());
            points = next;
        }
        for (int i = 0; i < points.size() - 1; i++) {
            double k = 1.0 - 0.55 * i / points.size();
            ribbon(frame, points.get(i), points.get(i + 1), width * k, force);
            if (forks > 0 && random.nextInt(9) == 0) {
                double[] a = points.get(i);
                double[] tip = {a[0] + (to[0] - from[0]) * 0.28 + random.nextGaussian() * 2.6, a[1] + (to[1] - from[1]) * 0.28 + random.nextGaussian() * 2.6, a[2] + random.nextGaussian() * 2.5};
                branch(frame, random, a, tip, width * 0.5, force * 0.7, 0);
                forks--;
            }
        }
    }

    /** Una cinta que mira a la cámara: el medio es casi blanco y alrededor tiene su resplandor. */
    private static void ribbon(Frame frame, double[] a, double[] b, double width, double force) {
        double[] p = {a[0] - frame.camera[0], a[1] - frame.camera[1], a[2] - frame.camera[2]};
        double[] q = {b[0] - frame.camera[0], b[1] - frame.camera[1], b[2] - frame.camera[2]};
        double[] across = unit(cross(new double[] {q[0] - p[0], q[1] - p[1], q[2] - p[2]}, p));
        double wide = width * 7.0;
        float[][] corners = new float[4][];
        for (int i = 0; i < 4; i++) {
            double[] base = i < 2 ? p : q;
            double hand = i % 2 == 0 ? -wide : wide;
            corners[i] = new float[] {(float) (base[0] + across[0] * hand), (float) (base[1] + across[1] * hand), (float) (base[2] + across[2] * hand), i % 2 == 0 ? -1.0F : 1.0F, (float) force};
        }
        for (int i : new int[] {0, 1, 2, 2, 1, 3}) {
            frame.bolts.add(corners[i]);
        }
    }

    // ---------- las formas

    /** Parte un vidrio grande como se parte de verdad: pedazos chicos donde pega y cada vez más largos hacia el borde. */
    private static void shatter(Random random) {
        List<double[]> outline = new ArrayList<>();
        int sides = 13;
        for (int i = 0; i < sides; i++) {
            double angle = (i + random.nextDouble() * 0.6) * Math.PI * 2.0 / sides;
            double far = 0.86 + random.nextDouble() * 0.2;
            outline.add(new double[] {Math.cos(angle) * WIDE * far, Math.sin(angle) * TALL * far});
        }
        outline = hull(outline);
        List<double[]> seeds = new ArrayList<>();
        int[] many = {3, 7, 9, 10};
        double[] rings = {0.9, 2.9, 5.9, 9.6};
        for (int ring = 0; ring < many.length; ring++) {
            double phase = random.nextDouble() * 6.0;
            for (int i = 0; i < many[ring]; i++) {
                double angle = phase + (i + (random.nextDouble() - 0.5) * 0.6) * Math.PI * 2.0 / many[ring];
                double far = rings[ring] * (0.82 + random.nextDouble() * 0.36);
                seeds.add(new double[] {Math.cos(angle) * far, Math.sin(angle) * far * 0.8});
            }
        }
        for (double[] seed : seeds) {
            List<double[]> cell = outline;
            for (double[] other : seeds) {
                if (other != seed) {
                    cell = cut(cell, (seed[0] + other[0]) / 2.0, (seed[1] + other[1]) / 2.0, other[0] - seed[0], other[1] - seed[1]);
                }
            }
            if (cell.size() >= 3) {
                SHAPES.add(slab(cell, 0.16, 0.2, random, outline));
            }
        }
    }

    private static Shape loose(Random random, int i) {
        List<double[]> points = new ArrayList<>();
        int sides = 4 + random.nextInt(4);
        double thin = 0.5 + random.nextDouble() * 0.4;
        double phase = random.nextDouble() * 6.0;
        for (int k = 0; k < sides; k++) {
            double angle = phase + (k + random.nextDouble() * 0.75) * Math.PI * 2.0 / sides;
            points.add(new double[] {Math.cos(angle) * (k == 0 ? 1.25 : 1.0), Math.sin(angle) * thin * (k == 1 ? 1.2 : 1.0)});
        }
        List<double[]> hull = hull(points);
        return slab(hull, 0.05, 0.085, random, hull);
    }

    /** La parte de un polígono que queda de este lado de una recta. */
    private static List<double[]> cut(List<double[]> polygon, double x, double y, double nx, double ny) {
        List<double[]> kept = new ArrayList<>();
        for (int i = 0; i < polygon.size(); i++) {
            double[] a = polygon.get(i);
            double[] b = polygon.get((i + 1) % polygon.size());
            double da = (a[0] - x) * nx + (a[1] - y) * ny;
            double db = (b[0] - x) * nx + (b[1] - y) * ny;
            if (da <= 0.0) {
                kept.add(a);
            }
            if (da * db < 0.0) {
                double k = da / (da - db);
                kept.add(new double[] {a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k});
            }
        }
        return kept;
    }

    private static List<double[]> hull(List<double[]> points) {
        List<double[]> sorted = new ArrayList<>(points);
        sorted.sort((a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));
        List<double[]> hull = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = hull.size();
            for (double[] p : sorted) {
                while (hull.size() >= start + 2) {
                    double[] a = hull.get(hull.size() - 2);
                    double[] b = hull.getLast();
                    if ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]) > 0.0) {
                        break;
                    }
                    hull.removeLast();
                }
                hull.add(p);
            }
            hull.removeLast();
            sorted = sorted.reversed();
        }
        return hull;
    }

    /** Un vidrio con espesor: dos caras con el borde biselado y los cantos. */
    private static Shape slab(List<double[]> polygon, double thick, double bevel, Random random, List<double[]> outline) {
        double cx = 0.0;
        double cy = 0.0;
        for (double[] p : polygon) {
            cx += p[0] / polygon.size();
            cy += p[1] / polygon.size();
        }
        int n = polygon.size();
        float tone = random.nextFloat();
        List<float[]> out = new ArrayList<>();
        double[][] inner = new double[n][];
        for (int i = 0; i < n; i++) {
            double[] p = polygon.get(i);
            double reach = Math.hypot(p[0] - cx, p[1] - cy);
            double k = Math.max(0.35, 1.0 - bevel * 1.25 / reach);
            inner[i] = new double[] {cx + (p[0] - cx) * k, cy + (p[1] - cy) * k};
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double[] a = polygon.get(i);
            double[] b = polygon.get(j);
            double length = Math.hypot(b[0] - a[0], b[1] - a[1]) + 1.0E-6;
            double nx = (b[1] - a[1]) / length;
            double ny = -(b[0] - a[0]) / length;
            if (nx * (a[0] - cx) + ny * (a[1] - cy) < 0.0) {
                nx = -nx;
                ny = -ny;
            }
            // El borde de afuera de la ventana entera brilla siempre; los de adentro, recién cuando se raja.
            float rim = onEdge(a, b, outline) ? 1.0F : 0.0F;
            for (int face = -1; face <= 1; face += 2) {
                double z = face * thick / 2.0;
                float[] normal = {(float) (nx * 0.62), (float) (ny * 0.62), face * 0.78F};
                float[] flat = {0.0F, 0.0F, face};
                float[] oa = vertex(a, cx, cy, z * 0.55, 0.0F, 0.0F, rim, tone, normal);
                float[] ob = vertex(b, cx, cy, z * 0.55, 0.0F, 0.0F, rim, tone, normal);
                float[] ia = vertex(inner[i], cx, cy, z, 1.0F, 0.0F, rim, tone, flat);
                float[] ib = vertex(inner[j], cx, cy, z, 1.0F, 0.0F, rim, tone, flat);
                out.addAll(List.of(oa, ob, ib, oa, ib, ia));
                // El medio repite la marca del borde en los tres, para que no se corra.
                out.addAll(List.of(ia, ib, vertex(new double[] {cx, cy}, cx, cy, z, 1.0F + (float) Math.hypot(inner[i][0] - cx, inner[i][1] - cy), 0.0F, rim, tone, flat)));
            }
            float[] edge = {(float) nx, (float) ny, 0.0F};
            float[] fa = vertex(a, cx, cy, thick * 0.275, 0.0F, 1.0F, rim, tone, edge);
            float[] fb = vertex(b, cx, cy, thick * 0.275, 0.0F, 1.0F, rim, tone, edge);
            float[] ba = vertex(a, cx, cy, -thick * 0.275, 1.0F, 1.0F, rim, tone, edge);
            float[] bb = vertex(b, cx, cy, -thick * 0.275, 1.0F, 1.0F, rim, tone, edge);
            out.addAll(List.of(fa, fb, bb, fa, bb, ba));
        }
        return new Shape(out, (float) cx, (float) cy);
    }

    private static boolean onEdge(double[] a, double[] b, List<double[]> outline) {
        double x = (a[0] + b[0]) / 2.0;
        double y = (a[1] + b[1]) / 2.0;
        for (int i = 0; i < outline.size(); i++) {
            double[] p = outline.get(i);
            double[] q = outline.get((i + 1) % outline.size());
            double length = Math.hypot(q[0] - p[0], q[1] - p[1]);
            if (Math.abs((q[0] - p[0]) * (y - p[1]) - (q[1] - p[1]) * (x - p[0])) / length < 1.0E-3) {
                return true;
            }
        }
        return false;
    }

    private static float[] vertex(double[] p, double cx, double cy, double z, float edge, float face, float rim, float tone, float[] normal) {
        return new float[] {(float) (p[0] - cx), (float) (p[1] - cy), (float) z, edge, face, rim, tone, 0.0F, 1.0F, normal[0], normal[1], normal[2]};
    }

    // ---------- vectores

    private static double square(double value) {
        return value * value;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double... v) {
        double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) + 1.0E-9;
        return new double[] {v[0] / length, v[1] / length, v[2] / length};
    }

    /** Gira los tres ejes alrededor de otro, dado en esos mismos ejes. */
    private static double[][] turn(double[][] basis, double[] axis, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double x = axis[0];
        double y = axis[1];
        double z = axis[2];
        double[][] r = {{cos + x * x * (1 - cos), x * y * (1 - cos) + z * sin, x * z * (1 - cos) - y * sin},
                {x * y * (1 - cos) - z * sin, cos + y * y * (1 - cos), y * z * (1 - cos) + x * sin},
                {x * z * (1 - cos) + y * sin, y * z * (1 - cos) - x * sin, cos + z * z * (1 - cos)}};
        double[][] out = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                out[i][k] = r[i][0] * basis[0][k] + r[i][1] * basis[1][k] + r[i][2] * basis[2][k];
            }
        }
        return out;
    }

    private Descent() {
    }
}
