package com.nachtraben.soundstage.visualizers.scene;

import java.util.Arrays;

public final class CardParams {

    public static final int COLUMNS = 64;
    public static final int ROWS = 4;
    public static final int VALUES = COLUMNS * ROWS;
    public static final int BYTES = VALUES * 4;
    public static final int MAX_BANDS = 48;

    public static final int MODE = 0;
    public static final int FLAGS = 1;
    public static final int WIDTH = 2;
    public static final int HEIGHT = 3;

    public static final int BAR_LEFT = 4;
    public static final int BAR_RIGHT = 5;
    public static final int BARS_TOP = 6;
    public static final int BARS_BOTTOM = 7;
    public static final int BAR_RG = 8;
    public static final int BAR_BA = 9;
    public static final int DARKNESS = 10;
    public static final int PROGRESS_Y = 11;
    public static final int PROGRESS_H = 12;
    public static final int PROGRESS_FILLED = 13;
    public static final int BAR_HEIGHTS = 16;

    public static final int OVERLAY_TOP = 64;
    public static final int OVERLAY_MARGIN = 65;
    public static final int OVERLAY_BAR_Y = 66;
    public static final int OVERLAY_BAR_H = 67;
    public static final int OVERLAY_FILLED = 68;

    public static final int PIXEL_BLOOM = 69;
    public static final int PIXEL_GAP_KEEP = 70;
    public static final int PIXEL_GAP_FROM = 71;

    public static final int LED_BANDS = 72;
    public static final int LED_ROWS = 73;
    public static final int LED_SW = 74;
    public static final int LED_SH = 75;
    public static final int LED_RADIUS = 76;
    public static final int LED_TIER1 = 77;
    public static final int LED_TIER2 = 78;
    public static final int LED_BG_RG = 79;
    public static final int LED_BG_BA = 80;
    public static final int LED_OFF_ALPHA = 81;
    public static final int LED_ON = 82;
    public static final int LED_LEFT = 88;
    public static final int LED_TOP = 136;
    public static final int LED_STATE = 156;
    public static final int PLAIN_TOP_RG = 204;
    public static final int PLAIN_BOTTOM_RG = 206;

    public static final int MODE_CARD = 0;
    public static final int MODE_LED = 1;
    public static final int MODE_PIXEL = 2;
    public static final int MODE_HALO = 3;
    public static final int MODE_SCOPE = 4;
    public static final int MODE_OSC = 5;
    public static final int MODE_FALL = 6;
    public static final int MODE_LANTERNS = 7;
    public static final int MODE_TUNNEL = 8;
    public static final int MODE_RIDGES = 9;
    public static final int MODE_HIFI = 10;

    public static final int SCENE = 72;
    public static final int WAVE_ENERGY = 73;
    public static final int OSC_PEAK_LEFT = 74;
    public static final int OSC_PEAK_RIGHT = 75;

    public static final int FLAG_ART = 1;
    public static final int FLAG_STREAM = 2;

    private final int[] values = new int[VALUES];

    public void set(int index, int value) {
        values[index] = Math.max(0, Math.min(65535, value));
    }

    public void colour(int rgIndex, int argb) {
        set(rgIndex, ((argb >> 16) & 0xFF) << 8 | ((argb >> 8) & 0xFF));
        set(rgIndex + 1, (argb & 0xFF) << 8 | (argb >>> 24));
    }

    public int get(int index) {
        return values[index];
    }

    public void clear() {
        Arrays.fill(values, 0);
    }
}
