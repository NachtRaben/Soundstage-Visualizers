package com.nachtraben.soundstage.visualizers.scene;


import java.util.List;

public final class HaloScene implements CardScene {

    private final double[] smooth = new double[CardParams.MAX_BANDS];
    private double glow;
    private double hue = 30;
    private double last = Double.NaN;

    @Override
    public void step(SceneInput in) {
        double dt = Double.isNaN(last) ? 1 / 30.0 : Math.min(0.1, Math.max(0, in.now() - last));
        last = in.now();
        VectorScene.falling(smooth, in.bars(), dt, 1.4);
        glow = in.glow();
        hue = in.hue();
    }

    @Override
    public Base base() {
        return Base.BACKGROUND;
    }

    @Override
    public void params(CardParams params, int width, int height) {
        params.set(CardParams.MODE, CardParams.MODE_HALO);
        for (int b = 0; b < smooth.length; b++) params.set(CardParams.BAR_HEIGHTS + b, (int) Math.round(smooth[b] * 4096));
        params.colour(CardParams.SCENE, VectorScene.hsla(hue, 0.9, 0.65, 0.1 + 0.4 * glow));
        params.colour(CardParams.SCENE + 2, VectorScene.hsla(hue, 0.9, 0.5, 0));
        params.colour(CardParams.SCENE + 4, VectorScene.hsla(hue + 25, 0.7, 0.66, 0.9));
        params.set(CardParams.SCENE + 6, (int) Math.round(glow * 1000));
    }

    @Override
    public List<Decor> decor(int width, int height) {
        return List.of(Decor.artwork(width / 2f, height / 2f, Math.min(width, height) * 0.2f));
    }
}
