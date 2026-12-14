package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class RouteScene extends TrafficScene {

    private static final int HORIZON = 50;
    private static final int PLANET_X = 152, PLANET_Y = 19, PLANET_R = 12;
    private static final double GATE_STEP = 120;
    private static final double GATE_UP = 7, GATE_RX = 30, GATE_RY = 22;
    private static final int GATE_LIGHTS = 16;
    private static final double[][] HULLS = {{150, 156, 166}, {168, 120, 70}, {96, 110, 128}, {180, 168, 140}, {120, 74, 74}};
    private static final int[] CLOUDS = {0x783cc8, 0x288cd2, 0xc846a0};
    private static final double TAU = Math.PI * 2;

    private final double[] neb = new double[LW];
    private final double[][] dust = new double[170][];
    private final double[][] far = new double[90][];
    private final List<DriveTraffic.Vehicle> racers = new ArrayList<>();
    private final List<double[]> gates = new ArrayList<>();
    private double nextRacer = Double.NaN;
    private double pulse;

    public RouteScene() {
        super(DriveTraffic.SPACE, HULLS, HORIZON);
        Arrays.fill(neb, 0.3);
        for (int i = 0; i < dust.length; i++) dust[i] = mote(10 + random.nextDouble() * 700);
        for (int i = 0; i < far.length; i++) far[i] = new double[]{random.nextInt(LW), random.nextInt(LH), random.nextDouble() * TAU, random.nextDouble()};
    }

    private double[] mote(double z) {
        return new double[]{(random.nextDouble() - 0.5) * 320, -60 + random.nextDouble() * 150, z, random.nextDouble() * TAU};
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now(), mph = DriveTraffic.MPH, farD = DriveTraffic.FAR;
        traffic.step(t, dt);
        if (Double.isNaN(nextRacer)) nextRacer = t + 3;
        if (t > nextRacer) {
            DriveTraffic.Vehicle r = new DriveTraffic.Vehicle();
            r.at = traffic.travelled - 12;
            r.x = (random.nextDouble() < 0.5 ? -1 : 1) * (21 + random.nextDouble() * 5);
            r.up = 4 + random.nextDouble() * 7;
            r.dv = (40 + random.nextDouble() * 35) * mph;
            r.colour = traffic.pick();
            r.seed = random.nextDouble();
            racers.add(r);
            nextRacer = t + 6 + random.nextDouble() * 9;
        }
        for (DriveTraffic.Vehicle r : racers) r.at += (traffic.v + r.dv) * dt;
        racers.removeIf(r -> r.at - traffic.travelled >= farD + 200);
        bend = Math.sin(t * 0.09) * 28 + Math.sin(t * 0.03) * 14;
        pulse = 0.55 + 0.45 * in.glow();

        fill(0x03020a);
        for (int y = 0; y < LH; y++) {
            double k = Math.exp(-Math.pow((y - HORIZON) / 22.0, 2));
            blendRect(0, y, LW, 1, 0x3c1e6e, 0.05 + 0.3 * k);
        }
        for (double[] st : far) {
            double a = (0.25 + 0.5 * st[3]) * (0.6 + 0.4 * Math.sin(t * 0.8 + st[2]) * (0.5 + in.treble()));
            blend((int) st[0], (int) st[1], 0xc8d2ff, a);
        }
        planet(t, in.glow());
        galaxy(in, dt);

        double tail = Math.max(2, traffic.v * 0.07);
        for (int i = 0; i < dust.length; i++) {
            double[] p = dust[i];
            p[2] -= traffic.v * dt;
            double[] head = proj(p[0], Math.max(1, p[2]), p[1]), back = proj(p[0], p[2] + tail, p[1]);
            if (p[2] < 4 || head[0] < -20 || head[0] > LW + 20 || head[1] < -20 || head[1] > LH + 20) {
                dust[i] = mote(600 + random.nextDouble() * 120);
                continue;
            }
            double a = Math.min(0.95, 70 / p[2]) * (0.7 + 0.3 * Math.sin(t * 3 + p[3])) * (0.8 + 0.4 * in.treble());
            line(back[0], back[1], head[0], head[1], 0xc8dcff, a);
            if (p[2] < 60) blend((int) Math.round(head[0]), (int) Math.round(head[1]), 0xebf5ff, a);
        }

        gates.clear();
        double travelled = traffic.travelled;
        for (long k = (long) Math.floor((travelled - 30) / GATE_STEP); k * GATE_STEP < travelled + farD + GATE_STEP; k++) {
            double d = k * GATE_STEP - travelled;
            if (d > -30 && d < farD + 20) gates.add(new double[]{d, k});
        }

        for (long n = (long) Math.floor((travelled + 2) / 60); n * 60 < travelled + farD; n++) {
            int k = (int) n;
            for (int side = -1; side <= 1; side += 2) {
                int sd = side;
                double h1 = DriveTraffic.hash(k, side + 20), h2 = DriveTraffic.hash(k * 5 + 2, side + 30), h3 = DriveTraffic.hash(k * 7 + 3, side + 40);
                if (DriveTraffic.hash(Math.floorDiv(k, 12), side * 17) < 0.25 && Math.floorMod(k, 12) == 3) {
                    place(k * 60, () -> drawStation(k * 60, sd * (90 + 40 * h1), 12 + 20 * h2, t));
                } else if (h1 > 0.3) {
                    double at = k * 60 + h2 * 50;
                    place(at, () -> drawRock(at, sd * (36 + 70 * h2), -14 + 40 * h3, 0.8 + 3.5 * h1 * h1, 0.2 + 0.6 * h3, h1, t));
                }
                if (DriveTraffic.hash(k * 11 + 5, side + 50) > 0.8) {
                    double at = k * 60 + h3 * 60;
                    place(at, () -> drawCloud(at, sd * (15 + 60 * h1), -10 + 40 * h2, 25 + 35 * h3, CLOUDS[(int) Math.floor(h2 * 3) % 3]));
                }
            }
        }
        for (double[] gate : gates) if (gate[0] > 3) later(gate[0], () -> drawGate(gate, t));
        if (traffic.slow != null && traffic.slow.at - travelled > 1.5) {
            DriveTraffic.Vehicle c = traffic.slow;
            later(c.at - travelled, () -> drawFreighter(c, t, in.glow()));
        }
        for (DriveTraffic.Vehicle o : traffic.oncoming) if (o.at - travelled > 1.5) later(o.at - travelled, () -> drawFighter(o, in.glow()));
        for (DriveTraffic.Vehicle r : racers) if (r.at - travelled > 1.5) later(r.at - travelled, () -> drawFighter(r, in.glow()));
        if (traffic.figure != null && traffic.figure.at - travelled > 1.5) {
            DriveTraffic.Figure f = traffic.figure;
            later(f.at - travelled, () -> drawDrifter(f, t));
        }
        later(DriveTraffic.CAR_D, () -> drawOwn(t, in.glow()));
        drawItems();
    }

    private void place(double at, Runnable draw) {
        double d = at - traffic.travelled;
        if (d > 2 && d < DriveTraffic.FAR) later(d, draw);
    }

    private void planet(double t, double glow) {
        int pr = PLANET_R;
        for (int y = -pr; y <= pr; y++) {
            for (int x = -pr; x <= pr; x++) {
                double r2 = (x * x + y * y) / (double) (pr * pr);
                if (r2 > 1) continue;
                double s = x / (double) pr / Math.sqrt(1 - Math.pow(y / (double) pr, 2) + 1e-6);
                double lon = Math.asin(Math.max(-1, Math.min(1, s)));
                double band = Math.sin(y * 0.9 + 0.6 * Math.sin(lon * 2 + t * 0.15)) * 0.5 + 0.5;
                double light = Math.min(1, Math.max(0.08, (-x * 0.6 - y * 0.5) / pr + Math.sqrt(1 - r2) * 0.6));
                set(PLANET_X + x, PLANET_Y + y, pack((180 + 50 * band) * light, (120 + 40 * band) * light, (90 + 50 * (1 - band)) * light));
            }
        }
        double ring = 0.35 + 0.5 * glow;
        for (int i = 0; i < 629; i++) {
            double a = i * 0.01;
            for (double rr : new double[]{1.55, 1.75, 1.95}) {
                double x = Math.cos(a) * pr * rr, y = Math.sin(a) * pr * rr * 0.28 - x * 0.18;
                if (Math.sin(a) <= 0 && x * x + y * y < pr * pr) continue;
                blend((int) Math.round(PLANET_X + x), (int) Math.round(PLANET_Y + y), 0xe6c8a0, (rr == 1.75 ? 0.75 : 0.45) * ring);
            }
        }
    }

    private void galaxy(SceneInput in, double dt) {
        double[] target = grouped(in.bars(), 48);
        double k = 1 - Math.exp(-dt / 0.25);
        for (int x = 0; x < LW; x++) {
            double v = target[Math.min(47, (int) Math.floor(Math.abs(x - CX) / CX * 48))];
            neb[x] += (v - neb[x]) * k;
            double h = 4 + neb[x] * 22, f = Math.abs(x - CX) / CX;
            int c = pack(150 - 110 * f, 60 + 120 * f, 230);
            for (int y = (int) Math.floor(HORIZON - h); y < HORIZON; y++) {
                double q = (y - (HORIZON - h)) / h;
                blend(x, y, c, 0.06 + 0.45 * q * q);
            }
            blend(x, (int) Math.round(HORIZON - h), c, 0.8);
            for (int y = HORIZON; y < HORIZON + h * 0.6; y++) {
                double q = 1 - (y - HORIZON) / (h * 0.6);
                blend(x, y, c, 0.04 + 0.4 * q * q);
            }
        }
    }

    private double lit(double x, double d) {
        double l = 0.25 + headLight(x, d, 220) * 0.9;
        for (double[] gate : gates) {
            double dd = (d - gate[0]) / 40;
            if (Math.abs(dd) < 1) l += 0.35 * pulse * (1 - dd * dd);
        }
        return Math.min(1, l);
    }

    private static int shade(double[] c, double l) {
        return scale(c, 0.25 + 0.75 * l);
    }

    private static int shade(double r, double g, double b, double l) {
        double k = 0.25 + 0.75 * l;
        return pack(r * k, g * k, b * k);
    }

    private void drawGate(double[] gate, double t) {
        long k = (long) gate[1];
        double[] c = proj(0, gate[0], GATE_UP);
        double sc = c[2], rx = GATE_RX * sc, ry = GATE_RY * sc, spin = t * 0.3 * (k % 2 != 0 ? 1 : -1);
        int hue = k % 2 != 0 ? 0x5ae6ff : 0xff5adc;
        int steps = Math.max(24, (int) Math.round((rx + ry) * 3));
        int dot = Math.max(1, (int) Math.round(0.5 * sc));
        for (int i = 0; i < steps; i++) {
            double a = i / (double) steps * TAU;
            blendRect((int) Math.round(c[0] + Math.cos(a) * rx), (int) Math.round(c[1] + Math.sin(a) * ry), dot, dot, hue, 0.18 + 0.12 * pulse);
        }
        for (int i = 0; i < GATE_LIGHTS; i++) {
            double a = i / (double) GATE_LIGHTS * TAU + spin, x = c[0] + Math.cos(a) * rx, y = c[1] + Math.sin(a) * ry;
            boolean on = Math.floorMod(i + (int) Math.floor(t * 4), 4) == 0;
            int light = on ? hue : scale(new double[]{(hue >> 16) & 255, (hue >> 8) & 255, hue & 255}, 0.6);
            box(x - 0.4 * sc, y - 0.4 * sc, Math.max(1, 0.8 * sc), Math.max(1, 0.8 * sc), light);
            glowDot(x, y, 1.5 + 1.4 * sc, hue, (on ? 0.5 : 0.25) * pulse + 0.1);
        }
    }

    private boolean farLight(DriveTraffic.Vehicle c, int colour) {
        double d = c.at - traffic.travelled, farD = DriveTraffic.FAR;
        if (d <= farD) return false;
        double[] b = proj(c.x, farD, c.up);
        double a = Math.min(1, (farD + 600 - d) / 500) * 0.8;
        if (a > 0) glowDot(b[0], b[1], 1.8, colour, a);
        return true;
    }

    private void drawFreighter(DriveTraffic.Vehicle c, double t, double glow) {
        if (farLight(c, 0xff9646)) return;
        double d = c.at - traffic.travelled;
        double[] b = proj(c.x, d, c.up);
        double u = b[2], l = lit(c.x, d);
        int hull = shade(92, 98, 110, l), dark = shade(46, 50, 60, l);
        part(b, u, -4.6, -2.6, 9.2, 5.2, hull);
        part(b, u, -4.6, 2.2, 9.2, 0.6, dark);
        int pod = shade(c.colour, l), seam = shade(c.colour[0] * 0.6, c.colour[1] * 0.6, c.colour[2] * 0.6, l);
        for (int sd = -1; sd <= 1; sd += 2) {
            double x0 = sd < 0 ? -7.6 : 4.6;
            part(b, u, x0, -2.2, 3, 4.4, pod);
            part(b, u, x0, -0.75, 3, 0.25, seam);
            part(b, u, x0, 0.75, 3, 0.25, seam);
            part(b, u, sd < 0 ? -4.9 : 4.6, -0.3, 0.3, 0.6, dark);
            if ((t * 1.1 + c.seed) % 1 < 0.5) glowDot(b[0] + (sd < 0 ? -7.6 : 7.6) * u, b[1], Math.min(4, 1 + 0.6 * u), sd < 0 ? 0xff3c3c : 0x3cff78, 0.7);
        }
        part(b, u, -1.8, -4.6, 3.6, 2.1, shade(120, 128, 142, l));
        part(b, u, -1.4, -4.1, 2.8, 0.5, pack((150 + 60 * glow) * 0.7, 210 * 0.7, 255 * 0.7));
        part(b, u, -0.1, -6.4, 0.2, 1.8, dark);
        if ((t * 0.8 + c.seed * 3) % 1 < 0.12) glowDot(b[0], b[1] - 6.4 * u, Math.min(4, 1 + 0.5 * u), 0xffffff, 0.9);
        for (double ex : new double[]{-2.7, 0, 2.7}) {
            ellipse(b[0] + ex * u, b[1] + 0.6 * u, 1.15 * u, 1.15 * u, dark);
            ellipse(b[0] + ex * u, b[1] + 0.6 * u, 0.75 * u, 0.75 * u, 0xffbe78);
            glowDot(b[0] + ex * u, b[1] + 0.6 * u, Math.min(7, 1.5 + 1.3 * u), 0xff8232, 0.55 + 0.25 * glow);
        }
    }

    private void part(double[] b, double u, double x, double y, double w, double h, int rgb) {
        box(b[0] + x * u, b[1] + y * u, w * u, h * u, rgb);
    }

    private void drawFighter(DriveTraffic.Vehicle c, double glow) {
        if (farLight(c, 0xaadcff)) return;
        double d = c.at - traffic.travelled;
        double[] b = proj(c.x, d, c.up);
        double u = b[2] * 1.3, l = lit(c.x * 0.5, d);
        int body = shade(c.colour, l), wing = shade(c.colour[0] * 0.75, c.colour[1] * 0.75, c.colour[2] * 0.75, l);
        for (int sd = -1; sd <= 1; sd += 2) {
            for (double x = 1.2; x < 6.2; x += Math.max(0.15, 0.5 / u)) {
                double y = -(x - 1.2) * 0.28, th = 0.7 - (x - 1.2) * 0.08;
                box(b[0] + sd * x * u, b[1] + y * u, Math.max(1, u * 0.2), Math.max(1, th * u), wing);
            }
            box(b[0] + sd * 6.2 * u - 0.5, b[1] - 1.6 * u, Math.max(1, 0.3 * u), Math.max(1, 1.2 * u), body);
            glowDot(b[0] + sd * 6.3 * u, b[1] - 1.6 * u, Math.min(4, 1 + 0.6 * u), sd > 0 ? 0xff3c3c : 0x3cff78, 0.8);
        }
        ellipse(b[0], b[1], 1.5 * u, 1.3 * u, body);
        if (c.dv == 0) {
            ellipse(b[0], b[1] - 0.5 * u, 0.9 * u, 0.55 * u, scale(new double[]{90, 190, 240}, 0.5 + 0.5 * l));
            box(b[0] - 0.5 * u, b[1] - 0.75 * u, Math.max(1, 0.3 * u), Math.max(1, 0.2 * u), 0xdcfaff);
            for (int sd = -1; sd <= 1; sd += 2) glowDot(b[0] + sd * 0.7 * u, b[1] + 0.7 * u, Math.min(6, 1.5 + 1.2 * u), 0xc8e6ff, 0.85);
        } else {
            box(b[0] - 0.25 * u, b[1] - 1.9 * u, Math.max(1, 0.5 * u), Math.max(1, 0.7 * u), wing);
            ellipse(b[0], b[1] + 0.2 * u, 0.8 * u, 0.8 * u, 0xffc896);
            glowDot(b[0], b[1] + 0.2 * u, Math.min(8, 2 + 1.6 * u), 0xff8c3c, 0.7 + 0.2 * glow);
        }
    }

    private void drawDrifter(DriveTraffic.Figure f, double t) {
        double d = f.at - traffic.travelled;
        double[] b = proj(f.x, d, 3 + Math.sin(t * 0.7) * 0.6);
        double l = lit(f.x, d);
        if (f.deer) {
            double r = 2.6 * b[2], spin = t * 0.6;
            for (int yy = -(int) Math.ceil(r); yy <= Math.ceil(r); yy++) {
                double q = yy / r, w = r * Math.sqrt(Math.max(0, 1 - q * q)) * (0.8 + 0.2 * Math.sin(yy * 1.3 + spin * 3));
                if (w < 0.5) continue;
                double k = 0.5 + 0.5 * Math.cos(spin + yy * 0.4);
                rect((int) Math.round(b[0] - w), (int) Math.round(b[1] + yy), (int) Math.round(w * 2), 1, shade(96 + 40 * k, 86 + 34 * k, 80 + 26 * k, l));
            }
            box(b[0] - r * 0.2, b[1] - r * 0.3, Math.max(1, r * 0.3), Math.max(1, r * 0.25), shade(60, 54, 52, l));
        } else {
            double u = 3.2 * b[2], wave = Math.sin(t * 3) * 0.12;
            int suit = shade(220, 226, 232, l);
            box(b[0] - u * 0.2, b[1] - u * 0.5, u * 0.4, u * 0.55, suit);
            box(b[0] - u * 0.17, b[1] - u * 0.8, u * 0.34, u * 0.32, suit);
            box(b[0] - u * 0.11, b[1] - u * 0.72, u * 0.22, u * 0.14, 0xffbe50);
            box(b[0] - u * 0.38, b[1] - u * (0.5 + wave + 0.25), u * 0.14, u * 0.3, suit);
            box(b[0] + u * 0.24, b[1] - u * 0.45, u * 0.12, u * 0.36, suit);
            box(b[0] - u * 0.16, b[1] + u * 0.05, u * 0.12, u * 0.32, suit);
            box(b[0] + u * 0.04, b[1] + u * 0.05, u * 0.12, u * 0.32, suit);
            box(b[0] + u * 0.2, b[1] - u * 0.45, u * 0.2, u * 0.4, shade(150, 156, 166, l));
            glowDot(b[0] + u * 0.3, b[1] - u * 0.4, Math.min(4, 1 + 0.5 * b[2]), 0xff503c, 0.5 + 0.4 * Math.sin(t * 5));
        }
    }

    private void drawRock(double at, double x, double up, double size, double spinRate, double seed, double t) {
        double d = at - traffic.travelled;
        double[] b = proj(x, d, up);
        double rad = size * b[2], l = 0.3 + 0.7 * lit(x * 0.5, d), spin = t * spinRate + seed * 7;
        if (rad < 0.6) {
            box(b[0], b[1], 1, 1, shade(90, 84, 96, l));
            return;
        }
        int edge = shade(140, 130, 150, l);
        for (int yy = -(int) Math.ceil(rad); yy <= Math.ceil(rad); yy++) {
            double q = yy / rad, w = rad * Math.sqrt(Math.max(0, 1 - q * q)) * (0.75 + 0.25 * Math.sin(yy / Math.max(1, rad) * 3 + spin));
            if (w < 0.5) continue;
            double k = Math.max(0, 0.6 - q * 0.6 + 0.2 * Math.sin(spin + yy));
            int x0 = (int) Math.round(b[0] - w), y = (int) Math.round(b[1] + yy);
            rect(x0, y, (int) Math.round(w * 2), 1, shade(46 + 70 * k, 42 + 60 * k, 52 + 56 * k, l));
            set(x0, y, edge);
        }
    }

    private void drawStation(double at, double x, double up, double t) {
        double d = at - traffic.travelled;
        double[] b = proj(x, d, up);
        double sc = b[2], r = 14 * sc, spin = t * 0.25;
        for (double a = 0; a < TAU; a += 0.6 / Math.max(1, r)) {
            boolean win = Math.floorMod((int) Math.floor((a + spin) * 4), 3) == 0;
            box(b[0] + Math.cos(a) * r, b[1] + Math.sin(a) * r * 0.35, Math.max(1, sc * 1.2), Math.max(1, sc * 1.2), win ? 0xffd282 : 0x465060);
        }
        box(b[0] - sc, b[1] - r * 0.6, Math.max(1, 2 * sc), r * 1.2, 0x5a6474);
        box(b[0] - 0.4 * r, b[1] - 0.15 * sc, 0.8 * r, Math.max(1, 0.3 * sc), 0x465060);
        glowDot(b[0], b[1] - r * 0.6, Math.min(5, 1 + sc), 0x78ffa0, 0.4 + (t % 1.5 < 0.2 ? 0.4 : 0));
    }

    private void drawCloud(double at, double x, double up, double radius, int colour) {
        double d = at - traffic.travelled;
        if (d < 4) return;
        double[] b = proj(x, d, up);
        double r = Math.min(110, radius * b[2]), a = 0.16 * Math.min(1, (DriveTraffic.FAR - d) / 120) * Math.min(1, d / 30);
        if (a <= 0 || r < 1) return;
        int x0 = (int) Math.max(0, Math.floor(b[0] - r)), x1 = (int) Math.min(LW - 1, Math.ceil(b[0] + r));
        int y0 = (int) Math.max(0, Math.floor(b[1] - r)), y1 = (int) Math.min(LH - 1, Math.ceil(b[1] + r));
        for (int y = y0; y <= y1; y++) {
            for (int xx = x0; xx <= x1; xx++) {
                double q = Math.sqrt((xx + 0.5 - b[0]) * (xx + 0.5 - b[0]) + (y + 0.5 - b[1]) * (y + 0.5 - b[1])) / r;
                if (q >= 1) continue;
                double w = q < 0.6 ? 1 - 0.6 * q / 0.6 : 0.4 * (1 - q) / 0.4;
                add(xx, y, colour, a * w);
            }
        }
    }

    private void drawOwn(double t, double glow) {
        int cx = (int) Math.round(proj(traffic.laneX, DriveTraffic.CAR_D, 0)[0]), cy = 84;
        double thrust = Math.max(0.2, Math.min(1, 0.7 + traffic.a * 0.02)) * (0.75 + 0.25 * glow);
        double[] lane = traffic.laneState(t);
        double latA = lane[2];
        int tilt = (int) Math.max(-2, Math.min(2, Math.round(lane[1] * 0.15)));
        for (int r = 0; r < 9; r++) {
            double w = 4 + r * 1.3;
            rect(cx - (int) Math.round(w), cy + 4 + r, (int) Math.round(w * 2), 1, 0x0e1424);
        }
        rect(cx - 4, cy + 4, 8, 1, 0x2a3c66);
        for (int k = 0; k < 4; k++) {
            rect(cx - 15 + k, cy + 11 + (int) Math.round(-tilt * (1 - k / 4.0)), 3, 2, 0x1a2846);
            rect(cx + 12 - k, cy + 11 + (int) Math.round(tilt * (1 - k / 4.0)), 3, 2, 0x1a2846);
        }
        rect(cx - 3, cy + 1, 6, 3, 0x6fd0ff);
        rect(cx - 2, cy + 1, 2, 1, 0xc8f0ff);
        rect(cx - 13, cy + 12, 26, 1, 0x4466aa);
        for (int sd = -1; sd <= 1; sd += 2) {
            int ex = cx + sd * 6;
            rect(ex - 2, cy + 9, 4, 3, 0x9fe6ff);
            glowDot(ex, cy + 10.5, 4 + 4 * thrust, 0x5abeff, 0.35 + 0.45 * thrust);
            int tipX = cx + sd * 15 - (sd > 0 ? 1 : 0), tipY = cy + 11 + sd * tilt;
            set(tipX, tipY, sd < 0 ? 0xc82828 : 0x28c85a);
            double push = Math.min(1, Math.abs(latA) / 25);
            if (latA * sd < 0 && push > 0.08) {
                double flick = 0.6 + 0.4 * Math.sin(t * 47 + sd);
                for (int k = 1; k <= 3; k++) blend(tipX + sd * k, tipY - 1, 0xe6f0ff, push * flick * (1 - k / 4.0));
                glowDot(tipX + sd * 2, tipY - 1, 3 + 3 * push, 0xd2e6ff, 0.55 * push * flick);
            }
            int plume = 3 + (int) Math.round(5 * thrust);
            for (int k = 0; k < plume; k++) blendRect(ex - 1, cy + 12 + k, 2, 1, 0x78c8ff, 0.5 * thrust * (1 - k / 9.0));
        }
        blendRect(cx - 9, cy + 13, 18, 3, 0x5abeff, 0.15 * thrust);
    }
}
