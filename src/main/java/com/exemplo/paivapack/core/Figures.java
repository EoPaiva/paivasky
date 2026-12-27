package com.exemplo.paivapack.core;

import java.util.Random;

/** As figuras de partículas do menu. Cada ponto tem x, y, z entre -1 e 1 e um brilho; acima de 1,5 ele é da cor da lua. */
public final class Figures {
    public enum Kind { ISLAND, KEY, BUBBLE, CHEST, PORTAL, SWORD, GEM, FISH, WHEAT, PAW, FRAMES, BOLT, TREE, HOURGLASS, STAR, PROMPT }

    private static final double TURN = Math.PI * 2;

    private final Random random;
    private final float[] out;
    private int at;

    private Figures(int count, long seed) {
        out = new float[count * 4];
        random = new Random(seed);
    }

    public static float[] points(Kind kind, int count) {
        Figures f = new Figures(count, 7 + kind.ordinal());
        switch (kind) {
            case ISLAND -> f.island();
            case KEY -> f.key();
            case BUBBLE -> f.bubble();
            case CHEST -> f.chest();
            case PORTAL -> f.portal();
            case SWORD -> f.sword();
            case GEM -> f.gem();
            case FISH -> f.fish();
            case WHEAT -> f.wheat();
            case PAW -> f.paw();
            case FRAMES -> f.frames();
            case TREE -> f.tree();
            case PROMPT -> f.prompt();
            case STAR -> f.polygon(star(), .14, .3, 1);
            case HOURGLASS -> f.polygon(new double[][] {{-.6, .95}, {.6, .95}, {.07, 0}, {.6, -.95}, {-.6, -.95}, {-.07, 0}}, .16, .28, 1);
            case BOLT -> f.polygon(new double[][] {{.18, 1}, {-.52, -.12}, {-.06, -.12}, {-.2, -1}, {.52, .2}, {.05, .2}}, .14, .3, 1);
        }
        return f.out;
    }

    /** Um ">" e o traço que espera o texto. */
    private void prompt() {
        polygon(new double[][] {{-.95, .72}, {-.68, .92}, {.12, 0}, {-.68, -.92}, {-.95, -.72}, {-.32, 0}}, .15, .3, .7);
        polygon(new double[][] {{.18, -.68}, {.98, -.68}, {.98, -.92}, {.18, -.92}}, .15, .3, 1);
    }

    private static double[][] star() {
        double[][] p = new double[10][];
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 2 + i * Math.PI / 5;
            double far = i % 2 == 0 ? 1 : .42;
            p[i] = new double[] {far * Math.cos(a), far * Math.sin(a)};
        }
        return p;
    }

    private double r() { return random.nextDouble(); }

    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    private boolean room() { return at < out.length; }

    /** Falta menos que esta parte do total? */
    private boolean until(double part) { return at < out.length * part; }

    private void add(double x, double y, double z, double light) {
        if (!room()) return;
        out[at++] = (float) x;
        out[at++] = (float) y;
        out[at++] = (float) z;
        out[at++] = (float) light;
    }

    private void ball(double part, double cx, double cy, double cz, double radius, double light) {
        while (until(part)) {
            double u = r() * 2 - 1;
            double a = r() * TURN;
            double s = Math.sqrt(1 - u * u);
            add(cx + radius * s * Math.cos(a), cy + radius * u, cz + radius * s * Math.sin(a), light);
        }
    }

    /** Só as arestas de uma caixa. */
    private void box(double part, double x, double y, double z, double w, double h, double d, double light) {
        while (until(part)) {
            double t = r() * 2 - 1;
            double a = r() < .5 ? -1 : 1;
            double b = r() < .5 ? -1 : 1;
            double pick = r() * (w + h + d);
            if (pick < w) add(x + t * w, y + a * h, z + b * d, light);
            else if (pick < w + h) add(x + a * w, y + t * h, z + b * d, light);
            else add(x + a * w, y + b * h, z + t * d, light);
        }
    }

    /** Contorno com espessura e um pouco de miolo. */
    private void polygon(double[][] p, double depth, double fill, double part) {
        double total = 0;
        double[] ends = new double[p.length];
        for (int i = 0; i < p.length; i++) {
            double[] q = p[(i + 1) % p.length];
            total += Math.hypot(q[0] - p[i][0], q[1] - p[i][1]);
            ends[i] = total;
        }
        while (until(part)) {
            if (r() < fill) {
                double x = r() * 2 - 1;
                double y = r() * 2 - 1;
                if (inside(p, x, y)) add(x, y, r() < .5 ? -depth : depth, .45);
                continue;
            }
            double t = r() * total;
            int i = 0;
            while (ends[i] < t) i++;
            double from = i == 0 ? 0 : ends[i - 1];
            double k = (t - from) / (ends[i] - from);
            double[] q = p[(i + 1) % p.length];
            double z = r() < .7 ? (r() < .5 ? -depth : depth) : mix(-depth, depth, r());
            add(mix(p[i][0], q[0], k), mix(p[i][1], q[1], k), z, 1);
        }
    }

    /** Um tronco e quatro copas, com uma delas na cor da lua. */
    private void tree() {
        while (until(.2)) {
            double y = -1 + r() * .95;
            double a = r() * TURN;
            double w = .12 + .1 * Math.pow(Math.max(0, -.6 - y) / .4, 1.5);
            add(w * Math.cos(a), y, w * Math.sin(a), .55);
        }
        ball(.52, 0, .42, 0, .5, .9);
        ball(.7, -.42, .12, .1, .32, .8);
        ball(.86, .44, .16, -.08, .33, .8);
        ball(1, .16, .72, .2, .24, 2);
    }

    private static boolean inside(double[][] p, double x, double y) {
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            if (p[i][1] > y != p[j][1] > y && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) in = !in;
        }
        return in;
    }

    private void island() {
        ball(.18, .55, .72, -.35, .26, 2);
        while (until(.82)) {
            double a = r() * TURN;
            double wave = 1 + .16 * Math.sin(3 * a) + .09 * Math.sin(7 * a + 1);
            if (r() < .45) {
                double d = Math.sqrt(r()) * .78 * wave;
                add(d * Math.cos(a), .02 + .05 * Math.sin(5 * d + a), d * Math.sin(a), .9);
            } else {
                double k = r();
                double d = .78 * wave * Math.pow(1 - k, 1.35) + .02;
                add(d * Math.cos(a), -k * .95 - .05 * Math.sin(9 * a) * k, d * Math.sin(a), mix(.8, .35, k));
            }
        }
        box(.88, -.18, .2, .05, .09, .2, .09, 1);
        box(.92, .02, .13, -.05, .07, .13, .07, 1);
        while (room()) {
            double t = r();
            double a = r() * TURN;
            add(-.42 + .2 * (1 - t) * Math.cos(a), .1 + t * .36, .3 + .2 * (1 - t) * Math.sin(a), .8);
        }
    }

    /** Uma tecla: a base larga, o topo menor e um traço de comando em cima. */
    private void key() {
        while (until(.86)) {
            double side = r() * 8 - 4;
            double t = r() < .62 ? Math.round(r()) : r();
            double half = mix(.78, .56, t);
            double y = mix(-.42, .34, t);
            double x = Math.abs(side) <= 2 ? (Math.abs(side) - 1) : side > 0 ? 1 : -1;
            double z = Math.abs(side) <= 2 ? (side > 0 ? 1 : -1) : (Math.abs(side) - 3);
            double round = Math.pow(Math.pow(Math.abs(x), 6) + Math.pow(Math.abs(z), 6), -1 / 6.0);
            add(x * round * half, y, z * round * half, t == 0 || t == 1 ? 1 : .5);
        }
        while (room()) {
            double t = r();
            add(mix(-.16, .16, t) + (r() - .5) * .05, .35, mix(.3, -.3, t), 2);
        }
    }

    private void bubble() {
        while (until(.72)) {
            double a = r() * TURN;
            double x = Math.signum(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), .5) * .88;
            double y = Math.signum(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), .5) * .56 + .18;
            if (y < -.3 && x > -.5 && x < -.12) continue;
            add(x, y, r() < .75 ? (r() < .5 ? -.13 : .13) : (r() - .5) * .26, 1);
        }
        while (until(.84)) {
            double t = r();
            boolean left = r() < .5;
            add(left ? mix(-.5, -.56, t) : mix(-.12, -.56, t), mix(-.38, -.82, t), r() < .5 ? -.13 : .13, 1);
        }
        for (int i = 0; room(); i++) {
            double line = i % 3;
            add(mix(-.55, line == 2 ? .1 : .55, r()), .42 - line * .22, .13, line == 0 ? 2 : .8);
        }
    }

    private void chest() {
        box(.5, 0, -.32, 0, .82, .36, .54, 1);
        while (until(.88)) { // a tampa em arco, meio aberta
            double a = r() * Math.PI;
            double x = r() < .6 ? (r() < .5 ? -.82 : .82) : r() * 1.64 - .82;
            if (Math.abs(x) < .82 && r() < .5) a = r() < .5 ? 0 : Math.PI;
            double y = .4 * Math.sin(a);
            double z = .54 - .54 * Math.cos(a);
            double open = .75;
            add(x, .06 + y * Math.cos(open) + z * Math.sin(open), -.54 + z * Math.cos(open) - y * Math.sin(open), 1);
        }
        while (room()) {
            double t = r();
            double a = r() * TURN;
            add(.5 * Math.sqrt(r()) * Math.cos(a), .05 + t * t * .75, .3 * Math.sin(a) * (1 - t * .5), 2);
        }
    }

    private void portal() {
        while (until(.55)) {
            double a = r() * TURN;
            double b = r() * TURN;
            double d = .86 + .09 * Math.cos(b);
            add(d * Math.cos(a) * .8, d * Math.sin(a), .09 * Math.sin(b), 1);
        }
        while (room()) {
            double t = Math.sqrt(r());
            double a = t * 6 + random.nextInt(3) * TURN / 3 + r() * .3;
            add(t * .72 * Math.cos(a) * .8, t * .72 * Math.sin(a), .14 * (1 - t), r() < .3 ? 2 : .75);
        }
    }

    private void sword() {
        polygon(new double[][] {{0, 1.05}, {-.13, .84}, {-.13, -.38}, {.13, -.38}, {.13, .84}}, .035, .25, .6);
        box(.76, 0, -.44, 0, .4, .055, .07, 1);
        while (until(.92)) {
            double a = r() * TURN;
            add(.06 * Math.cos(a), mix(-.5, -.88, r()), .06 * Math.sin(a), .7);
        }
        ball(1, 0, -.96, 0, .1, 2);
    }

    private void gem() {
        while (room()) {
            int i = random.nextInt(8);
            double t = r();
            switch (random.nextInt(6)) {
                case 0 -> edge(.5, .62, i, .5, .62, i + 1, t);
                case 1 -> edge(.86, .28, i, .86, .28, i + 1, t);
                case 2 -> edge(.5, .62, i, .86, .28, i, t);
                case 3 -> edge(.5, .62, i + 1, .86, .28, i, t);
                default -> edge(.86, .28, i, 0, -.95, i, t);
            }
        }
    }

    private void edge(double r1, double y1, int i1, double r2, double y2, int i2, double t) {
        double a = i1 * TURN / 8;
        double b = i2 * TURN / 8;
        add(mix(r1 * Math.cos(a), r2 * Math.cos(b), t), mix(y1, y2, t), mix(r1 * Math.sin(a), r2 * Math.sin(b), t), r() < .12 ? 2 : 1);
    }

    private void fish() {
        ball(.012, .66, .1, .1, .035, 2);
        while (room()) {
            double k = r();
            double t = r();
            if (k < .74) {
                double a = r() * TURN;
                double d = Math.pow(Math.sin(Math.PI * Math.pow(t, .75)), .8);
                add(1 - t * 1.5, .4 * d * Math.cos(a), .19 * d * Math.sin(a), r() < .3 ? .5 : 1);
            } else if (k < .9) {
                double s = r() * 2 - 1;
                add(-.44 - t * .54 * (.75 + .25 * Math.abs(s)), s * (.05 + .46 * t), 0, .9);
            } else {
                add(.35 - t * .62, .36 + .26 * Math.sin(Math.PI * t) * r(), 0, .7);
            }
        }
    }

    private void wheat() {
        while (room()) {
            int stalk = random.nextInt(3) - 1;
            double t = r();
            double lean = stalk * .34;
            if (r() < .28) {
                add(lean * t * t * 1.4 + stalk * .08, mix(-1, .1, t), stalk * .1, .6);
                continue;
            }
            int grain = random.nextInt(7);
            double y = .02 + grain * .13 + (stalk == 0 ? .08 : 0);
            double side = grain == 6 ? 0 : r() < .5 ? -1 : 1;
            double a = r() * TURN;
            double x = lean * 1.4 + stalk * .08 + side * .1 + stalk * grain * .035;
            add(x + .06 * Math.cos(a) + side * .04 * Math.sin(a), y + .095 * Math.sin(a), stalk * .1 + .05 * Math.cos(a * 2), grain > 4 ? 2 : 1);
        }
    }

    private void paw() {
        while (until(.5)) {
            double a = r() * TURN;
            double d = r() < .6 ? 1 : Math.sqrt(r());
            double x = Math.cos(a) * d;
            double y = Math.sin(a) * d;
            add(x * .52 * (1 - .18 * y), -.36 + y * .42 - .12 * x * x, .12 * Math.sqrt(1 - Math.min(1, d * d)) + (r() - .5) * .1, d == 1 ? 1 : .5);
        }
        double[][] toes = {{-.66, .12}, {-.25, .52}, {.25, .52}, {.66, .12}};
        while (room()) {
            double[] toe = toes[random.nextInt(4)];
            double a = r() * TURN;
            double d = r() < .6 ? 1 : Math.sqrt(r());
            add(toe[0] + Math.cos(a) * d * .17, toe[1] + Math.sin(a) * d * .25, (r() - .5) * .14, d == 1 ? 1 : .5);
        }
    }

    /** Três telas, uma atrás da outra. */
    private void frames() {
        while (room()) {
            int i = random.nextInt(3);
            double x = -.22 + i * .22;
            double y = .2 - i * .2;
            double z = -.45 + i * .45;
            double w = .68;
            double h = .42;
            double t = r() * 2 - 1;
            if (r() < .72) {
                if (r() < w / (w + h)) add(x + t * w, y + (r() < .5 ? -h : h), z, i == 2 ? 1 : .6);
                else add(x + (r() < .5 ? -w : w), y + t * h, z, i == 2 ? 1 : .6);
            } else {
                int line = random.nextInt(3);
                add(x - w * .75 + r() * w * (line == 0 ? .6 : 1.1), y + h * .5 - line * .2, z, i == 2 && line == 0 ? 2 : .5);
            }
        }
    }
}
