package com.nachtraben.soundstage.visualizers.scene;

public abstract class WaveScene extends VectorScene {

    public static final int SAMPLES = 2048;

    public static final double TARGET_PEAK = 0.8;
    public static final double HEADROOM = 2;
    public static final double MIN_GAIN = 1;
    public static final double MAX_GAIN = 6;
    public static final double HOLD_SECONDS = 10;
    public static final double RELEASE_SECONDS = 3;
    public static final double SMOOTH_SECONDS = 1;
    private static final double LONGEST_STEP = 2;

    protected final int samples;
    protected final float[] left;
    protected final float[] right;

    private double heldPeak;
    private double heldSince;
    private double gain = Double.NaN;
    private double lastNow = Double.NaN;

    protected WaveScene(int rows) {
        this(rows, SAMPLES);
    }

    protected WaveScene(int rows, int samples) {
        super(rows);
        this.samples = samples;
        this.left = new float[samples];
        this.right = new float[samples];
    }

    protected double extent(float l, float r) {
        return Math.max(Math.abs(l), Math.abs(r));
    }

    protected double target() {
        return TARGET_PEAK;
    }

    protected float scale(SceneInput in) {
        return in.volumeGain() > 0 ? (float) (1 / in.volumeGain()) : 1f;
    }

    // Draws what was heard, paused or stopped included, where it is silence.
    protected void samples(SceneInput in) {
        float volume = scale(in);
        float applied = (float) follow(in, volume);
        fill(in.left(), left, volume, applied);
        fill(in.right(), right, volume, applied);
        for (int i = 0; i < samples; i++) {
            put(2 * i, signed(left[i] / HEADROOM));
            put(2 * i + 1, signed(right[i] / HEADROOM));
        }
    }

    protected final int energy() {
        double e = 0;
        for (int i = Math.max(0, samples - SAMPLES); i < samples; i += 8) {
            e = Math.max(e, Math.abs(left[i]) + Math.abs(right[i]));
        }
        return (int) Math.round(Math.min(1, e * 0.5) * 1000);
    }

    private static void fill(float[] source, float[] target, float volume, float gain) {
        int from = Math.max(0, source.length - target.length);
        for (int i = 0; i < target.length; i++) target[i] = from + i < source.length ? source[from + i] * volume * gain : 0;
    }

    private double follow(SceneInput in, float volume) {
        float[] l = in.left(), r = in.right();
        double stepPeak = 0;
        for (int i = Math.max(0, l.length - samples); i < l.length; i++) stepPeak = Math.max(stepPeak, extent(l[i], r[i]));
        stepPeak *= volume;
        if (!Double.isFinite(stepPeak)) stepPeak = 0;
        double now = in.now();
        double elapsed = Double.isNaN(lastNow) ? 0 : Math.min(LONGEST_STEP, Math.max(0, now - lastNow));
        lastNow = now;
        if (stepPeak >= heldPeak) {
            heldPeak = stepPeak;
            heldSince = now;
        } else if (now - heldSince > HOLD_SECONDS) {
            heldPeak = Math.max(stepPeak, heldPeak * Math.exp(-elapsed / RELEASE_SECONDS));
        }
        double target = Math.max(MIN_GAIN, Math.min(MAX_GAIN, target() / Math.max(heldPeak, 1e-6)));
        gain = Double.isNaN(gain) ? target : gain + (target - gain) * (1 - Math.exp(-elapsed / SMOOTH_SECONDS));
        if (stepPeak > 0) gain = Math.min(gain, 1 / stepPeak);
        return gain;
    }
}
