package com.nachtraben.soundstage.visualizers.scene;


import java.util.Arrays;
import java.util.Random;

public abstract class PixelScene implements CardScene {

    public static final int LW = 192;
    public static final int LH = 108;
    public static final float BLOOM = 0.35f;
    public static final int GAP_KEEP = 115;
    public static final double GAP_FROM = 0.8;

    protected final Random random = new Random();
    private final int[] px = new int[LW * LH];
    private double last = Double.NaN;

    protected abstract void draw(SceneInput in, double dt);

    @Override
    public final void step(SceneInput in) {
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        draw(in, dt);
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_PIXEL);
        params.set(CardParams.PIXEL_BLOOM, Math.round(BLOOM * 10000));
        params.set(CardParams.PIXEL_GAP_KEEP, GAP_KEEP);
        params.set(CardParams.PIXEL_GAP_FROM, (int) Math.round(GAP_FROM * 1000));
    }

    public final int[] pixels() {
        return px;
    }

    protected final void fill(int rgb) {
        Arrays.fill(px, rgb);
    }

    protected final void set(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < LW && y < LH) px[y * LW + x] = rgb;
    }

    protected final void blend(int x, int y, int rgb, double alpha) {
        if (x < 0 || y < 0 || x >= LW || y >= LH || alpha <= 0) return;
        double a = Math.min(1, alpha);
        int i = y * LW + x, d = px[i];
        int r = (int) (((d >> 16) & 255) * (1 - a) + ((rgb >> 16) & 255) * a);
        int g = (int) (((d >> 8) & 255) * (1 - a) + ((rgb >> 8) & 255) * a);
        int b = (int) ((d & 255) * (1 - a) + (rgb & 255) * a);
        px[i] = (r << 16) | (g << 8) | b;
    }

    protected final void add(int x, int y, int rgb, double alpha) {
        if (x < 0 || y < 0 || x >= LW || y >= LH || alpha <= 0) return;
        int i = y * LW + x, d = px[i];
        int r = Math.min(255, ((d >> 16) & 255) + (int) (((rgb >> 16) & 255) * alpha));
        int g = Math.min(255, ((d >> 8) & 255) + (int) (((rgb >> 8) & 255) * alpha));
        int b = Math.min(255, (d & 255) + (int) ((rgb & 255) * alpha));
        px[i] = (r << 16) | (g << 8) | b;
    }

    protected final void rect(int x, int y, int w, int h, int rgb) {
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) set(i, j, rgb);
    }

    protected final void blendRect(int x, int y, int w, int h, int rgb, double alpha) {
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) blend(i, j, rgb, alpha);
    }

    protected final void disc(double cx, double cy, double r, int rgb) {
        for (int y = (int) Math.floor(cy - r); y <= Math.ceil(cy + r); y++)
            for (int x = (int) Math.floor(cx - r); x <= Math.ceil(cx + r); x++)
                if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r) set(x, y, rgb);
    }

    protected final void glow(double cx, double cy, double r, int rgb, double alpha) {
        for (int y = (int) Math.floor(cy - r); y <= Math.ceil(cy + r); y++)
            for (int x = (int) Math.floor(cx - r); x <= Math.ceil(cx + r); x++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / r;
                if (d < 1) add(x, y, rgb, alpha * (1 - d) * (1 - d));
            }
    }

    protected final void triangle(double x1, double y1, double x2, double y2, double x3, double y3, int rgb, double alpha) {
        int minY = (int) Math.floor(Math.min(y1, Math.min(y2, y3))), maxY = (int) Math.ceil(Math.max(y1, Math.max(y2, y3)));
        for (int y = minY; y <= maxY; y++) {
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE, py = y + 0.5;
            double[][] edges = {{x1, y1, x2, y2}, {x2, y2, x3, y3}, {x3, y3, x1, y1}};
            for (double[] e : edges) {
                if ((py >= e[1] && py < e[3]) || (py >= e[3] && py < e[1])) {
                    double x = e[0] + (py - e[1]) / (e[3] - e[1]) * (e[2] - e[0]);
                    lo = Math.min(lo, x);
                    hi = Math.max(hi, x);
                }
            }
            for (int x = (int) Math.round(lo); x < Math.round(hi); x++) blend(x, y, rgb, alpha);
        }
    }

    protected final void sky(double now, int[][] stars, int height, double treble) {
        fill(0x020a12);
        for (int y = 0; y < height; y++) blendRect(0, y, LW, 1, 0x1e5a8c, 0.02 + 0.18 * Math.pow(y / (double) height, 2));
        for (int[] st : stars) {
            double tw = 0.3 + 0.7 * Math.max(0, Math.sin(now * 1.3 + st[2] / 100.0)) * (0.4 + treble);
            blend(st[0], st[1], 0xd2f0ff, Math.min(1, tw));
        }
    }

    protected final int[][] stars(int count, int maxY) {
        int[][] out = new int[count][];
        for (int i = 0; i < count; i++) out[i] = new int[]{random.nextInt(LW), random.nextInt(maxY), random.nextInt(628)};
        return out;
    }

    protected static double[] across(double[] bars, int n) {
        double[] out = new double[n];
        int bands = bars.length;
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1) * (bands - 1);
            int a = (int) Math.floor(f), b = Math.min(bands - 1, a + 1);
            double w = f - a;
            out[i] = bars[a] * (1 - w) + bars[b] * w;
        }
        for (int pass = 0; pass < 3; pass++) for (int i = 1; i < n - 1; i++) out[i] = (out[i - 1] + 2 * out[i] + out[i + 1]) / 4;
        return out;
    }

    protected static double[] grouped(double[] bars, int count) {
        double[] out = new double[count];
        for (int i = 0; i < count; i++) {
            int a = i * bars.length / count, b = Math.max(a + 1, (i + 1) * bars.length / count);
            double v = 0;
            for (int k = a; k < b; k++) v = Math.max(v, bars[k]);
            out[i] = v;
        }
        return out;
    }

    protected static int hsl(double hue, double sat, double light) {
        double h = ((hue % 360) + 360) % 360 / 360, s = sat, l = light;
        double q = l < 0.5 ? l * (1 + s) : l + s - l * s, p = 2 * l - q;
        int r = (int) Math.round(channel(p, q, h + 1 / 3.0) * 255), g = (int) Math.round(channel(p, q, h) * 255),
                b = (int) Math.round(channel(p, q, h - 1 / 3.0) * 255);
        return (r << 16) | (g << 8) | b;
    }

    private static double channel(double p, double q, double t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1 / 6.0) return p + (q - p) * 6 * t;
        if (t < 1 / 2.0) return q;
        if (t < 2 / 3.0) return p + (q - p) * (2 / 3.0 - t) * 6;
        return p;
    }
}
