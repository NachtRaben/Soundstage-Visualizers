package com.nachtraben.soundstage.visualizers.scene;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TunnelScene extends VectorScene {

    public static final int RINGS = 36;
    public static final int STRIDE = 64;
    public static final int SHAPE = 16;
    public static final int OFFSET = 8192;
    public static final int GRID_X = 16;
    public static final int GRID_Y = 9;
    public static final int CELLS = RINGS * STRIDE;
    public static final int LIST = CELLS + 2 * GRID_X * GRID_Y;
    public static final int MAX_ENTRIES = RINGS * GRID_X * GRID_Y;
    private static final double MAX_Z = 9;
    private static final double SPEED = 0.7;
    private static final int BANDS = CardParams.MAX_BANDS;

    private record Ring(double[] shape, double bright, double ox, double oy, double hue, double[] z) {}

    private final List<Ring> rings = new ArrayList<>();
    private final double[][] placed = new double[RINGS][4];
    private final int[] count = new int[GRID_X * GRID_Y];
    private final int[] start = new int[GRID_X * GRID_Y];
    private final int[] fill = new int[GRID_X * GRID_Y];
    private double acc;
    private double t;
    private double glow;
    private double hue = 30;

    public TunnelScene() {
        super((LIST + MAX_ENTRIES) / 2 / DATA_WIDTH + 1);
    }

    private static double[] camPath(double t) {
        double s = t * 0.65;
        return new double[]{Math.sin(s * 0.13) * 0.55 + Math.sin(s * 0.051 + 1) * 0.35,
                Math.cos(s * 0.097) * 0.32 + Math.sin(s * 0.043 + 2) * 0.18};
    }

    @Override
    protected void update(SceneInput in, double dt) {
        t = in.now();
        glow = in.glow();
        hue = in.hue();
        double gap = MAX_Z / RINGS;
        acc += dt * SPEED;
        for (Ring r : rings) r.z()[0] += dt * SPEED;
        while (acc >= gap || rings.isEmpty()) {
            acc = Math.max(0, acc - gap);
            double[] o = camPath(t);
            double[] shape = new double[BANDS];
            double[] bars = in.bars();
            for (int b = 0; b < BANDS; b++) shape[b] = b < bars.length ? bars[b] : 0;
            rings.add(0, new Ring(shape, 0.45 + 0.55 * glow, o[0], o[1], (hue + t * 12) % 360, new double[]{0.35}));
        }
        rings.removeIf(r -> r.z()[0] >= MAX_Z);
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_TUNNEL);
        double u = height / 720.0, focal = Math.min(width, height) * 0.42, cx = width / 2.0, cy = height / 2.0;
        double[] cam = camPath(t);
        int count = Math.min(RINGS, rings.size());
        double farX = cx, farY = cy, farHue = hue;
        for (int k = 0; k < count; k++) {
            Ring ring = rings.get(k);
            double z = ring.z()[0];
            double x = cx + (ring.ox() - cam[0]) * focal / z * 1.6, y = cy + (ring.oy() - cam[1]) * focal / z * 1.6;
            double depth = z / MAX_Z, fog = Math.pow(1 - depth, 1.6) * Math.min(1, (z - 0.35) * 4 + 0.15);
            int at = k * STRIDE;
            put(at, (int) Math.round((x + OFFSET) * 4));
            put(at + 1, (int) Math.round((y + OFFSET) * 4));
            put(at + 2, (int) Math.round(focal / z * 4));
            put(at + 3, (int) Math.round(Math.max(0.6, 2.4 / z) * u * 64));
            colour(at + 4, hsla(ring.hue(), 0.85, (50 + 20 * ring.bright()) / 100, fog * ring.bright()));
            colour(at + 6, hsla(ring.hue(), 0.7, 0.55, fog * 0.35));
            put(at + 8, (int) Math.round(Math.max(0.5, 1.2 / z) * u * 64));
            for (int b = 0; b < BANDS; b++) put(at + SHAPE + b, (int) Math.round(ring.shape()[b] * 4096));
            placed[k][0] = unpack(Math.round((x + OFFSET) * 4));
            placed[k][1] = unpack(Math.round((y + OFFSET) * 4));
            placed[k][2] = Math.round(focal / z * 4) / 4.0;
            placed[k][3] = Math.round(Math.max(0.6, 2.4 / z) * u * 64) / 64.0;
            farX = x;
            farY = y;
            farHue = ring.hue();
        }
        bin(count, width, height);
        params.set(CardParams.SCENE, count);
        params.set(CardParams.SCENE + 1, (int) Math.round((farX + OFFSET) * 4));
        params.set(CardParams.SCENE + 2, (int) Math.round((farY + OFFSET) * 4));
        params.colour(CardParams.SCENE + 3, hsla(farHue, 0.8, 0.6, 0.12 + 0.12 * glow));
    }

    private static double unpack(long stored) {
        return stored / 4.0 - OFFSET;
    }

    private void bin(int rings, int width, int height) {
        Arrays.fill(count, 0);
        double cellW = width / (double) GRID_X, cellH = height / (double) GRID_Y;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) {
                int at = 0;
                for (int c = 0; c < count.length; c++) {
                    start[c] = at;
                    at += count[c];
                    fill[c] = 0;
                }
            }
            for (int k = 0; k < rings; k++) {
                double[] r = placed[k];
                double outer = r[2] * 1.38 + r[3] + 4, inner = r[2] - r[3] - 1;
                if (k + 1 < rings) {
                    double[] next = placed[k + 1];
                    inner = Math.min(inner, next[2] - 4 - Math.hypot(next[0] - r[0], next[1] - r[1]));
                }
                for (int cy = 0; cy < GRID_Y; cy++) {
                    double y0 = cy * cellH, y1 = y0 + cellH;
                    double dy = Math.max(0, Math.max(y0 - r[1], r[1] - y1));
                    double fy = Math.max(Math.abs(y0 - r[1]), Math.abs(y1 - r[1]));
                    for (int cx = 0; cx < GRID_X; cx++) {
                        double x0 = cx * cellW, x1 = x0 + cellW;
                        double dx = Math.max(0, Math.max(x0 - r[0], r[0] - x1));
                        double fx = Math.max(Math.abs(x0 - r[0]), Math.abs(x1 - r[0]));
                        if (Math.hypot(dx, dy) > outer || Math.hypot(fx, fy) < inner) continue;
                        int c = cy * GRID_X + cx;
                        if (pass == 0) count[c]++;
                        else put(LIST + start[c] + fill[c]++, k);
                    }
                }
            }
        }
        for (int c = 0; c < count.length; c++) {
            put(CELLS + 2 * c, start[c]);
            put(CELLS + 2 * c + 1, count[c]);
        }
    }

    private void colour(int at, int argb) {
        put(at, ((argb >> 16) & 0xFF) << 8 | ((argb >> 8) & 0xFF));
        put(at + 1, (argb & 0xFF) << 8 | (argb >>> 24));
    }
}
