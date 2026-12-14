package com.nachtraben.soundstage.visualizers.scene;


public final class HiFiScene implements CardScene {

    public static final int SEGMENTS = 16;
    private static final int BANDS = CardParams.MAX_BANDS;

    private final double[] caps = new double[BANDS];
    private final double[] speed = new double[BANDS];
    private final double[] hold = new double[BANDS];
    private final int[] lit = new int[BANDS];
    private double hue = 30;
    private double last = Double.NaN;

    @Override
    public void step(SceneInput in) {
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        hue = in.hue();
        double[] bars = in.bars();
        for (int b = 0; b < BANDS; b++) {
            double h = b < bars.length ? bars[b] : 0;
            if (h >= caps[b]) {
                caps[b] = h;
                speed[b] = 0;
                hold[b] = 0.35;
            } else if (hold[b] > 0) {
                hold[b] -= dt;
            } else {
                speed[b] += dt * 1.8;
                caps[b] = Math.max(0, caps[b] - speed[b] * dt);
            }
            lit[b] = (int) Math.round(h * SEGMENTS);
        }
    }

    @Override
    public Base base() {
        return Base.DATA;
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_HIFI);
        for (int b = 0; b < BANDS; b++) {
            params.set(CardParams.BAR_HEIGHTS + b, lit[b]);
            params.set(CardParams.SCENE + 4 + b, (int) Math.round(caps[b] * 4096));
        }
        params.colour(CardParams.SCENE, VectorScene.hsla(hue + 40, 0.9, 0.7, 1));
    }
}
