package com.nachtraben.soundstage.visualizers.scene;


import java.util.Arrays;
import java.util.Random;

public final class LanternsScene extends VectorScene {

    public static final int COUNT = 96;
    public static final int STRIDE = 8;
    public static final int GRID_X = 16;
    public static final int GRID_Y = 9;
    public static final int CELLS = COUNT * STRIDE;
    public static final int LIST = CELLS + 2 * GRID_X * GRID_Y;
    public static final int MAX_ENTRIES = 2048;
    private static final double TAU = Math.PI * 2;
    private static final int BANDS = CardParams.MAX_BANDS;

    private final Random random = new Random();
    private final double[][] lights = new double[COUNT][];
    private final double[][] drawn = new double[COUNT][5];
    private final int[] count = new int[GRID_X * GRID_Y];
    private final int[] start = new int[GRID_X * GRID_Y];
    private final int[] fill = new int[GRID_X * GRID_Y];

    public LanternsScene() {
        super((LIST + MAX_ENTRIES) / 2 / DATA_WIDTH + 1);
        for (int i = 0; i < COUNT; i++) {
            int band = Math.min(BANDS - 1, (int) Math.floor(Math.pow(random.nextDouble(), 1.25) * BANDS));
            lights[i] = new double[]{random.nextDouble(), random.nextDouble(), band, random.nextDouble() * TAU,
                    0.4 + random.nextDouble() * 0.8, 0, random.nextDouble() * 20, 14 + random.nextDouble() * 14};
        }
    }

    @Override
    protected void update(SceneInput in, double dt) {
        double t = in.now();
        double[] bars = in.bars();
        for (int i = 0; i < COUNT; i++) {
            double[] l = lights[i];
            l[6] += dt;
            if (l[6] > l[7]) {
                l[6] = 0;
                l[0] = random.nextDouble();
                l[1] = random.nextDouble();
                l[3] = random.nextDouble() * TAU;
            }
            double fade = Math.min(1, Math.min(l[6] / 2.5, (l[7] - l[6]) / 2.5));
            double wander = t * 0.05 * l[4] + l[3];
            l[0] += (Math.sin(wander * 1.7) * 0.006 + Math.cos(wander * 0.9) * 0.004) * dt;
            l[1] += (Math.cos(wander * 1.3) * 0.005 - 0.0025) * dt;
            if (l[1] < -0.05) l[1] = 1.05;
            if (l[0] < -0.05) l[0] = 1.05;
            if (l[0] > 1.05) l[0] = -0.05;
            int band = (int) l[2];
            double level = Math.pow(band < bars.length ? bars[band] : 0, 1.6);
            l[5] += (level - l[5]) * (1 - Math.exp(-dt / (level > l[5] ? 0.07 : 0.5)));
            double lowness = 1 - band / (double) BANDS;
            double size = (0.035 + 0.05 * lowness) * (0.6 + 0.8 * l[5]);
            double hue = ((in.hue() - 25 + 70 * (band / (double) BANDS) + t * 8) % 360 + 360) % 360;
            int key = (int) Math.round(hue / 15) % 24;
            double[] d = drawn[i];
            d[0] = (l[0] + 0.1) / 1.2;
            d[1] = (l[1] + 0.1) / 1.2;
            d[2] = size / 0.25;
            d[3] = Math.max(0, fade) * (0.12 + 0.88 * l[5]);
            d[4] = key * 15;
        }
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_LANTERNS);
        params.set(CardParams.SCENE, COUNT);
        double m = Math.min(width, height);
        Arrays.fill(count, 0);
        int total = 0;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) {
                int at = 0;
                for (int c = 0; c < count.length; c++) {
                    start[c] = at;
                    at += count[c];
                    fill[c] = 0;
                }
            }
            for (int i = 0; i < COUNT; i++) {
                double[] d = drawn[i];
                double unitX = unitOf(d[0]), unitY = unitOf(d[1]), unitS = unitOf(d[2]);
                double x = (unitX * 1.2 - 0.1) * width, y = (unitY * 1.2 - 0.1) * height, r = unitS * 0.25 * m + 1;
                if (pass == 0) {
                    int at = i * STRIDE;
                    put(at, unit(d[0]));
                    put(at + 1, unit(d[1]));
                    put(at + 2, unit(d[2]));
                    put(at + 3, unit(d[3]));
                    put(at + 4, (int) d[4]);
                }
                if (d[3] <= 0) continue;
                int cx0 = cell(x - r, width, GRID_X), cx1 = cell(x + r, width, GRID_X);
                int cy0 = cell(y - r, height, GRID_Y), cy1 = cell(y + r, height, GRID_Y);
                for (int cy = Math.max(0, cy0); cy <= Math.min(GRID_Y - 1, cy1); cy++) {
                    for (int cx = Math.max(0, cx0); cx <= Math.min(GRID_X - 1, cx1); cx++) {
                        int c = cy * GRID_X + cx;
                        if (pass == 0) {
                            if (total < MAX_ENTRIES) {
                                count[c]++;
                                total++;
                            }
                        } else if (fill[c] < count[c]) {
                            put(LIST + start[c] + fill[c], i);
                            fill[c]++;
                        }
                    }
                }
            }
        }
        for (int c = 0; c < count.length; c++) {
            put(CELLS + 2 * c, start[c]);
            put(CELLS + 2 * c + 1, count[c]);
        }
    }

    private static double unitOf(double v) {
        return unit(v) / 65535.0;
    }

    private static int cell(double v, int size, int cells) {
        return (int) Math.floor(v / size * cells);
    }
}
