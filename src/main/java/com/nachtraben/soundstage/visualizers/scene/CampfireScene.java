package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;

public final class CampfireScene extends PixelScene {

    private static final int GROUND = 84;
    private static final int CX = 96;

    private final int[][] stars = stars(70, 55);
    private final double[] cols = new double[11];
    private final int[][] trees = new int[6][];
    private final List<double[]> sparks = new ArrayList<>();
    private final List<double[]> smoke = new ArrayList<>();

    public CampfireScene() {
        int[] xs = {6, 18, 30, 160, 172, 184};
        for (int i = 0; i < xs.length; i++) trees[i] = new int[]{xs[i], 30 + (i * 13) % 18};
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        sky(t, stars, 70, in.treble());
        disc(150, 14, 5, 0xcfe9ff);
        disc(152, 12, 4, 0x020a12);
        for (int[] tr : trees) {
            for (int k = 0; k < tr[1]; k++) {
                int w = Math.max(1, (int) Math.round(k / (double) tr[1] * 7));
                rect(tr[0] - w, GROUND - tr[1] + k, w * 2 + 1, 1, 0x06120e);
            }
        }
        rect(0, GROUND, LW, LH - GROUND, 0x0a0f0c);
        double warm = 0.35 + 0.65 * in.glow();
        double reach = 40 + 26 * warm;
        for (int y = 30; y < LH; y++) {
            for (int x = 0; x < LW; x++) {
                double d = Math.sqrt((x - CX) * (x - CX) + (y - GROUND) * (y - GROUND));
                if (d < reach) blend(x, y, 0xff9a3c, 0.35 * warm * (1 - d / reach));
            }
        }
        triangle(30, GROUND, 46, GROUND - 18, 62, GROUND, 0x1b2a24, 1);
        triangle(46, GROUND - 18, 62, GROUND, 54, GROUND, 0xffaa5a, 0.15 * warm);
        rect(CX - 9, GROUND - 2, 18, 2, 0x3a2414);
        rect(CX - 6, GROUND - 3, 12, 1, 0x3a2414);
        double k1 = 1 - Math.exp(-dt / 0.08);
        for (int c = 0; c < cols.length; c++) {
            double centre = 1 - Math.abs(c - 5) / 6.0;
            double target = (4 + 16 * centre) * (0.55 + 0.6 * in.glow())
                    * (0.8 + 0.4 * Math.sin(t * 9 + c * 2.1) * Math.sin(t * 5.3 + c));
            cols[c] += (target - cols[c]) * k1;
            int h = Math.max(1, (int) Math.round(cols[c]));
            for (int k = 0; k < h; k++) {
                double f = k / (double) h;
                set(CX - 5 + c, GROUND - 3 - k, f < 0.25 ? 0xfff1b0 : f < 0.55 ? 0xffb347 : f < 0.8 ? 0xff6a2a : 0xb8321e);
            }
        }
        double rate = (0.6 + 4 * in.treble()) * dt * 8;
        for (int i = 0; i < rate; i++) {
            if (random.nextDouble() < rate - i) {
                sparks.add(new double[]{CX + (random.nextDouble() - 0.5) * 8, GROUND - 10, -(14 + random.nextDouble() * 18),
                        random.nextDouble() * Math.PI * 2, 1});
            }
        }
        if (random.nextDouble() < dt * 3) smoke.add(new double[]{CX + (random.nextDouble() - 0.5) * 4, GROUND - 20, 1});
        smoke.removeIf(p -> {
            p[1] -= dt * 6;
            p[0] += Math.sin(p[1] * 0.15 + t) * dt * 4;
            p[2] -= dt * 0.25;
            if (p[2] <= 0) return true;
            blendRect((int) Math.round(p[0]), (int) Math.round(p[1]), 2, 1, 0x96a0aa, 0.12 * p[2]);
            return false;
        });
        sparks.removeIf(p -> {
            p[1] += p[2] * dt;
            p[0] += Math.sin(t * 3 + p[3]) * dt * 6;
            p[4] -= dt * 0.7;
            if (p[4] <= 0) return true;
            int green = (int) (180 + 60 * p[4]);
            blend((int) Math.round(p[0]), (int) Math.round(p[1]), 0xff0078 | (green << 8), p[4]);
            return false;
        });
    }
}
