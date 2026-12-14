package com.nachtraben.soundstage.visualizers.scene;


import java.util.List;

public interface CardScene {

    enum Base { BACKGROUND, PIXELS, DATA }

    record DataPatch(int x, int y, int width, int height, byte[] rgba) {}

    record Decor(String text, float x, float y, float size, int argb, boolean art, float radius) {

        public static Decor label(String text, float x, float y, float size, int argb) {
            return new Decor(text, x, y, size, argb, false, 0);
        }

        public static Decor tick(float x, float y, float width, int argb) {
            return new Decor("", x, y, width, argb, false, 0);
        }

        public static Decor artwork(float cx, float cy, float radius) {
            return new Decor("", cx, cy, 0, 0, true, radius);
        }
    }

    void step(SceneInput in);

    void params(CardParams params, int width, int height);

    // How many finer heights the scene reads from its input's spectrum; Soundstage measures them for it.
    default int spectrumBands() {
        return 0;
    }

    default Base base() {
        return Base.PIXELS;
    }

    default int dataWidth() {
        return 0;
    }

    default int dataHeight() {
        return 0;
    }

    default void data(List<DataPatch> out) {
    }

    default List<Decor> decor(int width, int height) {
        return List.of();
    }
}
