package io.github.yol17.finalera.world.relief;

import java.util.Arrays;

/**
 * El relieve del Carbonífero, hecho por el agua. Se levanta una cordillera y se deja correr la lluvia: cada lugar manda su agua al vecino más bajo, el
 * agua se junta y, donde hay más, cava más. De ahí salen la línea de cumbres, los ramales, los valles y los ríos, que por eso siempre bajan.
 * Es una sola cuenta por mundo y por época, sobre una grilla que se repite cada tantos miles de bloques. No usa nada del juego.
 */
public final class Relief {
    /** De una cordillera a la siguiente, de sur a norte. */
    public static final int PERIOD = 5632;
    static final int WX = 8192;
    static final int WZ = PERIOD * 2;
    static final int CELL = 16;
    static final int NX = WX / CELL;
    static final int NZ = WZ / CELL;
    private static final int N = NX * NZ;
    /** El cero del mundo cae en plena llanura. */
    static final double ORIGIN = 1950.0;
    /** El primer lugar libre arriba del agua del mar. */
    public static final int SEA = 63;
    private static final int TRIMS = 2;
    /** Cuántos bloques al norte y al sur de las cumbres está la costa. */
    final double northCoast;
    final double southCoast;

    final boolean dry;
    /** Los mundos que ya se exploraron con la primera forma (la 0.48) la conservan, así no quedan cortes. */
    final boolean first;
    final long seed;
    final Noise noise;
    /** Altura del terreno sin ríos, distancia a la costa (positiva en tierra), y distancia a las cumbres (positiva al norte). */
    final float[] ground = new float[N];
    final float[] coast = new float[N];
    final float[] spine = new float[N];
    final Rivers rivers;

    public Relief(boolean dry, long seed) {
        this(dry, seed, false);
    }

    public Relief(boolean dry, long seed, boolean first) {
        this.dry = dry;
        this.first = first;
        this.seed = seed;
        noise = new Noise(seed);
        northCoast = dry ? 2680.0 : 2450.0;
        southCoast = dry ? 1420.0 : 1280.0;
        Flow flow = erode();
        rivers = new Rivers(this, flow);
    }

    /** Distancia a las cumbres. La línea ondula. */
    private double spine(double x, double n) {
        double bend = noise.loop(x, n, 4, 4, 11) * 420.0 + noise.loop(x, n, 13, 14, 12) * 130.0;
        double s = (n + bend) % PERIOD;
        if (s < 0.0) {
            s += PERIOD;
        }
        return s > PERIOD * 0.62 ? s - PERIOD : s;
    }

    static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /** De cero a uno entre esos dos valores, sin quiebres. */
    public static double fade(double from, double to, double value) {
        return smooth(from, to, value);
    }

    public boolean isFirst() {
        return first;
    }

    public boolean isDry() {
        return dry;
    }

    static double mix(double t, double from, double to) {
        return from + (to - from) * t;
    }

    /** Cuánto se levanta cada lugar: mucho en el eje, un poco en las lomas y casi nada en la llanura. */
    private double uplift(double x, double n, double s) {
        double far = Math.abs(s);
        // A lo largo de la cadena hay macizos y también tramos más bajos: ahí quedan los pasos.
        double along = 1.0 + noise.loop(x, n, 9, 3, 21) * 0.75 + noise.loop(x, n, 23, 9, 22) * 0.35;
        double wide = s > 0.0 ? 1.0 : 0.86;
        double core = Math.exp(-Math.pow(far / (430.0 * wide), 2.0)) * Math.max(0.35, along);
        double middle = Math.exp(-Math.pow(far / (820.0 * wide), 2.0)) * 0.36;
        double hills = (1.0 - smooth(1000.0 * wide, 1850.0 * wide, far)) * 0.13 * (1.0 + noise.loop(x, n, 18, 26, 23));
        return core + middle + hills + 0.0035;
    }

    /** Lo que queda de la simulación: a dónde manda el agua cada casilla, cuánta le llega y en qué orden recorrerlas. */
    static final class Flow {
        int nx;
        int nz;
        double cell;
        float[] height;
        boolean[] sea;
        int[] next;
        float[] area;
        /** De la costa hacia arriba. */
        int[] order;
        int count;
    }

    private Flow erode() {
        // Primero a grandes rasgos y después en detalle: es mucho más rápido.
        Flow rough = start(2);
        for (int i = 0; i < 70; i++) {
            step(rough, 2.2, i < 10 || i % 3 == 0);
        }
        Flow fine = start(1);
        for (int j = 0; j < fine.nz; j++) {
            for (int i = 0; i < fine.nx; i++) {
                int at = j * fine.nx + i;
                if (!fine.sea[at]) {
                    fine.height[at] = (float) Math.max(0.01, sample(rough.height, rough.nx, rough.nz, (i - 0.5) / 2.0, (j - 0.5) / 2.0)) + (float) (hash(i, j, 5) * 0.02);
                }
            }
        }
        for (int i = 0; i < 26; i++) {
            step(fine, 0.8, i % 3 == 0);
        }
        shape(fine);
        return fine;
    }

    private Flow start(int scale) {
        Flow flow = new Flow();
        flow.nx = NX / scale;
        flow.nz = NZ / scale;
        flow.cell = CELL * scale;
        int size = flow.nx * flow.nz;
        flow.height = new float[size];
        flow.sea = new boolean[size];
        flow.next = new int[size];
        flow.area = new float[size];
        flow.order = new int[size];
        uplift = new float[size];
        for (int j = 0; j < flow.nz; j++) {
            for (int i = 0; i < flow.nx; i++) {
                int at = j * flow.nx + i;
                double x = i * flow.cell;
                double n = j * flow.cell;
                double s = spine(x, n);
                double bays = noise.loop(x, n, 14, 18, 31) * 150.0 + noise.loop(x, n, 41, 56, 32) * 45.0;
                double land = s > 0.0 ? northCoast - s + bays : southCoast + s + bays * 0.7;
                flow.sea[at] = land < 0.0;
                uplift[at] = (float) (uplift(x, n, s) * (0.8 + 0.4 * hash(i, j, 7)));
                flow.height[at] = flow.sea[at] ? 0.0F : (float) (land * 0.0004 + hash(i, j, 3) * 0.05);
                if (scale == 1) {
                    spine[at] = (float) s;
                    coast[at] = (float) land;
                }
            }
        }
        return flow;
    }

    private float[] uplift;
    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1};
    private static final int[] DZ = {0, 1, 1, 1, 0, -1, -1, -1};

    double hash(int i, int j, int salt) {
        return noise.hash(i, j, salt);
    }

    /** Un rato de lluvia. El agua se reparte desde la costa hacia arriba, así ninguna casilla queda sin salida. */
    private void step(Flow flow, double time, boolean reroute) {
        if (reroute) {
            route(flow);
        }
        double erode = 0.14;
        for (int k = 0; k < flow.count; k++) {
            int at = flow.order[k];
            int next = flow.next[at];
            if (next == at) {
                continue;
            }
            double run = distance(flow, at, next);
            double cut = erode * time * Math.sqrt(flow.area[at]) / run * 16.0;
            double lifted = flow.height[at] + time * uplift[at];
            flow.height[at] = (float) Math.max(flow.height[next] + 1.0E-4, (lifted + cut * flow.height[next]) / (1.0 + cut));
        }
        // La tierra también se resbala de a poco.
        float[] old = flow.height.clone();
        double creep = 0.005 * time;
        for (int j = 0; j < flow.nz; j++) {
            for (int i = 0; i < flow.nx; i++) {
                int at = j * flow.nx + i;
                if (flow.sea[at]) {
                    continue;
                }
                int left = j * flow.nx + (i + flow.nx - 1) % flow.nx;
                int right = j * flow.nx + (i + 1) % flow.nx;
                int down = (j + flow.nz - 1) % flow.nz * flow.nx + i;
                int up = (j + 1) % flow.nz * flow.nx + i;
                flow.height[at] = (float) (old[at] + creep * (old[left] + old[right] + old[down] + old[up] - 4.0 * old[at]));
            }
        }
    }

    private double jitter(int at, int nx, int axis) {
        return (hash(at % nx, at / nx, 40 + axis) - 0.5) * 0.6;
    }

    private double distance(Flow flow, int from, int to) {
        double dx = to % flow.nx - from % flow.nx;
        double dz = to / flow.nx - from / flow.nx;
        dx -= Math.rint(dx / flow.nx) * flow.nx;
        dz -= Math.rint(dz / flow.nz) * flow.nz;
        dx += jitter(to, flow.nx, 0) - jitter(from, flow.nx, 0);
        dz += jitter(to, flow.nx, 1) - jitter(from, flow.nx, 1);
        return Math.max(0.4, Math.hypot(dx, dz)) * flow.cell;
    }

    /** Llena los pozos desde la costa y anota a dónde va el agua de cada casilla. */
    private void route(Flow flow) {
        int size = flow.nx * flow.nz;
        boolean[] seen = new boolean[size];
        Heap open = new Heap();
        flow.count = 0;
        for (int at = 0; at < size; at++) {
            flow.area[at] = flow.sea[at] ? 0.0F : (float) (flow.cell * flow.cell / 256.0);
            flow.next[at] = at;
            if (flow.sea[at]) {
                seen[at] = true;
                for (int side = 0; side < 8; side++) {
                    if (!flow.sea[near(flow, at, side)]) {
                        open.add(key(0.0F, at));
                        break;
                    }
                }
            }
        }
        while (!open.isEmpty()) {
            int at = (int) (open.poll() & 0xFFFFFFFFL);
            if (!flow.sea[at]) {
                flow.order[flow.count++] = at;
            }
            for (int side = 0; side < 8; side++) {
                int to = near(flow, at, side);
                if (!seen[to]) {
                    seen[to] = true;
                    flow.next[to] = at;
                    if (flow.height[to] <= flow.height[at]) {
                        flow.height[to] = flow.height[at] + 1.0E-4F;
                    }
                    open.add(key(flow.height[to], to));
                }
            }
        }
        // De los vecinos más bajos, el de la bajada más empinada.
        for (int k = 0; k < flow.count; k++) {
            int at = flow.order[k];
            double best = 0.0;
            for (int side = 0; side < 8; side++) {
                int to = near(flow, at, side);
                double slope = (flow.height[at] - flow.height[to]) / distance(flow, at, to);
                if (slope > best) {
                    best = slope;
                    flow.next[at] = to;
                }
            }
        }
        for (int k = flow.count - 1; k >= 0; k--) {
            int at = flow.order[k];
            flow.area[flow.next[at]] += flow.next[at] == at ? 0.0F : flow.area[at];
        }
    }

    /** Una cola de prioridad de números sueltos: la de Java crea un objeto por cada uno y tarda el triple. */
    private static final class Heap {
        private long[] all = new long[8192];
        private int size;

        boolean isEmpty() {
            return size == 0;
        }

        void add(long key) {
            if (size == all.length) {
                all = Arrays.copyOf(all, size * 2);
            }
            int at = size++;
            while (at > 0 && all[at - 1 >> 1] > key) {
                all[at] = all[at - 1 >> 1];
                at = at - 1 >> 1;
            }
            all[at] = key;
        }

        long poll() {
            long first = all[0];
            long last = all[--size];
            int at = 0;
            while (at * 2 + 1 < size) {
                int child = at * 2 + 1;
                if (child + 1 < size && all[child + 1] < all[child]) {
                    child++;
                }
                if (all[child] >= last) {
                    break;
                }
                all[at] = all[child];
                at = child;
            }
            all[at] = last;
            return first;
        }
    }

    private static long key(float height, int at) {
        return (long) Float.floatToIntBits(Math.max(0.0F, height)) << 32 | at;
    }

    static int near(Flow flow, int at, int side) {
        int i = at % flow.nx + DX[side];
        int j = at / flow.nx + DZ[side];
        i = i < 0 ? i + flow.nx : i >= flow.nx ? i - flow.nx : i;
        j = j < 0 ? j + flow.nz : j >= flow.nz ? j - flow.nz : j;
        return j * flow.nx + i;
    }

    /** Pasa de las unidades de la cuenta a bloques. Es siempre creciente, así lo que bajaba sigue bajando. */
    private void shape(Flow flow) {
        route(flow);
        float[] sorted = new float[flow.count];
        for (int k = 0; k < flow.count; k++) {
            sorted[k] = flow.height[flow.order[k]];
        }
        Arrays.sort(sorted);
        double top = sorted[(int) (sorted.length * 0.9996)];
        for (int at = 0; at < N; at++) {
            if (flow.sea[at]) {
                flow.height[at] = SEA;
            } else {
                double t = flow.height[at] / top;
                double high = t < 1.0 ? t : 1.0 + (1.0 - Math.exp(-(t - 1.0) * 4.0)) * 0.06;
                flow.height[at] = (float) (SEA + 0.6 + 176.0 * high);
            }
            ground[at] = flow.height[at];
        }
    }

    /** Pasa justo por cada casilla: no redondea los filos ni rellena los valles. */
    private double sharp(double i, double j) {
        int i0 = (int) Math.floor(i);
        int j0 = (int) Math.floor(j);
        double u = i - i0;
        double v = j - j0;
        double sum = 0.0;
        for (int row = -1; row < 3; row++) {
            int z = Math.floorMod(j0 + row, NZ) * NX;
            double line = 0.0;
            for (int column = -1; column < 3; column++) {
                line += catmull(column, u) * ground[z + Math.floorMod(i0 + column, NX)];
            }
            sum += catmull(row, v) * line;
        }
        return sum;
    }

    private static double catmull(int k, double t) {
        return switch (k) {
            case -1 -> ((-0.5 * t + 1.0) * t - 0.5) * t;
            case 0 -> (1.5 * t - 2.5) * t * t + 1.0;
            case 1 -> ((-1.5 * t + 2.0) * t + 0.5) * t;
            default -> (0.5 * t - 0.5) * t * t;
        };
    }

    double coastAt(double x, double n) {
        return sample(coast, NX, NZ, x / CELL, n / CELL);
    }

    /** Las últimas columnas miradas en cada hilo. */
    private static final class Memo {
        Relief owner;
        final Spot[] spots = new Spot[4096];
    }

    private static final ThreadLocal<Memo> RECENT = ThreadLocal.withInitial(Memo::new);

    /** Todo sobre esa columna. No se guarda más que por un rato: no hay que quedárselo. */
    public Spot at(int x, int z) {
        Spot spot = raw(x, z);
        if (!spot.trimmed) {
            spot.trimmed = true;
            spot.height = worn(spot, TRIMS);
        }
        return spot;
    }

    /** Una pared de un bloque de ancho no se sostiene: se la gasta hasta que apenas asome. Va en pasadas, porque al gastar una puede quedar sola la de al lado. */
    private double worn(Spot spot, int pass) {
        if (pass == 0 || first || spot.base < 92.0 || spot.water > 0) {
            return spot.solid;
        }
        if (Double.isNaN(spot.worn[pass])) {
            double least = worn(spot, pass - 1);
            for (int i = 0; i < 4; i++) {
                int dx = i == 1 ? 0 : 1;
                int dz = i == 0 ? 0 : i == 3 ? -1 : 1;
                least = Math.min(least, Math.max(worn(raw(spot.x - dx, spot.z - dz), pass - 1), worn(raw(spot.x + dx, spot.z + dz), pass - 1)) + 3.0);
            }
            spot.worn[pass] = least;
        }
        return spot.worn[pass];
    }

    private Spot raw(int x, int z) {
        Memo memo = RECENT.get();
        if (memo.owner != this) {
            Arrays.fill(memo.spots, null);
            memo.owner = this;
        }
        int slot = (x & 63) << 6 | z & 63;
        Spot spot = memo.spots[slot];
        if (spot == null || spot.x != x || spot.z != z) {
            spot = new Spot();
            spot.x = x;
            spot.z = z;
            read(x, z, spot);
            spot.solid = spot.height;
            memo.spots[slot] = spot;
        }
        return spot;
    }

    public long seed() {
        return seed;
    }

    /** La altura a grandes rasgos, para lo que se ve desde muy lejos. */
    public double far(double x, double z) {
        return base(x, ORIGIN - z);
    }

    /** Un ruido propio de este mundo, para repartir suelos y claros. */
    public double noise(double x, double z, double size, int salt) {
        return noise.at(x, z, size, salt);
    }

    /** Igual, con los surcos rellenos hasta donde diga "worn". Los filos no se tocan. */
    private double worn(double x, double n, double worn) {
        double base = base(x, n);
        return worn == 0.0 ? base : base + Math.max(0.0, sample(ground, NX, NZ, x / CELL, n / CELL) - base) * worn;
    }

    private double base(double x, double n) {
        double soft = sample(ground, NX, NZ, x / CELL, n / CELL);
        // En la llanura, suave; en la montaña hay que respetar los filos.
        double keen = smooth(72.0, 105.0, soft);
        return keen == 0.0 ? soft : mix(keen, soft, sharp(x / CELL, n / CELL));
    }

    /** El fondo no es una rampa: tiene bajos donde casi se hace pie, pozos anchos, y adelante de cada río el surco que cavó la corriente y el banco que dejó. */
    private double seabed(double x, double z, double n, double out, double depth) {
        double far = smooth(45.0, 150.0, out);
        double shelf = 1.0 - smooth(500.0, 640.0, out);
        double hole = smooth(0.12, 0.55, noise.at(x, z, 185.0, 161) + noise.at(x, z, 48.0, 162) * 0.15);
        depth += far * shelf * hole * 9.0;
        double shoal = smooth(0.2, 0.5, noise.at(x, z, 150.0, 163) + noise.at(x, z, 37.0, 164) * 0.2) * (1.0 - hole);
        depth = mix(smooth(30.0, 90.0, out) * shelf * shoal, depth, 1.5 + noise.at(x, z, 29.0, 165) * 0.9);
        for (double[] at : rivers.mouths) {
            double px = Rivers.wrap(x - at[0], WX);
            double pn = Rivers.wrap(n - at[1], WZ);
            if (Math.abs(px) > 260.0 || Math.abs(pn) > 260.0) {
                continue;
            }
            double along = px * at[3] + pn * at[4];
            double across = Math.abs(px * at[4] - pn * at[3] + noise.at(x, z, 60.0, 166) * 9.0 * smooth(0.0, 60.0, along));
            double half = at[2] * 0.6 + Math.max(0.0, along) * 0.11 + 1.0;
            double length = 70.0 + at[2] * 4.0;
            if (along < -40.0) {
                continue;
            }
            double groove = (1.0 - smooth(0.35, 1.0, across / half)) * (1.0 - smooth(length * 0.55, length, along));
            depth = Math.max(depth, groove * (1.6 + at[2] * 0.17));
            double bar = Math.exp(-Math.pow((Math.hypot(along, across) - length) / 15.0, 2.0)) * (1.0 - smooth(0.4, 1.1, across / Math.max(1.0, length))) * smooth(0.0, 30.0, along);
            depth = mix(bar * 0.85, depth, 0.9);
        }
        return depth;
    }

    /** Reparte el lugar en pedazos rotos, como piedras encastradas. Devuelve qué tan lejos está el medio del más cercano, y deja su número en "found". */
    private double shard(double x, double z, double size, int salt, double[] found) {
        int i0 = (int) Math.floor(x / size);
        int j0 = (int) Math.floor(z / size);
        double best = 1.0E9;
        for (int i = i0 - 1; i <= i0 + 1; i++) {
            for (int j = j0 - 1; j <= j0 + 1; j++) {
                double far = Math.hypot((i + 0.15 + 0.7 * hash(i, j, salt)) * size - x, (j + 0.15 + 0.7 * hash(i, j, salt + 1)) * size - z);
                if (far < best) {
                    best = far;
                    found[0] = hash(i, j, salt + 2);
                    found[1] = hash(i, j, salt + 3);
                }
            }
        }
        return best;
    }

    /** Lo lejos que está el agua que corre más cercana. */
    private double nearest(double x, double n) {
        double best = Rivers.REACH;
        for (Rivers.Piece piece : rivers.near(x, n)) {
            double dx = piece.x1() - piece.x0();
            double dn = piece.n1() - piece.n0();
            double px = Rivers.wrap(x - piece.x0(), WX);
            double pn = Rivers.wrap(n - piece.n0(), WZ);
            double t = Math.clamp((px * dx + pn * dn) / Math.max(1.0E-9, dx * dx + dn * dn), 0.0, 1.0);
            best = Math.min(best, Math.hypot(px - dx * t, pn - dn * t) - mix(t, piece.w0(), piece.w1()) / 2.0);
        }
        return best;
    }

    /** La roca de lo alto: cornisas que siguen los bancos inclinados, paredes partidas, y al pie lo que se fue cayendo. */
    private double crag(double x, double z, double hill, double base, double steep, double hollow, double river, Spot spot) {
        double high = smooth(104.0, 138.0, base) * smooth(4.0, 16.0, river);
        double foot = smooth(0.7, 2.6, hollow) * smooth(88.0, 106.0, base) * smooth(3.0, 14.0, river);
        double[] found = new double[2];
        if (high > 0.0) {
            double wall = high * (0.3 + 0.7 * smooth(0.2, 0.6, steep));
            // Los bancos duros sobresalen y los blandos se gastan. No están acostados: siguen la inclinación de la roca.
            double tilt = hill + spot.spine * 0.19 + x * 0.12 + noise.at(x, z, 74.0, 131) * 15.0 + noise.at(x, z, 41.0, 130) * 9.0 + noise.at(x, z, 23.0, 132) * 3.0;
            double thick = noise.at(x, z, 260.0, 133) > 0.0 ? 9.0 : 14.0;
            double part = tilt / thick - Math.floor(tilt / thick);
            double whole = smooth(-0.35, 0.1, noise.at(x, z, 39.0, 134) + noise.at(x, z, 13.0, 135) * 0.4);
            hill += (smooth(0.5, 0.86, part) - part) * thick * wall * whole * 0.95;
            // Donde la pared se partió, los pedazos quedaron unos más adentro que otros.
            double broken = wall * (0.2 + 0.8 * smooth(-0.25, 0.2, noise.at(x, z, 64.0, 136)));
            if (broken > 0.0) {
                shard(x + noise.at(x, z, 9.0, 137) * 2.0, z, 12.0, 141, found);
                hill += (found[0] - 0.55) * 8.0 * broken;
                shard(x, z, 5.0, 145, found);
                hill += (found[0] - 0.5) * 2.6 * broken;
            }
        }
        if (foot > 0.0) {
            // El pedregal llena el rincón y termina en lomo.
            hill += foot * (Math.min(3.5, hollow * 0.8) + noise.at(x, z, 11.0, 138) * 0.9 + noise.at(x, z, 4.0, 139) * 0.5);
        }
        spot.scree = foot;
        double strewn = Math.max(foot * 0.75, smooth(96.0, 120.0, base) * smooth(8.0, 20.0, river) * (0.1 + 0.25 * smooth(0.0, 0.4, noise.at(x, z, 52.0, 140))));
        if (strewn > 0.05) {
            double far = shard(x, z, 11.0, 151, found);
            double size = 1.3 + found[1] * found[1] * 3.2;
            if (found[0] < strewn && far < size) {
                hill += 0.6 + Math.sqrt(size * size - far * far) * 1.05;
                spot.boulder = true;
            }
        }
        return hill;
    }

    private void read(int blockX, int blockZ, Spot spot) {
        double x = blockX;
        double z = blockZ;
        double n = ORIGIN - z;
        double base = base(x, n);
        double bx = x;
        double bn = n;
        double river = 0.0;
        double worn = 0.0;
        if (!first && base > 96.0) {
            // Los surcos de la cuenta salen parejos y derechos: se los tuerce, y en algunas caras se los rellena. Cerca del agua no, que ahí manda el valle.
            river = nearest(x, n);
            double loose = smooth(96.0, 130.0, base) * smooth(10.0, 46.0, river);
            bx += (noise.at(x, z, 83.0, 125) * 19.0 + noise.at(x, z, 31.0, 126) * 7.0) * loose;
            bn += (noise.at(x, z, 83.0, 127) * 19.0 + noise.at(x, z, 31.0, 128) * 7.0) * loose;
            worn = loose * smooth(-0.3, 0.2, noise.at(x, z, 170.0, 129)) * 0.8;
            base = worn(bx, bn, worn);
        }
        double e1 = worn(bx + 8.0, bn, worn);
        double e0 = worn(bx - 8.0, bn, worn);
        double n1 = worn(bx, bn + 8.0, worn);
        double n0 = worn(bx, bn - 8.0, worn);
        double east = e1 - e0;
        double north = n1 - n0;
        double steep = Math.hypot(east, north) / 16.0;
        double land = coastAt(x, n) + noise.at(x, z, 46.0, 71) * 9.0 + noise.at(x, z, 17.0, 72) * 2.5;
        spot.coast = land;
        spot.spine = sample(spine, NX, NZ, x / CELL, n / CELL);
        double high = smooth(66.0, 82.0, base);
        double peak = smooth(125.0, 185.0, base);
        double rock = 0.0;

        // --- la montaña y las lomas ---
        // Más piedra suelta y filos donde es empinado; las lomas quedan redondas.
        double rough = noise.at(x, z, 90.0, 81) * 3.0 * high + noise.at(x, z, 30.0, 82) * 1.1 * high;
        double crest = 1.0 - Math.abs(noise.at(x + noise.at(x, z, 40.0, 83) * 10.0, z, 44.0, 84)) * 2.2;
        rough += (crest * 4.5 + (1.0 - Math.abs(noise.at(x, z, 17.0, 85)) * 2.2) * 1.8) * peak * Math.min(1.0, steep * 1.3);
        double hill = base + rough;
        // Paredones: solo cerca de las cumbres, y no en todas.
        double cliff = !first ? 0.0 : smooth(160.0, 190.0, base) * smooth(0.05, 0.4, noise.at(x, z, 130.0, 86));
        if (cliff > 0.0) {
            double ledge = (hill + noise.at(x, z, 26.0, 87) * 4.0) / 17.0;
            double part = ledge - Math.floor(ledge);
            hill += (smooth(0.55, 0.85, part) - part) * 17.0 * cliff * 0.8;
        }

        // --- la llanura ---
        double broad = noise.at(x, z, 170.0, 91);
        double patch = noise.at(x, z, 58.0, 92);
        double wet = Math.clamp(0.52 + broad * 1.0 + patch * 0.4 - (dry ? 0.42 : 0.0), 0.0, 1.0);
        double flat = SEA + 1.55 + patch * 0.75 + noise.at(x, z, 24.0, 93) * 0.5 + noise.at(x, z, 9.0, 94) * 0.25 - smooth(0.3, 0.7, wet) * 2.0 + broad * -0.4;
        if (!dry) {
            // El cañaveral está casi siempre con el agua a la rodilla.
            flat -= smooth(0.04, 0.22, broad + patch * 0.25) * 0.55;
        } else {
            // Cinco millones de años después el mar bajó: la misma llanura queda más alta y ondulada.
            flat = SEA + 3.4 + broad * 2.6 + patch * 1.6 + noise.at(x, z, 24.0, 93) * 0.5 + noise.at(x, z, 9.0, 94) * 0.2 - smooth(0.45, 0.8, wet) * 3.4;
        }
        // Agua baja, pero nunca tan honda como para tener que nadar.
        flat = Math.max(SEA - 0.98, flat);
        double reeds = dry ? 0.0 : smooth(0.05, 0.13, broad + patch * 0.25);
        if (!first && reeds > 0.0) {
            // Canales que serpentean entre las cañas, y claros con agua playa que en el medio se ahondan.
            double lane = reeds * (1.0 - smooth(0.05, 0.12, Math.abs(noise.at(x + noise.at(x, z, 23.0, 95) * 6.0, z, 71.0, 96))));
            double glade = noise.at(x, z, 47.0, 97) + noise.at(x, z, 15.0, 98) * 0.18;
            double open = reeds * smooth(0.26, 0.36, glade);
            flat = mix(Math.max(lane, open * 0.9), flat, SEA - 0.8);
            flat -= reeds * smooth(0.5, 0.72, glade) * 1.7;
            spot.clear = land > 0.0 && base < 69.0 && (lane > 0.35 || open > 0.5);
        }
        double plain = 1.0 - smooth(65.2, 70.5, base);
        double height = mix(plain, hill, flat + Math.max(0.0, base - SEA - 0.8) * 0.75);
        spot.wet = wet * plain;

        // --- la costa ---
        double wide = dry ? 74.0 : 42.0;
        wide *= 1.0 + noise.at(x, z, 420.0, 101) * 0.35;
        double mouth = 0.0;
        for (double[] at : rivers.mouths) {
            double far = Math.hypot(Rivers.wrap(x - at[0], WX), Rivers.wrap(n - at[1], WZ));
            mouth = Math.max(mouth, 1.0 - smooth(6.0 + at[2] * 2.2, 52.0 + at[2] * 5.5, far + noise.at(x, z, 70.0, 113) * 34.0 + noise.at(x, z, 23.0, 114) * 9.0));
        }
        double kind = noise.at(x, z, 380.0, 102) + noise.at(x, z, 90.0, 103) * 0.18;
        // Cuánto hay de cada cosa. Entre una costa y la otra se mezclan de a poco.
        double mud = Math.max(smooth(0.2, 0.75, mouth), 1.0 - smooth(-0.66, -0.34, kind));
        double stony = Math.max(smooth(0.18, 0.46, kind), smooth(66.8, 69.2, base)) * (1.0 - mud);
        double sandy = 1.0 - mud - stony;
        spot.mud = mud;
        spot.stony = stony;
        spot.shore = mud > 0.5 ? Spot.Shore.MUD : stony > 0.5 ? Spot.Shore.ROCK : Spot.Shore.SAND;
        if (land > 0.0) {
            double rise = (SEA + 0.05 + land / (dry ? 26.0 : 17.0)) * sandy;
            if (stony > 0.0) {
                rise += (SEA - 0.3 + land / 11.0 + Math.max(0.0, noise.at(x, z, 13.0, 104)) * 2.2 + noise.at(x, z, 5.0, 105) * 0.5) * stony;
            }
            if (mud > 0.0) {
                rise += (SEA + 0.02 + land / 40.0 + noise.at(x, z, 15.0, 106) * 0.35) * mud;
            }
            // Charquitos que deja la marea: solo en lo bajo, y con el borde tendido.
            double pool = noise.at(x, z, 8.0, 107) + noise.at(x, z, 21.0, 108) * 0.5;
            if (rise < SEA + 1.7 && pool > 0.38 && land > 3.0) {
                rise = Math.max(SEA - 0.6, rise - (pool - 0.38) * 7.0);
                spot.pool = !first && rise < SEA && land > 9.0;
            }
            double ridge = Math.exp(-Math.pow((land - wide - 15.0) / 13.0, 2.0));
            spot.dune = sandy * ridge * Math.max(0.0, 2.2 + noise.at(x, z, 34.0, 109) * 2.6 + noise.at(x, z, 12.0, 110) * 0.8);
            rise = Math.min(rise, SEA + 2.4) + spot.dune;
            // Detrás de los médanos, lagunas de agua salobre.
            double behind = Math.exp(-Math.pow((land - wide - 58.0) / 21.0, 2.0)) * (noise.at(x, z, 120.0, 111) + 0.25);
            if (spot.shore != Spot.Shore.ROCK) {
                height -= smooth(0.12, first ? 0.4 : 0.62, behind) * plain * (first ? 2.6 : 5.2);
                height = Math.max(SEA - (first ? 1.9 : 3.8), height);
                spot.still = smooth(0.12, 0.4, behind) > 0.5 && height < SEA;
            }
            // La llanura no empieza de golpe: hay una franja que es mitad y mitad.
            double turn = smooth(wide * 0.7, wide + 95.0, land + noise.at(x, z, 27.0, 112) * 24.0);
            spot.beach = 1.0 - turn;
            height = mix(smooth(wide * 0.75, wide + 46.0, land), rise, height);
            if (!first && !spot.still) {
                // Un cordón seco separa el pantano del mar: el agua de adentro y la de afuera solo se juntan en las bocas.
                double cord = smooth(wide * 0.4, wide * 0.7, land) * (1.0 - smooth(wide + 14.0, wide + 44.0, land));
                height = Math.max(height, mix(cord, height, SEA + 1.25 + noise.at(x, z, 19.0, 115) * 0.3));
            }
        } else {
            double out = -land;
            // Playo hasta bien adentro, después la plataforma y al final el océano.
            double depth = 0.35 + out / 24.0;
            depth = out > 110.0 ? 4.9 + (out - 110.0) / 60.0 : depth;
            depth = out > 520.0 ? 11.7 + (out - 520.0) / 8.0 : depth;
            depth = Math.min(depth, 44.0) + noise.at(x, z, 60.0, 121) * Math.min(3.0, out / 90.0) + noise.at(x, z, 19.0, 122) * Math.min(0.8, out / 60.0);
            // Bancos de arena paralelos a la costa.
            depth -= Math.max(0.0, Math.sin(out / 15.0 + noise.at(x, z, 80.0, 123) * 2.0)) * smooth(12.0, 40.0, out) * (1.0 - smooth(110.0, 200.0, out)) * 0.9;
            if (!first) {
                depth = seabed(x, z, n, out, depth);
            }
            height = SEA - Math.max(0.15, depth);
            spot.beach = 1.0 - smooth(10.0, 120.0, out);
        }

        // --- los ríos ---
        double cut = 1.0E9;
        double bank = -1.0E9;
        double raised = -1.0E9;
        double bed = 0.0;
        int level = 0;
        double closest = 1.0E9;
        double inside = 0.0;
        spot.wide = 0.0;
        boolean sea = land < -30.0;
        for (Rivers.Piece piece : sea ? NOTHING : rivers.near(x, n)) {
            double dx = piece.x1() - piece.x0();
            double dn = piece.n1() - piece.n0();
            double px = Rivers.wrap(x - piece.x0(), WX);
            double pn = Rivers.wrap(n - piece.n0(), WZ);
            double t = Math.clamp((px * dx + pn * dn) / Math.max(1.0E-9, dx * dx + dn * dn), 0.0, 1.0);
            double half = mix(t, piece.w0(), piece.w1()) / 2.0;
            double edge = Math.hypot(px - dx * t, pn - dn * t) - half;
            if (edge > Rivers.REACH) {
                continue;
            }
            double top = mix(t, piece.level0(), piece.level1());
            double low = piece.low();
            if (edge < closest) {
                closest = edge;
                spot.wide = half * 2.0;
            }
            if (edge < 0.0) {
                // En la confluencia manda el más bajo.
                double deep = piece.old() ? Math.min(2.4, 0.8 + half * 0.4) : 0.8 + Math.min(4.2, half * 0.42);
                if (!first && half > 2.5) {
                    // Pozos y bajos: el fondo de un río no es parejo.
                    deep *= 1.0 + 0.75 * smooth(0.05, 0.5, noise.at(x, z, 41.0, 171)) - 0.35 * smooth(0.05, 0.5, noise.at(x, z, 41.0, 172));
                }
                double along = piece.along() + Math.hypot(dx, dn) * t;
                double pace = Math.max(150.0, half * 2.0 * 16.0);
                // Entre curva y curva hay un vado donde se cruza caminando.
                double ford = piece.old() ? 1.0 : smooth(0.1, 0.3, Math.abs(Math.sin(along / pace * Math.PI + 0.6)));
                double shape = Math.sqrt(Math.max(0.0, 1.0 - Math.pow(1.0 + edge / half, 2.0)));
                double down = Math.max(0.9, deep * shape * (low > 0.5 ? ford : 0.55 + ford * 0.45));
                int here = (int) Math.floor(top + 1.0E-6);
                if (level == 0 || here < level || here == level && here - down < bed) {
                    bed = level == 0 || here < level ? here - down : Math.min(bed, here - down);
                    level = here;
                    spot.still = piece.old();
                }
                inside = Math.max(inside, -edge);
                continue;
            }
            // El piso del valle es más ancho cuanto más grande es el río; después, la ladera.
            double floor = half * 1.4 + 1.5 + low * 6.0;
            double side = Math.max(0.0, edge - floor);
            double wall = top + 0.75 + Math.min(edge, floor) * 0.05 + side * (0.30 + 0.35 * peak) + side * side * 0.016;
            cut = Math.min(cut, wall);
            // Orilla un poco más alta que lo de atrás: ahí se camina seco.
            double levee = low * (piece.old() ? 0.5 : 0.95 + Math.min(1.1, half * 0.11));
            double hold = top + 0.3 + (1.0 - low) * 0.8 - Math.max(0.0, edge - 5.0 - half * 0.5) * (0.12 + (1.0 - low) * 0.5);
            bank = Math.max(bank, hold);
            raised = Math.max(raised, hold + levee);
        }
        spot.river = closest;
        // Se sube desde el agua de a poco: a la orilla se tiene que poder salir caminando.
        bank = mix(smooth(0.0, 4.0, closest), bank, raised);
        if (cut < 1.0E8) {
            double soft = 2.5 * high + 0.4;
            double gap = height - cut;
            // Une la ladera con el valle sin quiebre.
            height = gap > soft ? cut : gap < -soft ? height : height - (gap + soft) * (gap + soft) / (4.0 * soft);
            height = Math.max(height, land > 0.0 ? mix(smooth(8.0, 50.0, land), Math.min(bank, height + 0.4), bank) : height);
        }
        double sheer = steep;
        if (!first && base > 88.0 && closest > 0.0) {
            // Va después de que el río cavó su valle, así también se rompen las laderas que dejó.
            double carved = cut < 1.0E8 && height > cut - 3.0 ? 0.3 + 0.35 * peak + Math.max(0.0, closest - spot.wide * 0.7 - 1.5) * 0.02 : 0.0;
            double broken = crag(x, z, height, base, sheer = Math.max(steep, carved), (e1 + e0 + n1 + n0) / 4.0 - base, Math.min(closest, Rivers.REACH), spot);
            height = closest < 24.0 ? Math.max(broken, Math.min(bank, height)) : broken;
        }
        spot.water = height < SEA ? SEA : 0;
        if (level > 0 && (land > -30.0)) {
            height = land < 0.0 ? Math.min(height, bed) : bed;
            spot.water = level;
        }
        spot.height = height;
        spot.zone = land < -610.0 ? Spot.Zone.DEEP_SEA : land < -110.0 ? Spot.Zone.SHELF : land < 0.0 ? Spot.Zone.SHALLOWS
                : spot.beach > 0.5 ? Spot.Zone.BEACH : base < 68.5 ? Spot.Zone.PLAIN : base < 92.0 ? Spot.Zone.HILLS : Spot.Zone.RANGE;
        spot.base = base;
        spot.reedy = !dry && plain > 0.7 && broad + patch * 0.25 > 0.06;
        spot.firm = base < 74.0 || land < 60.0 || closest < 14.0;
        spot.slope = sheer;
        spot.upX = east;
        spot.upZ = -north;
    }

    private static final Rivers.Piece[] NOTHING = {};

    /** Lee una grilla entre casillas, con bordes suaves. */
    static double sample(float[] grid, int nx, int nz, double i, double j) {
        int i0 = (int) Math.floor(i);
        int j0 = (int) Math.floor(j);
        double u = i - i0;
        double v = j - j0;
        double a0 = (1 - u) * (1 - u) * (1 - u) / 6.0;
        double a1 = (3 * u * u * u - 6 * u * u + 4) / 6.0;
        double a2 = (-3 * u * u * u + 3 * u * u + 3 * u + 1) / 6.0;
        double a3 = u * u * u / 6.0;
        double b0 = (1 - v) * (1 - v) * (1 - v) / 6.0;
        double b1 = (3 * v * v * v - 6 * v * v + 4) / 6.0;
        double b2 = (-3 * v * v * v + 3 * v * v + 3 * v + 1) / 6.0;
        double b3 = v * v * v / 6.0;
        int x0 = Math.floorMod(i0 - 1, nx);
        int x1 = x0 + 1 == nx ? 0 : x0 + 1;
        int x2 = x1 + 1 == nx ? 0 : x1 + 1;
        int x3 = x2 + 1 == nx ? 0 : x2 + 1;
        double sum = 0.0;
        for (int row = 0; row < 4; row++) {
            int z = Math.floorMod(j0 - 1 + row, nz) * nx;
            double b = row == 0 ? b0 : row == 1 ? b1 : row == 2 ? b2 : b3;
            sum += b * (a0 * grid[z + x0] + a1 * grid[z + x1] + a2 * grid[z + x2] + a3 * grid[z + x3]);
        }
        return sum;
    }
}
