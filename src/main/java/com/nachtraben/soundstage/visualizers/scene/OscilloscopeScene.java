package com.nachtraben.soundstage.visualizers.scene;


import java.util.List;

public final class OscilloscopeScene extends WaveScene {

    public static final int SPAN = 1000;

    private int trigger;
    private int peakLeft;
    private int peakRight;

    public OscilloscopeScene() {
        super(2 * SAMPLES / 2 / DATA_WIDTH);
    }

    @Override
    protected void update(SceneInput in, double dt) {
        samples(in);
        trigger = 0;
        for (int i = 1; i < 1024; i++) {
            if (left[i - 1] < 0 && left[i] >= 0) {
                trigger = i;
                break;
            }
        }
        double l = 0, r = 0;
        for (int i = trigger; i < trigger + SPAN && i < samples; i++) {
            l = Math.max(l, Math.abs(left[i]));
            r = Math.max(r, Math.abs(right[i]));
        }
        peakLeft = peak(l);
        peakRight = peak(r);
    }

    private static int peak(double value) {
        return Double.isFinite(value) ? (int) Math.min(65535, Math.ceil(Math.min(value, HEADROOM) * 1000) + 2) : 65535;
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_OSC);
        params.set(CardParams.SCENE, trigger);
        params.set(CardParams.WAVE_ENERGY, energy());
        params.set(CardParams.OSC_PEAK_LEFT, peakLeft);
        params.set(CardParams.OSC_PEAK_RIGHT, peakRight);
    }

    @Override
    public List<Decor> decor(int width, int height) {
        double x0 = width / 2.0 - width * 0.8836 / 2, top = height / 2.0 - height * 0.792 / 2 + height * 0.035;
        float size = (float) (height * 0.02);
        return List.of(
                Decor.label("CH1  L", (float) (x0 + 6), (float) top, size, 0x80 << 24 | 0x60FF8C),
                Decor.label("CH2  R", (float) (x0 + 6 + height * 0.12), (float) top, size, 0x80 << 24 | 0x6ECDFF));
    }
}
