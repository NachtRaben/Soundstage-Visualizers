package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class DriveScene extends TrafficScene {

    private static final int HORIZON = 52;
    private static final int TOWER = 158;
    private static final double LAMP = 150;
    private static final double TREE = 28;
    private static final double HOUSE = 420;
    private static final double[][] COLOURS = {{120, 30, 34}, {70, 80, 92}, {150, 158, 166}, {30, 52, 82}, {44, 44, 48}, {96, 74, 40}};

    private final int[][] stars = stars(50, 40);
    private final double[] ridge = new double[LW];
    private final List<double[]> lamps = new ArrayList<>();

    public DriveScene() {
        super(DriveTraffic.ROAD, COLOURS, HORIZON);
        Arrays.fill(ridge, 0.3);
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        sky(t, stars, HORIZON, in.treble());
        bend = Math.sin(t * 0.09) * 28 + Math.sin(t * 0.03) * 14;
        double[] target = grouped(in.bars(), 48);
        double k = 1 - Math.exp(-dt / 0.25);
        for (int x = 0; x < LW; x++) {
            double v = target[Math.min(47, (int) Math.floor(Math.abs(x - CX) / CX * 48))];
            ridge[x] += (v - ridge[x]) * k;
            int h = (int) Math.round(3 + ridge[x] * 16 + 3 * Math.sin(x * 0.07));
            for (int y = HORIZON - h; y < HORIZON; y++) set(x, y, y == HORIZON - h ? 0x56c8e8 : 0x0c2a3c);
        }
        // The tower stands on the hills' resting line and reaches the ground, so it stays put while the hills move.
        int towerTop = HORIZON - (int) Math.round(3 + 0.3 * 16 + 3 * Math.sin(TOWER * 0.07));
        int towerFoot = HORIZON - (int) Math.round(3 + 3 * Math.sin(TOWER * 0.07));
        rect(TOWER, towerTop - 13, 1, towerFoot - towerTop + 13, 0x123448);
        rect(TOWER - 1, towerTop - 4, 3, 1, 0x123448);
        rect(TOWER - 1, towerTop - 9, 3, 1, 0x123448);
        if (t % 2.4 < 0.9) {
            set(TOWER, towerTop - 14, 0xff3a2a);
            glowDot(TOWER + 0.5, towerTop - 13.5, 3, 0xff3228, 0.5);
        }

        traffic.step(t, dt);
        double travelled = traffic.travelled, far = DriveTraffic.FAR;
        lamps.clear();
        for (long n = (long) Math.floor((travelled - 60) / LAMP); n * LAMP < travelled + far + LAMP; n++) {
            for (int side = 0; side < 2; side++) {
                double x = side == 0 ? 31 : -31, d = n * LAMP + (side == 0 ? 0 : LAMP / 2) - travelled;
                if (d > -45 && d < far + 20) lamps.add(new double[]{x, d, x > 0 ? x - 8 : x + 8});
            }
        }

        for (int y = HORIZON; y < LH; y++) {
            double p = (y - HORIZON + 0.5) / (LH - HORIZON), d = Q / (p + 0.04), sc = F / d, xo = CX + bendAt(p);
            boolean dashed = (d + travelled) % 40 < 10;
            double hw = Math.max(0.25, 0.55 / sc);
            for (int x = 0; x < LW; x++) {
                double X = (x + 0.5 - xo) / sc + traffic.camX, ax = Math.abs(X);
                double r, g, b;
                if (ax > 24 + hw) { r = 9; g = 14; b = 20; } else { r = 12; g = 20; b = 30; }
                if (ax > 30) {
                    double n = DriveTraffic.hash((int) Math.floor(X / 1.6), (int) Math.floor((d + travelled) / 2.5));
                    double f = 1 + (n - 0.5) * 0.9 * Math.max(0, 1 - d / 220);
                    r = 5 * f; g = 11 * f; b = 9 * f;
                }
                if (Math.abs(ax - 24) < hw || (Math.abs(ax - 12) < hw && dashed)) { r = 118; g = 126; b = 134; }
                else if (Math.abs(ax - 0.6) < hw * 0.8) { r = 150; g = 116; b = 38; }
                double kk = ax > 30 ? 0.4 : 1, lamp = lampLight(X, d) * kk, head = 0.28 * headLight(X, d, 170) * kk;
                set(x, y, pack(r * (1 + lamp * 2) + lamp * 110 + head * 90, g * (1 + lamp * 2) + lamp * 84 + head * 95,
                        b * (1 + lamp * 2) + lamp * 50 + head * 105));
            }
        }

        for (long n = (long) Math.floor((travelled + 2) / TREE); n * TREE < travelled + far; n++) {
            for (int side = -1; side <= 1; side += 2) {
                int kk = (int) n, sd = side;
                double wood = DriveTraffic.hash(Math.floorDiv(kk, 9), side * 7 + 3), h1 = DriveTraffic.hash(kk, side),
                        h2 = DriveTraffic.hash(kk * 3 + 1, side + 5);
                int slot = (int) Math.floor(kk * TREE / HOUSE);
                boolean house = DriveTraffic.hash(slot, side * 11) < 0.35 && slot != (int) Math.floor((kk - 1) * TREE / HOUSE);
                if (house) {
                    double hh = DriveTraffic.hash(slot, side * 13);
                    boolean[] windows = {DriveTraffic.hash(slot, 1) > 0.35, DriveTraffic.hash(slot, 2) > 0.6, DriveTraffic.hash(slot, 3) > 0.45};
                    place(kk * TREE, () -> drawHouse(kk * TREE, sd * (62 + 20 * hh), 22 + 10 * hh, hh > 0.4, windows));
                } else if (wood > 0.3 && h1 > 0.25) {
                    place(kk * TREE + h2 * TREE * 0.8, () -> drawTree(kk * TREE + h2 * TREE * 0.8, sd * (58 + 34 * h2 + 12 * h1), 18 + 16 * h1, 10 + 10 * h2, h2 > 0.45, h1));
                    if (h2 > 0.6) place(kk * TREE + h1 * TREE, () -> drawTree(kk * TREE + h1 * TREE, sd * (80 + 40 * h1), 22 + 14 * h2, 12 + 8 * h1, h1 > 0.5, h2));
                }
            }
        }
        for (long n = (long) Math.floor((travelled + 2) / 100); n * 100 < travelled + far; n++) {
            double at = n * 100;
            place(at, () -> drawPost(at, 27.5));
            place(at + 50, () -> drawPost(at + 50, -27.5));
        }
        for (double[] lamp : lamps) if (lamp[1] > 2) later(lamp[1], () -> drawPole(lamp, in.glow()));
        if (traffic.slow != null) {
            DriveTraffic.Vehicle c = traffic.slow;
            if (c.at - travelled > 1.5) later(c.at - travelled, () -> drawCar(c, false));
        }
        for (DriveTraffic.Vehicle o : traffic.oncoming) if (o.at - travelled > 1.5) later(o.at - travelled, () -> drawCar(o, true));
        if (traffic.figure != null && traffic.figure.at - travelled > 1.5) {
            DriveTraffic.Figure f = traffic.figure;
            later(f.at - travelled, () -> drawFigure(f, t));
        }
        later(DriveTraffic.CAR_D, () -> drawOwn(t));
        drawItems();
    }

    private void place(double at, Runnable draw) {
        double d = at - traffic.travelled;
        if (d > 2 && d < DriveTraffic.FAR) later(d, draw);
    }

    private double lampLight(double x, double d) {
        double l = 0;
        for (double[] lamp : lamps) {
            double dd = (d - lamp[1]) / 42, dx = (x - lamp[2]) / 26, r2 = dd * dd + dx * dx;
            if (r2 < 1) l += 0.3 * (1 - r2) * (1 - r2);
        }
        return l;
    }

    private double lit(double x, double d) {
        return Math.min(1, 0.15 + lampLight(x, d) * 1.8 + headLight(x, d, 220) * 0.95);
    }

    private static int shade(double[] c, double l) {
        return scale(c, 0.22 + 0.78 * l);
    }

    private void drawPole(double[] lamp, double glow) {
        double[] b = proj(lamp[0], lamp[1], 0);
        double sc = b[2], h = 30 * sc, arm = 8 * sc;
        int dir = lamp[0] > 0 ? -1 : 1, metal = 0x182e3c;
        box(b[0], b[1] - h, 0.6 * sc, h, metal);
        box(dir > 0 ? b[0] : b[0] - arm, b[1] - h, arm, 0.4 * sc, metal);
        double hx = b[0] + dir * arm, hy = b[1] - h + 0.5 * sc;
        box(hx - 0.9 * sc, hy - 0.3 * sc, 1.8 * sc, 0.6 * sc, 0xffd696);
        glowDot(hx, hy, Math.min(9, 1.5 + 2 * sc), 0xffc878, 0.5 + 0.35 * glow);
    }

    private void drawCar(DriveTraffic.Vehicle c, boolean facing) {
        double d = c.at - traffic.travelled, far = DriveTraffic.FAR;
        if (d > far) {
            if (!facing) return;
            double[] b = proj(c.x, far, 0);
            double a = Math.min(1, (far + 420 - d) / 400) * 0.8;
            if (a > 0) {
                glowDot(b[0] - 0.5, horizon - 0.5, 1.6, 0xebf0ff, a);
                glowDot(b[0] + 0.5, horizon - 0.5, 1.6, 0xebf0ff, a);
            }
            return;
        }
        double[] b = proj(c.x, d, 0);
        double sc = b[2], x = b[0], y = b[1], cw = 6 * sc, ch = 4.6 * sc, l = lit(c.x, d);
        box(x - cw * 0.52, y - 0.3 * sc, cw * 1.04, 0.3 * sc + 1, 0x04070a);
        box(x - cw * 0.45, y - ch * 0.2, cw * 0.2, ch * 0.2, 0x06080a);
        box(x + cw * 0.25, y - ch * 0.2, cw * 0.2, ch * 0.2, 0x06080a);
        box(x - cw / 2, y - ch * 0.64, cw, ch * 0.48, shade(c.colour, l));
        box(x - cw * 0.38, y - ch, cw * 0.76, ch * 0.38, shade(new double[]{c.colour[0] * 0.8, c.colour[1] * 0.8, c.colour[2] * 0.8}, l));
        box(x - cw * 0.32, y - ch * 0.95, cw * 0.64, ch * 0.28, shade(new double[]{24, 34, 46}, l));
        if (facing) {
            for (int sd = -1; sd <= 1; sd += 2) {
                double hx = x + sd * cw * 0.33, hy = y - ch * 0.42;
                box(hx - cw * 0.08, hy - ch * 0.05, cw * 0.16, ch * 0.1, 0xf0f4ff);
                glowDot(hx, hy, Math.min(6, 1.5 + 1.2 * sc), 0xebf0ff, 0.8);
            }
        } else {
            for (int sd = -1; sd <= 1; sd += 2) {
                double tx = x + sd * cw * 0.39, ty = y - ch * 0.46;
                box(tx - cw * 0.09, ty - ch * 0.06, cw * 0.18, ch * 0.12, 0xd2221c);
                glowDot(tx, ty, Math.min(5, 1 + 1.2 * sc), 0xff281e, 0.4);
            }
            box(x - cw * 0.1, y - ch * 0.36, cw * 0.2, ch * 0.1, shade(new double[]{170, 176, 184}, l));
        }
    }

    private void drawFigure(DriveTraffic.Figure f, double t) {
        double d = f.at - traffic.travelled;
        double[] b = proj(f.x, d, 0);
        double height = (f.deer ? 5.6 : 5.8) * b[2], l = lit(f.x, d);
        if (f.deer) {
            int coat = shade(new double[]{154, 118, 80}, l), dark = shade(new double[]{94, 70, 48}, l);
            part(b, height, -0.36, 0, 0.06, 0.42, dark);
            part(b, height, -0.26, 0, 0.06, 0.42, coat);
            part(b, height, 0.2, 0, 0.06, 0.42, dark);
            part(b, height, 0.3, 0, 0.06, 0.42, coat);
            part(b, height, -0.4, 0.38, 0.78, 0.25, coat);
            part(b, height, -0.45, 0.55, 0.06, 0.06, shade(new double[]{232, 224, 208}, l));
            part(b, height, 0.28, 0.55, 0.12, 0.26, coat);
            part(b, height, 0.32, 0.74, 0.24, 0.12, coat);
            part(b, height, 0.32, 0.86, 0.03, 0.14, dark);
            part(b, height, 0.35, 0.95, 0.1, 0.03, dark);
            part(b, height, 0.26, 0.92, 0.07, 0.03, dark);
            if (l > 0.45) glowDot(b[0] - 0.5 * height, b[1] - 0.82 * height, 1.2, 0xd8ffb0, (l - 0.45) * (0.7 + 0.3 * Math.sin(t * 9)));
        } else {
            int cloth = shade(new double[]{76, 106, 140}, l), skin = shade(new double[]{216, 168, 136}, l), legs = shade(new double[]{42, 52, 66}, l);
            double stride = Math.sin(t * 4) * 0.05;
            part(b, height, -0.08 + stride, 0, 0.06, 0.46, legs);
            part(b, height, 0.02 - stride, 0, 0.06, 0.46, legs);
            part(b, height, -0.1, 0.45, 0.2, 0.38, cloth);
            part(b, height, -0.14, 0.5, 0.04, 0.28, cloth);
            part(b, height, 0.1, 0.5, 0.04, 0.28, cloth);
            part(b, height, -0.06, 0.84, 0.12, 0.16, skin);
            glowDot(b[0] - 0.13 * height, b[1] - 0.5 * height, 1 + 0.6 * b[2], 0xffc070, 0.6);
        }
    }

    private void part(double[] b, double height, double x, double y, double w, double h, int rgb) {
        double a = b[0] - x * height, e = b[0] - (x + w) * height;
        box(Math.min(a, e), b[1] - (y + h) * height, Math.abs(e - a), h * height, rgb);
    }

    private void drawTree(double at, double x, double treeH, double treeW, boolean pine, double seed) {
        double d = at - traffic.travelled;
        double[] b = proj(x, d, 0);
        double h = treeH * b[2], w = treeW * b[2], l = 0.06 + 0.5 * lampLight(x - Math.signum(x) * 14, d);
        double[] darkC = {6 + 60 * l, 12 + 50 * l, 14 + 34 * l};
        int dark = pack(darkC), rim = 0x142c3a;
        box(b[0] - 0.4 * b[2], b[1] - h * 0.4, 0.8 * b[2], h * 0.4, scale(darkC, 0.8));
        if (pine) {
            span(b[0], b[1] - h, b[1] - h * 0.15, w / 2, dark);
            box(b[0], b[1] - h, 1, 1, rim);
        } else {
            double cy = b[1] - h * 0.62, r = w / 2;
            for (int y = (int) Math.round(cy - h * 0.38); y < Math.round(cy + h * 0.3); y++) {
                double q = (y + 0.5 - cy) / (y < cy ? h * 0.38 : h * 0.3);
                double hw = r * Math.sqrt(Math.max(0, 1 - q * q)) * (1 + 0.12 * Math.sin(y * 1.7 + seed * 9));
                if (hw >= 0.5) rect((int) Math.round(b[0] - hw), y, (int) Math.round(hw * 2), 1, y < cy - h * 0.34 ? rim : dark);
            }
        }
    }

    private void drawHouse(double at, double x, double width, boolean porch, boolean[] windows) {
        double d = at - traffic.travelled;
        double[] b = proj(x, d, 0);
        double sc = b[2], w = width * sc, h = 11 * sc, roof = 7 * sc;
        box(b[0] - w / 2, b[1] - h, w, h, 0x0c1216);
        span(b[0], b[1] - h - roof, b[1] - h, w * 0.58, 0x080c10);
        for (int k = 0; k < windows.length; k++) {
            double wx = b[0] - w * 0.36 + k * w * 0.26, wy = b[1] - h * 0.68;
            box(wx, wy, Math.max(1, 3 * sc), Math.max(1, 3 * sc), windows[k] ? 0xffc46e : 0x10181e);
            if (windows[k]) glowDot(wx + 1.5 * sc, wy + 1.5 * sc, 2 + 4 * sc, 0xffb45a, 0.35);
        }
        if (porch) glowDot(b[0] + w * 0.42, b[1] - h * 0.55, 2 + 6 * sc, 0xffd28c, 0.45);
    }

    private void drawPost(double at, double x) {
        double d = at - traffic.travelled;
        double[] b = proj(x, d, 0);
        double sc = b[2], ahead = d - DriveTraffic.CAR_D;
        box(b[0] - 0.15 * sc, b[1] - 3.6 * sc, Math.max(1, 0.3 * sc), 3.6 * sc, 0x1a2228);
        double cone = 6 + 0.2 * ahead, q = (x - traffic.laneX) / cone;
        double r = ahead > 4 && ahead < 300 ? (1 - ahead / 300) * Math.exp(-q * q) : 0;
        double[] c = x > 0 ? new double[]{235, 240, 250} : new double[]{250, 200, 60};
        box(b[0] - 0.15 * sc, b[1] - 3.5 * sc, Math.max(1, 0.3 * sc), Math.max(1, 0.6 * sc), scale(c, 0.12 + 0.88 * r));
        if (r > 0.15) glowDot(b[0], b[1] - 3.2 * sc, 1 + 1.5 * sc, pack(c), r * 0.7);
    }

    private void drawOwn(double t) {
        int carX = (int) Math.round(proj(traffic.laneX, DriveTraffic.CAR_D, 0)[0]), carY = 85;
        rect(carX - 12, carY + 15, 24, 2, 0x0a1018);
        rect(carX - 6, carY, 12, 1, 0x1e3550);
        rect(carX - 7, carY + 1, 14, 1, 0x1e3550);
        rect(carX - 6, carY + 2, 12, 4, 0x0b1522);
        rect(carX - 8, carY + 2, 1, 4, 0x3a6a8c);
        rect(carX + 7, carY + 2, 1, 4, 0x3a6a8c);
        rect(carX - 11, carY + 6, 22, 7, 0x2b4f6d);
        rect(carX - 11, carY + 6, 22, 1, 0x4f8fb4);
        boolean braking = traffic.a < -1.2, blink = traffic.blinking(t);
        double tail = braking ? 1 : 0.45;
        for (int sd = -1; sd <= 1; sd += 2) {
            int x0 = sd < 0 ? carX - 10 : carX + 6;
            boolean amber = blink && sd == traffic.blinkSide;
            if (amber) {
                rect(x0, carY + 8, 4, 2, 0xffaa28);
                glowDot(x0 + 2, carY + 9, 5, 0xffaa28, 0.5);
            } else {
                blendRect(x0, carY + 8, 4, 2, 0xff3228, tail);
                if (braking) glowDot(x0 + 2, carY + 9, 5, 0xff281e, 0.45);
            }
        }
        rect(carX - 3, carY + 9, 6, 2, 0xc9d6e0);
        rect(carX - 11, carY + 13, 22, 2, 0x15212e);
        rect(carX - 10, carY + 15, 4, 2, 0x05080c);
        rect(carX + 6, carY + 15, 4, 2, 0x05080c);
        blendRect(carX - 11, carY + 17, 22, 1, 0xff3228, 0.12 * tail);
    }
}
