package com.nachtraben.soundstage.visualizers.scene;


import java.util.Arrays;
import java.util.List;

public final class ScopeScene extends WaveScene {

    public static final int GRID_X = 128;
    public static final int GRID_Y = 64;
    public static final double MIN_X = -3.3;
    public static final double MAX_X = 3.3;
    public static final double MIN_Y = -1.3;
    public static final double MAX_Y = 1.6;
    public static final int TRAIL = SceneInput.WAVE;
    public static final int FRESH = 2048;
    public static final int CELLS = 2 * TRAIL;
    public static final int LIST = CELLS + 2 * GRID_X * GRID_Y;
    public static final int MAX_ENTRIES = 40000;
    public static final double SCALE = 0.5;
    public static final double FILL = 0.9;
    private static final double PAD = 0.02;

    private final int[] count = new int[GRID_X * GRID_Y];
    private final int[] start = new int[GRID_X * GRID_Y];
    private final int[] fill = new int[GRID_X * GRID_Y];
    private final double[] xs = new double[TRAIL];
    private final double[] ys = new double[TRAIL];

    public ScopeScene() {
        super((LIST + MAX_ENTRIES) / 2 / DATA_WIDTH + 1, TRAIL);
    }

    @Override
    protected double extent(float l, float r) {
        return SCALE * Math.max(Math.abs(r - l), Math.abs(l + r));
    }

    @Override
    protected double target() {
        return FILL;
    }

    @Override
    protected void update(SceneInput in, double dt) {
        samples(in);
        for (int i = 0; i < TRAIL; i++) {
            xs[i] = (right[i] - left[i]) * SCALE;
            ys[i] = -(left[i] + right[i]) * SCALE;
        }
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
            for (int j = TRAIL - 2; j >= 0; j--) {
                double x0 = xs[j], y0 = ys[j], x1 = xs[j + 1], y1 = ys[j + 1];
                int cy0 = Math.max(0, cellY(Math.min(y0, y1) - PAD));
                int cy1 = Math.min(GRID_Y - 1, cellY(Math.max(y0, y1) + PAD));
                for (int y = cy0; y <= cy1; y++) {
                    double from = 0, to = 1;
                    if (y1 != y0) {
                        double a = (rowY(y) - PAD - y0) / (y1 - y0), b = (rowY(y + 1) + PAD - y0) / (y1 - y0);
                        from = Math.max(0, Math.min(a, b));
                        to = Math.min(1, Math.max(a, b));
                        if (from > to) continue;
                    }
                    double xa = x0 + (x1 - x0) * from, xb = x0 + (x1 - x0) * to;
                    int cx0 = Math.max(0, cellX(Math.min(xa, xb) - PAD));
                    int cx1 = Math.min(GRID_X - 1, cellX(Math.max(xa, xb) + PAD));
                    for (int x = cx0; x <= cx1; x++) {
                        int c = y * GRID_X + x;
                        if (pass == 0) {
                            if (total < MAX_ENTRIES) {
                                count[c]++;
                                total++;
                            }
                        } else if (fill[c] < count[c]) {
                            put(LIST + start[c] + fill[c], j);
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

    private static int cellX(double x) {
        return (int) Math.floor((x - MIN_X) / (MAX_X - MIN_X) * GRID_X);
    }

    private static double rowY(int row) {
        return MIN_Y + row * (MAX_Y - MIN_Y) / GRID_Y;
    }

    private static int cellY(double y) {
        return (int) Math.floor((y - MIN_Y) / (MAX_Y - MIN_Y) * GRID_Y);
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_SCOPE);
        params.set(CardParams.WAVE_ENERGY, energy());
    }

    @Override
    public List<Decor> decor(int width, int height) {
        double r = Math.min(width, height) * 0.41, cx = width / 2.0, cy = height * 0.46, lab = r * 0.8 * 0.7071;
        float size = (float) (r * 0.055);
        int argb = 0x4D << 24 | 0x82FAAA;
        return List.of(
                Decor.label("L", (float) (cx - lab - size * 0.3), (float) (cy - lab + size * 0.35), size, argb),
                Decor.label("R", (float) (cx + lab - size * 0.3), (float) (cy - lab + size * 0.35), size, argb));
    }
}
