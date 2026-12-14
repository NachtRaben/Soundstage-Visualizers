package com.nachtraben.soundstage.visualizers.scene;


public final class LedWallScene implements CardScene {

    public static final int ROWS = 20;
    private static final int BACKGROUND = 0xFF050505;
    private static final int[] ON = {0xFF46E66E, 0xFFFFAF28, 0xFFFF3C28};
    private static final int OFF_ALPHA = 20;

    private double[] caps = new double[0];
    private double[] speed = new double[0];
    private double[] hold = new double[0];
    private int[] lit = new int[0];
    private int[] peak = new int[0];
    private double last = Double.NaN;

    @Override
    public void step(SceneInput in) {
        double[] bars = in.bars();
        int bands = Math.min(CardParams.MAX_BANDS, bars.length);
        if (caps.length != bands) {
            caps = new double[bands];
            speed = new double[bands];
            hold = new double[bands];
            lit = new int[bands];
            peak = new int[bands];
        }
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        for (int b = 0; b < bands; b++) {
            if (bars[b] >= caps[b]) {
                caps[b] = bars[b];
                speed[b] = 0;
                hold[b] = 0.35;
            } else if (hold[b] > 0) {
                hold[b] -= dt;
            } else {
                speed[b] += dt * 1.8;
                caps[b] = Math.max(0, caps[b] - speed[b] * dt);
            }
            lit[b] = (int) Math.round(bars[b] * ROWS);
            peak[b] = Math.min(ROWS - 1, (int) Math.round(caps[b] * ROWS) - 1);
        }
    }

    @Override
    public void params(CardParams params, int width, int height) {
        int bands = lit.length;
        params.set(CardParams.MODE, CardParams.MODE_LED);
        params.set(CardParams.LED_BANDS, bands);
        params.set(CardParams.LED_ROWS, ROWS);
        params.colour(CardParams.LED_BG_RG, BACKGROUND);
        params.set(CardParams.LED_OFF_ALPHA, OFF_ALPHA);
        for (int tier = 0; tier < ON.length; tier++) params.colour(CardParams.LED_ON + tier * 2, ON[tier]);
        int tier1 = ROWS, tier2 = ROWS;
        for (int k = ROWS - 1; k >= 0; k--) {
            double f = k / (double) (ROWS - 1);
            if (f > 0.85) tier2 = k;
            if (f > 0.6) tier1 = k;
        }
        params.set(CardParams.LED_TIER1, tier1);
        params.set(CardParams.LED_TIER2, tier2);
        if (bands == 0) return;
        double x0 = width * 0.05, x1 = width * 0.95, y0 = height * 0.08, y1 = height * 0.76;
        double cw = (x1 - x0) / bands, rh = (y1 - y0) / ROWS;
        int sw = (int) Math.floor(cw), sh = (int) Math.floor(rh);
        params.set(CardParams.LED_SW, sw);
        params.set(CardParams.LED_SH, sh);
        params.set(CardParams.LED_RADIUS, (int) Math.round(Math.min(cw, rh) * 0.36 * 256));
        for (int b = 0; b < bands; b++) {
            params.set(CardParams.LED_LEFT + b, (int) Math.round(x0 + b * cw + (cw - sw) / 2));
            params.set(CardParams.LED_STATE + b, Math.max(0, lit[b]) | (peak[b] + 1) << 8);
        }
        for (int k = 0; k < ROWS; k++) {
            params.set(CardParams.LED_TOP + k, (int) Math.round(y1 - (k + 1) * rh + (rh - sh) / 2));
        }
    }
}
