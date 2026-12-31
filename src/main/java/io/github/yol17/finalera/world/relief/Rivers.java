package io.github.yol17.finalera.world.relief;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Los ríos, como líneas: salen de por dónde corrió el agua en la cuenta, y en la llanura se les agregan las curvas, los brazos abandonados y el delta. */
final class Rivers {
    /** Desde cuánta agua junta es un arroyo: unas sesenta casillas. */
    private static final float SPRING = 24.0F;
    static final int BIN = 64;
    private static final int FINE = 4;
    private static final int BX = Relief.WX / BIN;
    private static final int BZ = Relief.WZ / BIN;
    /** Hasta dónde se nota un río, contando desde su orilla. */
    static final double REACH = 58.0;

    /** Un pedacito de río. "level" es el primer lugar libre arriba del agua. "old" es un brazo que ya no corre. */
    record Piece(double x0, double n0, double x1, double n1, double w0, double w1, double level0, double level1, double along, boolean old, double low) {
    }

    final Relief.Flow flow;
    private final Relief relief;
    final List<Piece> pieces = new ArrayList<>();
    private final Piece[][] bins = new Piece[BX * BZ][];
    /** Dónde llega cada río grande al mar: ahí la costa avanza y es de barro. */
    final List<double[]> mouths = new ArrayList<>();

    Rivers(Relief relief, Relief.Flow flow) {
        this.relief = relief;
        this.flow = flow;
        trace();
        for (int at = 0; at < bins.length; at++) {
            bins[at] = new Piece[0];
        }
        for (Piece piece : pieces) {
            double wide = Math.max(piece.w0, piece.w1) / 2.0 + REACH;
            int i0 = (int) Math.floor((Math.min(piece.x0, piece.x1) - wide) / BIN);
            int i1 = (int) Math.floor((Math.max(piece.x0, piece.x1) + wide) / BIN);
            int j0 = (int) Math.floor((Math.min(piece.n0, piece.n1) - wide) / BIN);
            int j1 = (int) Math.floor((Math.max(piece.n0, piece.n1) + wide) / BIN);
            for (int i = i0; i <= i1; i++) {
                for (int j = j0; j <= j1; j++) {
                    int at = Math.floorMod(j, BZ) * BX + Math.floorMod(i, BX);
                    bins[at] = Arrays.copyOf(bins[at], bins[at].length + 1);
                    bins[at][bins[at].length - 1] = piece;
                }
            }
        }
    }

    Piece[] near(double x, double n) {
        return bins[Math.floorMod((int) Math.floor(n / BIN), BZ) * BX + Math.floorMod((int) Math.floor(x / BIN), BX)];
    }

    static double wide(double area) {
        return Math.min(30.0, 0.9 + 0.30 * Math.sqrt(area));
    }

    private void trace() {
        int size = flow.nx * flow.nz;
        boolean[] river = new boolean[size];
        int[] main = new int[size];
        Arrays.fill(main, -1);
        for (int k = 0; k < flow.count; k++) {
            int at = flow.order[k];
            river[at] = flow.area[at] >= SPRING;
        }
        // El afluente que más agua trae es el mismo río; los demás terminan ahí.
        for (int k = 0; k < flow.count; k++) {
            int at = flow.order[k];
            int next = flow.next[at];
            if (river[at] && next != at && (main[next] < 0 || flow.area[at] > flow.area[main[next]])) {
                main[next] = at;
            }
        }
        double[] px = new double[size];
        double[] pn = new double[size];
        double[] level = new double[size];
        double[] moveX = new double[size];
        double[] moveN = new double[size];
        // De la boca hacia arriba, cada río entero de una vez.
        for (int k = 0; k < flow.count; k++) {
            int mouth = flow.order[k];
            int down = flow.next[mouth];
            if (!river[mouth] || !flow.sea[down] && main[down] == mouth) {
                continue;
            }
            List<Integer> stem = new ArrayList<>();
            stem.add(down);
            for (int at = mouth; at >= 0; at = main[at]) {
                stem.add(at);
            }
            stem(stem, flow.sea[down], px, pn, level, moveX, moveN);
        }
    }

    private void stem(List<Integer> cells, boolean toSea, double[] px, double[] pn, double[] level, double[] moveX, double[] moveN) {
        int count = cells.size();
        double[] x = new double[count];
        double[] n = new double[count];
        double[] w = new double[count];
        double[] top = new double[count];
        int first = cells.getFirst();
        if (toSea) {
            px[first] = first % flow.nx * 16.0;
            pn[first] = first / flow.nx * 16.0;
            level[first] = Relief.SEA;
        }
        for (int i = 0; i < count; i++) {
            int at = cells.get(i);
            double cx = i == 0 ? px[at] : (at % flow.nx + (relief.hash(at % flow.nx, at / flow.nx, 40) - 0.5) * 0.6) * 16.0;
            double cn = i == 0 ? pn[at] : (at / flow.nx + (relief.hash(at % flow.nx, at / flow.nx, 41) - 0.5) * 0.6) * 16.0;
            if (i > 0) {
                cx = x[i - 1] + wrap(cx - x[i - 1], Relief.WX);
                cn = n[i - 1] + wrap(cn - n[i - 1], Relief.WZ);
            }
            x[i] = cx;
            n[i] = cn;
            w[i] = wide(flow.area[i == 0 ? cells.get(1) : at]);
            // El agua corre un poco hundida, y nunca sube.
            top[i] = i == 0 ? level[at] : Math.max(top[i - 1], Relief.SEA + Math.max(0.0, (relief.ground[at] - Relief.SEA - 2.6) * 0.985));
        }
        // Las curvas chicas de la grilla se alisan; donde el agua va lenta, mucho más.
        for (int pass = 0; pass < 12; pass++) {
            double[] ox = x.clone();
            double[] on = n.clone();
            for (int i = 1; i < count - 1; i++) {
                double low = low(top[i]);
                double much = pass < 3 ? 0.5 : 0.5 * low;
                x[i] += ((ox[i - 1] + ox[i + 1]) / 2.0 - ox[i]) * much;
                n[i] += ((on[i - 1] + on[i + 1]) / 2.0 - on[i]) * much;
            }
        }
        // Con más puntos que casillas, las curvas salen redondas.
        int fine = FINE;
        int big = (count - 1) * fine + 1;
        double[] fx = new double[big];
        double[] fn = new double[big];
        double[] fw = new double[big];
        double[] ft = new double[big];
        for (int i = 0; i < big; i++) {
            int cell = Math.min(count - 1, i / fine + 1);
            double t = i == big - 1 ? 1.0 : i % fine / (double) fine;
            fx[i] = curve(x, cell, t);
            fn[i] = curve(n, cell, t);
            fw[i] = Relief.mix(t, w[cell - 1], w[cell]);
            ft[i] = Relief.mix(t, top[cell - 1], top[cell]);
        }
        x = fx;
        n = fn;
        w = fw;
        top = ft;
        int cellCount = count;
        count = big;
        double startX = moveX[first];
        double startN = moveN[first];
        double[] bentX = x.clone();
        double[] bentN = n.clone();
        double phase = relief.hash(first, cellCount, 51) * 6.28;
        double[] swing = new double[count];
        double run = 0.0;
        for (int i = 1; i < count; i++) {
            run += Math.hypot(x[i] - x[i - 1], n[i] - n[i - 1]);
            int before = Math.max(0, i - 3 * fine);
            int after = Math.min(count - 1, i + 3 * fine);
            double dx = x[after] - x[before];
            double dn = n[after] - n[before];
            double long_ = Math.max(1.0E-6, Math.hypot(dx, dn));
            double low = low(top[i]);
            double size = Math.max(7.0, w[i]);
            // Vueltas de unas once veces el ancho, que se cierran más donde el terreno es más chato.
            phase += Math.hypot(x[i] - x[i - 1], n[i] - n[i - 1]) / (size * 10.5) * 6.283 * (0.8 + 0.4 * relief.noise.at(x[i], n[i], 300.0, 52));
            double end = toSea ? Relief.smooth(0.0, 90.0, run) : Relief.smooth(0.0, size * 5.0, run);
            swing[i] = Math.sin(phase + 0.5 * Math.sin(phase * 0.37)) * size * 2.7 * low * end * (0.65 + 0.5 * relief.noise.at(x[i], n[i], 210.0, 53));
            double fade = toSea ? 0.0 : 1.0 - Relief.smooth(0.0, 130.0, run);
            bentX[i] = x[i] - dn / long_ * swing[i] + startX * fade;
            bentN[i] = n[i] + dx / long_ * swing[i] + startN * fade;
        }
        for (int cell = 1; cell < cellCount; cell++) {
            int i = cell * fine;
            int at = cells.get(cell);
            // Los afluentes tienen que llegar a donde quedó el río después de curvarse.
            px[at] = bentX[i];
            pn[at] = bentN[i];
            level[at] = top[i];
            moveX[at] = bentX[i] - x[i];
            moveN[at] = bentN[i] - n[i];
        }
        double along = 0.0;
        double[] mouthW = w;
        if (toSea && !relief.first) {
            // Antes de llegar al mar el río se abre: se tiene que notar que termina ahí.
            w = w.clone();
            double left = 0.0;
            for (int i = 0; i < count; i++) {
                left += i == 0 ? 0.0 : Math.hypot(bentX[i] - bentX[i - 1], bentN[i] - bentN[i - 1]);
                w[i] *= 1.0 + 1.1 * (1.0 - Relief.smooth(20.0, 210.0, left)) * Relief.smooth(2.5, 9.0, w[i]);
            }
        }
        for (int i = 1; i < count; i++) {
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(bentX[i] - bentX[i - 1], bentN[i] - bentN[i - 1]) / 7.0));
            double lx = bentX[i - 1];
            double ln = bentN[i - 1];
            for (int step = 1; step <= steps; step++) {
                double t = step / (double) steps;
                double sx = curve(bentX, i, t);
                double sn = curve(bentN, i, t);
                double t0 = (step - 1) / (double) steps;
                pieces.add(new Piece(lx, ln, sx, sn, Relief.mix(t0, w[i - 1], w[i]), Relief.mix(t, w[i - 1], w[i]), Relief.mix(t0, top[i - 1], top[i]), Relief.mix(t, top[i - 1], top[i]), along, false, low(top[i])));
                along += Math.hypot(sx - lx, sn - ln);
                lx = sx;
                ln = sn;
            }
        }
        w = mouthW;
        crescents(bentX, bentN, x, n, w, top, swing);
        if (toSea && w[1] > 9.0) {
            int back = Math.min(count - 1, 10);
            double outX = bentX[0] - bentX[back];
            double outN = bentN[0] - bentN[back];
            double out = Math.max(1.0E-6, Math.hypot(outX, outN));
            mouths.add(new double[] {bentX[0], bentN[0], w[1], outX / out, outN / out});
            delta(bentX, bentN, w, top);
        }
    }

    /** Uno donde el río es de llanura, cero donde es de montaña. */
    static double low(double level) {
        return 1.0 - Relief.smooth(64.0, 71.0, level);
    }

    static double wrap(double distance, double size) {
        return distance - Math.rint(distance / size) * size;
    }

    private static double curve(double[] all, int i, double t) {
        double a = all[Math.max(0, i - 2)];
        double b = all[i - 1];
        double c = all[i];
        double d = all[Math.min(all.length - 1, i + 1)];
        return 0.5 * (2.0 * b + (c - a) * t + (2.0 * a - 5.0 * b + 4.0 * c - d) * t * t + (3.0 * b - a - 3.0 * c + d) * t * t * t);
    }

    /** Vueltas que el río cortó y dejó atrás: quedan como lagunas en forma de medialuna, del lado de afuera de la curva. */
    private void crescents(double[] bx, double[] bn, double[] x, double[] n, double[] w, double[] top, double[] swing) {
        for (int i = 24; i < bx.length - 16; i++) {
            boolean apex = Math.abs(swing[i]) > Math.abs(swing[i - 1]) && Math.abs(swing[i]) >= Math.abs(swing[i + 1]);
            if (!apex || w[i] < 6.0 || low(top[i]) < 0.9 || relief.hash((int) bx[i], (int) bn[i], 61) > 0.3) {
                continue;
            }
            double ox = bx[i] - x[i];
            double on = bn[i] - n[i];
            double long_ = Math.hypot(ox, on);
            if (long_ < w[i]) {
                continue;
            }
            ox /= long_;
            on /= long_;
            double radius = w[i] * (1.5 + relief.hash((int) bx[i], (int) bn[i], 62) * 1.2) + 6.0;
            double away = radius + w[i] * 1.3 + 7.0;
            double cx = bx[i] + ox * away;
            double cn = bn[i] + on * away;
            double facing = Math.atan2(on, ox) + (relief.hash((int) bx[i], (int) bn[i], 65) - 0.5) * 1.6;
            double open = 2.4 + relief.hash((int) bx[i], (int) bn[i], 66) * 1.7;
            double squash = 0.55 + relief.hash((int) bx[i], (int) bn[i], 67) * 0.35;
            double lx = 0.0;
            double ln = 0.0;
            for (int step = 0; step <= 14; step++) {
                double angle = (step / 14.0 - 0.5) * open;
                double front = Math.cos(angle) * radius * squash * (1.0 + 0.12 * Math.sin(step * 1.1 + cx));
                double across = Math.sin(angle) * radius * 1.35;
                double sx = cx + Math.cos(facing) * front - Math.sin(facing) * across;
                double sn = cn + Math.sin(facing) * front + Math.cos(facing) * across;
                double thin = w[i] * 0.62 * Math.sqrt(Math.sin(Math.PI * Math.clamp(step / 14.0, 0.05, 0.95)));
                if (step > 0) {
                    pieces.add(new Piece(lx, ln, sx, sn, thin, thin, Relief.SEA, Relief.SEA, step * 9.0, true, 1.0));
                }
                lx = sx;
                ln = sn;
            }
        }
    }

    /** Antes del mar el río se abre en brazos. */
    private void delta(double[] x, double[] n, double[] w, double[] top) {
        int from = 1;
        double run = 0.0;
        while (from < x.length - 2 && run < 330.0) {
            run += Math.hypot(x[from + 1] - x[from], n[from + 1] - n[from]);
            from++;
        }
        if (low(top[from]) < 0.9) {
            return;
        }
        double way = Math.atan2(n[0] - n[from], x[0] - x[from]);
        for (int side = -1; side <= 1; side += 2) {
            double turn = way + side * (0.45 + relief.hash((int) x[0], side, 63) * 0.35);
            double lx = x[from];
            double ln = n[from];
            double thin = w[1] * (0.38 + relief.hash((int) x[0], side, 64) * 0.2);
            for (int step = 1; step < 64; step++) {
                double bend = turn + Math.sin(step / 3.4 + side) * 0.55 - side * Math.min(0.4, step * 0.012);
                double sx = lx + Math.cos(bend) * 10.0;
                double sn = ln + Math.sin(bend) * 10.0;
                pieces.add(new Piece(lx, ln, sx, sn, thin, thin, Relief.SEA, Relief.SEA, step * 10.0, false, 1.0));
                lx = sx;
                ln = sn;
                if (relief.coastAt(sx, sn) < -25.0) {
                    mouths.add(new double[] {sx, sn, thin, Math.cos(bend), Math.sin(bend)});
                    break;
                }
            }
        }
    }
}
