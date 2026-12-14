package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;

public final class RainScene extends PixelScene {

    private static final int[] HUES = {35, 30, 200, 330, 50};

    private final double[][] lights = new double[34][];
    private final List<double[]> beads = new ArrayList<>();
    private final List<double[]> runs = new ArrayList<>();
    private final double[][] streaks = new double[60][];
    private double flash;
    private double cool;

    public RainScene() {
        for (int i = 0; i < lights.length; i++) {
            lights[i] = new double[]{6 + random.nextDouble() * (LW - 12), 34 + random.nextDouble() * 56,
                    Math.floor(i / 34.0 * 48), HUES[i % HUES.length], 0};
        }
        for (int i = 0; i < 120; i++) beads.add(new double[]{random.nextDouble() * LW, random.nextDouble() * LH});
        for (int i = 0; i < streaks.length; i++) {
            streaks[i] = new double[]{random.nextDouble() * LW, random.nextDouble() * LH, 80 + random.nextDouble() * 60};
        }
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double[] bars = in.bars();
        fill(0x04060b);
        for (int y = 0; y < LH; y++) blendRect(0, y, LW, 1, 0x283250, 0.05 + 0.18 * (y / (double) LH));
        for (double[] l : lights) {
            int band = (int) l[2];
            l[4] += ((band < bars.length ? bars[band] : 0) - l[4]) * (1 - Math.exp(-dt / 0.25));
            int r = 3 + (int) Math.round(3 * l[4]);
            double a = 0.15 + 0.5 * l[4];
            int inner = hsl(l[3], 0.9, 0.65), outer = hsl(l[3], 0.9, 0.5);
            for (int y = (int) Math.floor(l[1] - r); y < Math.ceil(l[1] + r); y++) {
                for (int x = (int) Math.floor(l[0] - r); x < Math.ceil(l[0] + r); x++) {
                    double d = Math.hypot(x + 0.5 - l[0], y + 0.5 - l[1]) / r;
                    if (d < 1) blend(x, y, mix(inner, outer, d), a * (1 - d));
                }
            }
        }
        for (double[] st : streaks) {
            st[1] += st[2] * dt;
            st[0] -= st[2] * 0.15 * dt;
            if (st[1] > LH) {
                st[1] = -4;
                st[0] = random.nextDouble() * (LW + 20);
            }
            blendRect((int) Math.round(st[0]), (int) Math.round(st[1]), 1, 3, 0xaabedc, 0.18);
        }
        cool -= dt;
        if (in.onset() > 0.8 && cool <= 0) {
            flash = 1;
            cool = 9;
        }
        if (flash > 0) {
            blendRect(0, 0, LW, LH, 0xc8d7ff, 0.22 * flash);
            flash = Math.max(0, flash - dt * 3);
        }
        for (double[] b : beads) {
            int x = (int) Math.round(b[0]), y = (int) Math.round(b[1]);
            blend(x, y, 0x96b4d7, 0.45);
            blend(x, y - 1, 0xebf5ff, 0.6);
        }
        double busy = 0.2 + 0.8 * Math.max(in.treble(), in.glow());
        if (random.nextDouble() < busy * dt * 1.6 && runs.size() < 10) {
            runs.add(new double[]{Math.round(4 + random.nextDouble() * (LW - 8)), random.nextDouble() * 40,
                    random.nextDouble() * 1.5, 0});
        }
        runs.removeIf(r -> {
            if (r[3] > 0) {
                int before = (int) Math.floor(r[1]);
                r[1] += 55 * dt;
                r[3] -= dt;
                if ((int) Math.floor(r[1]) != before && random.nextDouble() < 0.35 && beads.size() < 260) {
                    beads.add(new double[]{r[0], before});
                }
            } else {
                r[2] -= dt * (0.5 + busy);
                if (r[2] <= 0) {
                    r[3] = 0.08 + random.nextDouble() * 0.25;
                    r[2] = 0.4 + random.nextDouble() * 1.6;
                }
            }
            int x = (int) r[0], y = (int) Math.round(r[1]);
            blendRect(x - 1, y, 3, 2, 0x7896be, 0.7);
            blend(x, y + 2, 0x7896be, 0.7);
            blend(x - 1, y, 0xf0faff, 0.95);
            return r[1] >= LH;
        });
        if (beads.size() > 220) beads.subList(0, beads.size() - 220).clear();
        rect(0, 0, LW, 3, 0x0b0d12);
        rect(0, LH - 4, LW, 4, 0x0b0d12);
        rect(0, 0, 3, LH, 0x0b0d12);
        rect(LW - 3, 0, 3, LH, 0x0b0d12);
        rect(LW / 2 - 1, 0, 3, LH, 0x0b0d12);
        rect(0, 50, LW, 2, 0x0b0d12);
    }

    private static int mix(int a, int b, double f) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }
}
