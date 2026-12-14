package com.nachtraben.soundstage.visualizers;

import com.nachtraben.soundstage.api.CardDecor;
import com.nachtraben.soundstage.api.VectorTarget;
import com.nachtraben.soundstage.api.VectorVisualizer;
import com.nachtraben.soundstage.api.Visualizer;
import com.nachtraben.soundstage.api.VisualizerFactory;
import com.nachtraben.soundstage.api.VisualizerInput;
import com.nachtraben.soundstage.visualizers.scene.CardParams;
import com.nachtraben.soundstage.visualizers.scene.CardScene;
import com.nachtraben.soundstage.visualizers.scene.PixelScene;
import com.nachtraben.soundstage.visualizers.scene.SceneInput;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

final class SceneFactory implements VisualizerFactory {

    private static final int PLAIN_TOP = 0xFF1B2735;
    private static final int PLAIN_BOTTOM = 0xFF0B1016;

    private final String id;
    private final Supplier<? extends CardScene> make;
    private final boolean vector;

    private SceneFactory(String id, Supplier<? extends CardScene> make, boolean vector) {
        this.id = id;
        this.make = make;
        this.vector = vector;
    }

    static SceneFactory vector(String id, Supplier<? extends CardScene> make) {
        return new SceneFactory(id, make, true);
    }

    static SceneFactory pixel(String id, Supplier<? extends PixelScene> make) {
        return new SceneFactory(id, make, false);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return "gui.soundstage_visualizers.scene." + id;
    }

    @Override
    public String shader() {
        return vector ? SoundstageVisualizers.SHADER : "";
    }

    @Override
    public Visualizer create() {
        CardScene scene = make.get();
        return vector ? new Vector(scene) : new Pixel((PixelScene) scene);
    }

    static SceneInput input(VisualizerInput in) {
        return new SceneInput(in.bands(), in.level(), in.onset(), in.treble(), in.beat(), in.beatAt(), in.seconds(),
                in.playing(), in.bass(), in.left(), in.right(), in.hue(), in.volumeGain(), in.spectrum());
    }

    static List<CardDecor> decor(CardScene scene, int width, int height) {
        List<CardDecor> out = new ArrayList<>();
        for (CardScene.Decor d : scene.decor(width, height)) {
            if (d.art()) out.add(CardDecor.artwork(d.x(), d.y(), d.radius()));
            else if (d.text().isEmpty()) out.add(CardDecor.tick(d.x(), d.y(), d.size(), d.argb()));
            else out.add(CardDecor.label(d.text(), d.x(), d.y(), d.size(), d.argb()));
        }
        return out;
    }

    private record Pixel(PixelScene scene) implements Visualizer {
        @Override
        public void step(VisualizerInput in, int[] rgb) {
            scene.step(input(in));
            System.arraycopy(scene.pixels(), 0, rgb, 0, Math.min(rgb.length, scene.pixels().length));
        }

        @Override
        public int spectrumBands() {
            return scene.spectrumBands();
        }

        @Override
        public float bloom() {
            return PixelScene.BLOOM;
        }

        @Override
        public List<CardDecor> decor(int cardWidth, int cardHeight) {
            return SceneFactory.decor(scene, cardWidth, cardHeight);
        }
    }

    private static final class Vector implements VectorVisualizer {
        private final CardScene scene;
        private final CardParams params = new CardParams();
        private final List<CardScene.DataPatch> patches = new ArrayList<>();

        Vector(CardScene scene) {
            this.scene = scene;
        }

        @Override
        public int spectrumBands() {
            return scene.spectrumBands();
        }

        @Override
        public int dataWidth() {
            return scene.base() == CardScene.Base.DATA ? scene.dataWidth() : 0;
        }

        @Override
        public int dataHeight() {
            return scene.base() == CardScene.Base.DATA ? scene.dataHeight() : 0;
        }

        @Override
        public void step(VisualizerInput in, VectorTarget out) {
            scene.step(input(in));
            params.clear();
            scene.params(params, out.width(), out.height());
            params.set(CardParams.FLAGS, in.artwork() ? CardParams.FLAG_ART : 0);
            params.set(CardParams.WIDTH, out.width());
            params.set(CardParams.HEIGHT, out.height());
            params.colour(CardParams.PLAIN_TOP_RG, PLAIN_TOP);
            params.colour(CardParams.PLAIN_BOTTOM_RG, PLAIN_BOTTOM);
            for (int i = 0; i < CardParams.VALUES; i++) out.param(i, params.get(i));
            patches.clear();
            scene.data(patches);
            for (CardScene.DataPatch patch : patches) {
                out.data(patch.x(), patch.y(), patch.width(), patch.height(), patch.rgba());
            }
        }

        @Override
        public List<CardDecor> decor(int cardWidth, int cardHeight) {
            return SceneFactory.decor(scene, cardWidth, cardHeight);
        }
    }
}
