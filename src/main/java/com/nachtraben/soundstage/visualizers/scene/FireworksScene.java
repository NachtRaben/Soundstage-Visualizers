package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;

public final class FireworksScene extends PixelScene {

    private static final double TAU = Math.PI * 2;
    private static final double FLIGHT = 0.9;
    private static final int[] COLOURS = {0xffb347, 0x3fd2ff, 0xff6fa8, 0x8cff8a, 0xfff2c0};

    private final int[][] stars = stars(40, 60);
    private final int[] skyline = new int[LW];
    private final List<double[]> rockets = new ArrayList<>();
    private final List<double[]> sparks = new ArrayList<>();
    private final List<double[]> flashes = new ArrayList<>();
    private double nextFree;
    private double planned;

    public FireworksScene() {
        for (int x = 0; x < LW; x++) {
            skyline[x] = 8 + (int) Math.round(Math.abs(Math.sin(x * 0.13)) * 6 + (Math.sin(x * 0.031) > 0.6 ? 10 : 0)
                    + ((x * 7) % 23 < 4 ? 4 : 0));
        }
    }

    private void launch(double t, double burstAt) {
        rockets.add(new double[]{20 + random.nextDouble() * (LW - 40), LH - 12, 16 + random.nextDouble() * 34, t, burstAt,
                COLOURS[random.nextInt(COLOURS.length)]});
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        blendRect(0, 0, LW, LH, 0x02040a, 1 - Math.pow(0.55, dt * 60));
        for (int[] st : stars) blend(st[0], st[1], 0xc8dcff, 0.35);
        if (in.playing()) {
            if (in.beat() > 0) {
                double step = in.beat() < 0.42 ? in.beat() * 2 : in.beat();
                double next = in.beatAt();
                if (next < t - 60) next += Math.floor((t - 60 - next) / step) * step;
                while (next < t + FLIGHT * 0.6) next += step;
                if (next > planned + step * 0.5 && next - t <= FLIGHT + 0.05) {
                    launch(t, next);
                    planned = next;
                }
            } else if (t >= nextFree) {
                double energy = Math.min(1, 0.25 + in.glow());
                launch(t, t + FLIGHT);
                nextFree = t + 3.2 - 2.4 * energy;
            }
        }
        double power = Math.min(1, 0.3 + 0.7 * Math.max(in.bass(), in.glow()));
        rockets.removeIf(r -> {
            double span = Math.max(0.2, r[4] - r[3]), p = Math.min(1, (t - r[3]) / span), ease = 1 - (1 - p) * (1 - p);
            double y = r[1] + (r[2] - r[1]) * ease;
            int rx = (int) Math.round(r[0]), ry = (int) Math.round(y);
            set(rx, ry, 0xffe6b0);
            if (p < 0.9) blendRect(rx, ry + 1, 1, 2, 0xffc878, 0.5);
            if (p >= 1) {
                burst(r[0], y, power, (int) r[5]);
                return true;
            }
            return false;
        });
        flashes.removeIf(f -> {
            f[2] -= dt * 9;
            if (f[2] <= 0) return true;
            double radius = Math.round(f[3] * (1.4 - f[2] * 0.4));
            for (int y = (int) Math.floor(f[1] - radius); y <= Math.ceil(f[1] + radius); y++) {
                for (int x = (int) Math.floor(f[0] - radius); x <= Math.ceil(f[0] + radius); x++) {
                    double dx = x + 0.5 - f[0], dy = y + 0.5 - f[1];
                    if (dx * dx + dy * dy <= radius * radius) blend(x, y, 0xfff7e0, f[2]);
                }
            }
            return false;
        });
        double drag = Math.pow(0.004, dt);
        sparks.removeIf(p -> {
            p[2] *= drag;
            p[3] = p[3] * drag + 14 * dt;
            p[0] += p[2] * dt;
            p[1] += p[3] * dt;
            p[4] -= dt * 0.55;
            if (p[4] <= 0) return true;
            double twinkle = p[4] < 0.6 ? 0.55 + 0.45 * Math.sin(t * 22 + p[6]) * (0.4 + in.treble()) : 1;
            blend((int) Math.round(p[0]), (int) Math.round(p[1]), (int) p[5], Math.max(0, Math.min(1, p[4] * 1.4 * twinkle)));
            return false;
        });
        for (int x = 0; x < LW; x++) rect(x, LH - skyline[x], 1, skyline[x], 0x050a14);
    }

    private void burst(double x, double y, double power, int colour) {
        int n = (int) Math.round(16 + 40 * power);
        for (int i = 0; i < n; i++) {
            double a = i / (double) n * TAU + random.nextDouble() * 0.2, v = (60 + random.nextDouble() * 40) * (0.4 + power);
            sparks.add(new double[]{x, y, Math.cos(a) * v, Math.sin(a) * v, 1, colour, random.nextDouble() * TAU});
        }
        flashes.add(new double[]{x, y, 1, 3 + 6 * power});
    }
}
