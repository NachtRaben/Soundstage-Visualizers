package com.nachtraben.soundstage.visualizers.scene;


import java.util.ArrayList;
import java.util.List;

public final class RidgesScene extends VectorScene {

    public static final int ROWS = 44;
    public static final int GROUPS = 12;
    public static final int TOPS = ROWS * CardParams.MAX_BANDS;
    private static final int BANDS = CardParams.MAX_BANDS;

    private final List<double[]> rows = new ArrayList<>();
    public static final double ROW_SECONDS = 1 / 14.0;
    public static final int DEPTHS = 150;
    private final double[] live = new double[BANDS];
    private double acc;
    private double t;

    public RidgesScene() {
        super((TOPS + ROWS * GROUPS) / 2 / DATA_WIDTH + 1);
    }

    double glide() {
        return Math.min(1, acc / ROW_SECONDS);
    }

    private double[] line(int k) {
        return k == 0 ? live : rows.get(k - 1);
    }

    private void putLine(int k) {
        double[] row = line(k);
        for (int b = 0; b < BANDS; b++) put(k * BANDS + b, (int) Math.round(row[b] * 4096));
    }

    @Override
    protected void update(SceneInput in, double dt) {
        t = in.now();
        double[] bars = in.bars();
        for (int b = 0; b < BANDS; b++) live[b] = b < bars.length ? bars[b] : 0;
        acc += dt;
        if (acc >= ROW_SECONDS) {
            acc = Math.min(acc - ROW_SECONDS, ROW_SECONDS);
            rows.add(0, live.clone());
            if (rows.size() > ROWS - 1) rows.remove(rows.size() - 1);
            for (int k = 1; k <= rows.size(); k++) putLine(k);
        }
        putLine(0);
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_RIDGES);
        int lines = rows.size() + 1;
        params.set(CardParams.SCENE, lines);
        double glide = glide();
        double front = height * 0.93, back = height * 0.12;
        for (int k = 0; k < ROWS; k++) {
            double f = k == 0 ? 0 : Math.min(1, (k - 1 + glide) / (ROWS - 1));
            int stored = (int) Math.round((front - (front - back) * (1 - Math.pow(1 - f, 1.35))) * 4);
            params.set(CardParams.SCENE + 30 + k, stored);
            params.set(DEPTHS + k, (int) Math.round(f * 4096));
            if (k >= lines) continue;
            double base = stored / 4.0, amp = height * 0.15 * (1 - 0.32 * f);
            double[] row = line(k);
            for (int g = 0; g < GROUPS; g++) {
                double top = base;
                for (int b = Math.max(0, 4 * g - 2); b <= Math.min(BANDS - 1, 4 * g + 6); b++) {
                    double edge = 0.35 + 0.65 * Math.sin(Math.PI * (b + 0.5) / BANDS);
                    top = Math.min(top, base - Math.round(row[b] * 4096) / 4096.0 * amp * edge);
                }
                put(TOPS + k * GROUPS + g, (int) Math.max(0, Math.floor(top * 4)));
            }
        }
        double shift = (t * 6) % 360;
        for (int i = 0; i <= 6; i++) {
            params.colour(CardParams.SCENE + 2 + 2 * i, hsla(10 + i * 45 + shift, 0.9, 0.7, 1));
            params.colour(CardParams.SCENE + 16 + 2 * i, hsla(10 + i * 45 + shift, 0.9, 0.6, 1));
        }
    }
}
