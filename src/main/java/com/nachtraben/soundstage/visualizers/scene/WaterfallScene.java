package com.nachtraben.soundstage.visualizers.scene;


import com.nachtraben.soundstage.api.VisualizerInput;

import java.util.ArrayList;
import java.util.List;

public final class WaterfallScene implements CardScene {

    public static final int HISTORY = 576;
    public static final int ROWS = 240;
    public static final double COLUMNS_PER_SECOND = 30;
    private static final int[] LABELS = {50, 100, 300, 1000, 3000, 10000};

    private final byte[] column = new byte[ROWS * 4];
    private final List<DataPatch> pending = new ArrayList<>();
    private double owed;
    private int head = HISTORY - 1;
    private double last = Double.NaN;

    @Override
    public int spectrumBands() {
        return ROWS;
    }

    // Each column is the host's spectrum as heard, silence included, so the history keeps moving through a pause.
    @Override
    public void step(SceneInput in) {
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        double[] heights = in.spectrum();
        for (int row = 0; row < ROWS; row++) {
            double h = heights.length == 0 ? 0 : heights[(int) ((long) row * heights.length / ROWS)];
            column[row * 4] = (byte) Math.round(Math.max(0, Math.min(1, h)) * 255);
            column[row * 4 + 3] = (byte) 255;
        }
        owed += dt * COLUMNS_PER_SECOND;
        int n = Math.min(HISTORY, (int) Math.floor(owed));
        owed -= n;
        while (n > 0) {
            int from = (head + 1) % HISTORY;
            int run = Math.min(n, HISTORY - from);
            byte[] rgba = new byte[run * ROWS * 4];
            for (int row = 0; row < ROWS; row++) {
                for (int k = 0; k < run; k++) System.arraycopy(column, row * 4, rgba, (row * run + k) * 4, 4);
            }
            pending.add(new DataPatch(from, 0, run, ROWS, rgba));
            head = (from + run - 1) % HISTORY;
            n -= run;
        }
    }

    @Override
    public Base base() {
        return Base.DATA;
    }

    @Override
    public int dataWidth() {
        return HISTORY;
    }

    @Override
    public int dataHeight() {
        return ROWS;
    }

    @Override
    public void data(List<DataPatch> out) {
        out.addAll(pending);
        pending.clear();
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_FALL);
        params.set(CardParams.SCENE, head);
    }

    @Override
    public List<Decor> decor(int width, int height) {
        double u = height / 720.0;
        List<Decor> out = new ArrayList<>();
        double span = Math.log(VisualizerInput.HIGH_HZ / VisualizerInput.LOW_HZ);
        for (int f : LABELS) {
            float y = (float) (height - Math.log(f / VisualizerInput.LOW_HZ) / span * height);
            out.add(Decor.tick(0, y, (float) (8 * u), 0x8CFFFFFF));
            out.add(Decor.label(f >= 1000 ? f / 1000 + "k" : String.valueOf(f), (float) (12 * u), (float) (y + 4 * u),
                    (float) (11 * u), 0x8CFFFFFF));
        }
        return out;
    }
}
