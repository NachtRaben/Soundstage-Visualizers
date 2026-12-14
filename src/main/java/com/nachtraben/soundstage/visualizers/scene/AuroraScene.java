package com.nachtraben.soundstage.visualizers.scene;

public final class AuroraScene extends PixelScene {

    private final int[][] stars = stars(80, 70);
    private final double[] level = new double[LW];
    private final int[] far = new int[LW];
    private final int[] near = new int[LW];
    private final int[][] pines = new int[14][];
    private double[] star;
    private double cool;

    public AuroraScene() {
        for (int x = 0; x < LW; x++) {
            far[x] = 62 - (int) Math.round(10 * Math.abs(Math.sin(x * 0.021 + 1)) + 6 * Math.sin(x * 0.07));
            near[x] = 76 - (int) Math.round(12 * Math.abs(Math.sin(x * 0.034 + 2.2)) + 3 * Math.sin(x * 0.19));
        }
        for (int i = 0; i < pines.length; i++) pines[i] = new int[]{i * 14 + random.nextInt(8), 8 + random.nextInt(8)};
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        fill(0x020610);
        for (int y = 0; y < 70; y++) blendRect(0, y, LW, 1, 0x14325a, 0.03 + 0.15 * Math.pow(y / 70.0, 2));
        for (int[] st : stars) blend(st[0], st[1], 0xdcebff, 0.35 + 0.4 * Math.max(0, Math.sin(t * 0.9 + st[2] / 100.0)));
        double[] lv = across(in.bars(), LW);
        double k1 = 1 - Math.exp(-dt / 0.35);
        for (int x = 0; x < LW; x++) level[x] += (lv[x] - level[x]) * k1;
        double hueBase = (140 + t * 4) % 360;
        for (int x = 0; x < LW; x++) {
            double base = 40 + Math.sin(x * 0.045 + t * 0.25) * 7 + Math.sin(x * 0.012 - t * 0.17) * 9;
            double height = 6 + 30 * level[x], shimmer = 0.75 + 0.25 * Math.sin(x * 1.3 + t * 2.2);
            for (int k = 0; k < height; k++) {
                int y = (int) Math.round(base - k);
                double f = k / height;
                if (y < 0) break;
                if (((x + y) & 1) == 1 && f > 0.5) continue;
                double a = (1 - f) * (0.25 + 0.6 * level[x]) * shimmer * (k < 2 ? 1.2 : 1);
                blend(x, y, hsl(hueBase + f * 120, 0.85, (55 + 15 * (1 - f)) / 100), a);
            }
        }
        cool -= dt;
        if (star == null && in.onset() > 0.65 && cool <= 0) {
            star = new double[]{20 + random.nextDouble() * 100, 6 + random.nextDouble() * 14, 70, 20, 1};
            cool = 7;
        }
        if (star != null) {
            star[0] += star[2] * dt;
            star[1] += star[3] * dt;
            star[4] -= dt * 1.3;
            for (int k = 0; k < 10; k++) {
                blend((int) Math.round(star[0] - star[2] * k * 0.008), (int) Math.round(star[1] - star[3] * k * 0.008),
                        0xf0faff, Math.max(0, star[4]) * (1 - k / 10.0));
            }
            if (star[4] <= 0) star = null;
        }
        for (int x = 0; x < LW; x++) {
            for (int y = far[x]; y < LH; y++) set(x, y, y < far[x] + 3 ? 0x9fb6cc : 0x1a2a3c);
            for (int y = near[x]; y < LH; y++) set(x, y, y < near[x] + 2 ? 0xdce8f2 : 0x0e1824);
        }
        for (int[] p : pines) {
            int by = near[Math.min(LW - 1, p[0])] + 4;
            for (int k = 0; k < p[1]; k++) {
                int w = Math.max(1, (int) Math.round(k / (double) p[1] * 4));
                rect(p[0] - w, by - p[1] + k, w * 2 + 1, 1, 0x0b1a14);
            }
            rect(p[0], by, 1, 2, 0x0b1a14);
        }
        rect(0, LH - 6, LW, 6, 0xc8d6e2);
    }
}
