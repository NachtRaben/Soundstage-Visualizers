package com.nachtraben.soundstage.visualizers.scene;

public record SceneInput(double[] bars, double glow, double onset, double treble, double beat, double beatAt,
                         double now, boolean playing, double bass, float[] left, float[] right, double hue,
                         double volumeGain, double[] spectrum) {

    public static final int WAVE = 6144;
    private static final double[] NO_SPECTRUM = new double[0];

    public SceneInput(double[] bars, double glow, double onset, double treble, double beat, double beatAt,
                      double now, boolean playing) {
        this(bars, glow, onset, treble, beat, beatAt, now, playing, 0, new float[WAVE], new float[WAVE], 30, 1,
                NO_SPECTRUM);
    }

    public SceneInput(double[] bars, double glow, double onset, double treble, double beat, double beatAt,
                      double now, boolean playing, double bass, float[] left, float[] right, double hue,
                      double volumeGain) {
        this(bars, glow, onset, treble, beat, beatAt, now, playing, bass, left, right, hue, volumeGain, NO_SPECTRUM);
    }
}
