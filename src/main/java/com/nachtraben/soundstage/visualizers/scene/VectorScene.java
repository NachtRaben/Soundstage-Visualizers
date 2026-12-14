package com.nachtraben.soundstage.visualizers.scene;

import java.util.List;

public abstract class VectorScene implements CardScene {

    public static final int DATA_WIDTH = 256;

    private final int rows;
    private final byte[] bytes;
    private int dirtyFrom = Integer.MAX_VALUE;
    private int dirtyTo;
    private double last = Double.NaN;

    protected VectorScene(int rows) {
        this.rows = rows;
        this.bytes = new byte[DATA_WIDTH * rows * 4];
    }

    protected abstract void update(SceneInput in, double dt);

    @Override
    public final void step(SceneInput in) {
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        update(in, dt);
    }

    @Override
    public Base base() {
        return Base.DATA;
    }

    @Override
    public final int dataWidth() {
        return DATA_WIDTH;
    }

    @Override
    public final int dataHeight() {
        return rows;
    }

    protected final void put(int index, int value) {
        int v = Math.max(0, Math.min(65535, value));
        int at = (index >> 1) * 4 + (index & 1) * 2;
        bytes[at] = (byte) (v >> 8);
        bytes[at + 1] = (byte) v;
        int row = (index >> 1) / DATA_WIDTH;
        dirtyFrom = Math.min(dirtyFrom, row);
        dirtyTo = Math.max(dirtyTo, row + 1);
    }

    protected static int unit(double v) {
        return (int) Math.round(Math.max(0, Math.min(1, v)) * 65535);
    }

    protected static int signed(double v) {
        return (int) Math.round((Math.max(-1, Math.min(1, v)) + 1) * 32767.5);
    }

    @Override
    public void data(List<DataPatch> out) {
        if (dirtyFrom >= dirtyTo) return;
        int from = dirtyFrom, to = dirtyTo;
        byte[] rgba = new byte[(to - from) * DATA_WIDTH * 4];
        System.arraycopy(bytes, from * DATA_WIDTH * 4, rgba, 0, rgba.length);
        out.add(new DataPatch(0, from, DATA_WIDTH, to - from, rgba));
        dirtyFrom = Integer.MAX_VALUE;
        dirtyTo = 0;
    }

    protected static double[] falling(double[] state, double[] bars, double dt, double rate) {
        for (int b = 0; b < state.length && b < bars.length; b++) state[b] = Math.max(bars[b], state[b] - dt * rate);
        return state;
    }

    protected static int hsla(double hue, double sat, double light, double alpha) {
        return PixelScene.hsl(hue, sat, light) | (int) Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24;
    }
}
