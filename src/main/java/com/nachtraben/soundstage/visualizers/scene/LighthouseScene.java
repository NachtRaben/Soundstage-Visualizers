package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;

public final class LighthouseScene extends PixelScene {

    private static final double TAU = Math.PI * 2;
    private static final int HORIZON = 66;
    private static final int LX = 158;
    private static final int LY = 34;

    private final int[][] stars = stars(70, 56);
    private final List<double[]> glints = new ArrayList<>();
    private double scroll;
    private double angle;

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        sky(t, stars, 60, in.treble());
        disc(40, 16, 6, 0xcfe9ff);
        disc(43, 14, 5, 0x020a12);
        double swell = 1.5 + 3.5 * in.glow();
        scroll += dt * (5 + 6 * in.glow());
        boolean timed = in.beat() > 0 && in.playing();
        double period = timed ? in.beat() * 8 : 12;
        if (timed) {
            double since = ((t - in.beatAt()) % period + period) % period;
            double diff = since / period * TAU - angle % TAU;
            if (diff > Math.PI) diff -= TAU;
            if (diff < -Math.PI) diff += TAU;
            if (Math.abs(diff) < 0.8) angle += diff * (1 - Math.exp(-dt / 2.5));
        }
        angle += TAU / period * dt;
        double glow = 0;
        for (double offset : new double[]{0, Math.PI}) {
            double ang = angle + offset, side = Math.sin(ang), facing = Math.cos(ang);
            glow = Math.max(glow, Math.max(0, facing));
            double toward = Math.max(0, facing), len = 2 + 160 * Math.abs(side);
            int dir = side >= 0 ? 1 : -1;
            double spread = 4 + 22 * toward * toward, strength = 0.1 + 0.3 * (0.5 + 0.5 * facing);
            for (int k = 1; k < len; k++) {
                double w = 1 + k / len * spread, a = strength * (1 - k / len);
                blendRect((int) Math.round(LX + dir * k), (int) Math.round(LY - w / 2), 1, Math.max(1, (int) Math.round(w)),
                        0xffecaa, a);
            }
        }
        glow(LX, LY, 4 + 10 * glow * glow, 0xfff0be, 0.08 + 0.22 * glow * glow);
        double[] bars = in.bars();
        for (int x = 0; x < LW; x++) {
            int top = (int) Math.round(HORIZON + Math.sin(x * 0.11 + t * 1.2) * swell * 0.6
                    + Math.sin(x * 0.27 - t * 1.8) * swell * 0.4);
            for (int y = top; y < LH; y++) {
                boolean dither = ((x + (int) Math.floor(scroll) + y) & 1) == 0;
                set(x, y, y == top ? 0x2a9dc4 : y < top + 3 ? 0x16698c : dither ? 0x0b3a55 : 0x072b40);
            }
            double level = bars[Math.min(bars.length - 1, x * bars.length / LW)];
            if (random.nextDouble() < level * level * 0.5) glints.add(new double[]{x, top + random.nextInt(3), 1});
        }
        glints.removeIf(p -> {
            p[2] -= dt * 2.2;
            if (p[2] <= 0) return true;
            blend((int) p[0], (int) p[1], 0x6effd2, p[2]);
            return false;
        });
        triangle(140, 70, 150, 58, 168, 56, 0x0a1420, 1);
        triangle(140, 70, 168, 56, 180, 64, 0x0a1420, 1);
        triangle(140, 70, 180, 64, 186, 72, 0x0a1420, 1);
        for (int y = 0; y < 22; y++) {
            int w = 6 - y / 8;
            rect(LX - w / 2, LY + 2 + y, w, 1, (y / 4) % 2 == 1 ? 0xc8d4de : 0xb0303a);
        }
        rect(LX - 3, LY - 3, 7, 1, 0x1b2633);
        rect(LX - 2, LY - 4, 5, 1, 0x1b2633);
        blendRect(LX - 2, LY - 2, 5, 3, 0xfff0b4, 0.7 + 0.3 * glow);
    }
}
