package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;

public final class CityScene extends PixelScene {

    private static final int GROUND = 92;

    private final int[][] stars = stars(40, 40);
    private final List<double[]> buildings = new ArrayList<>();
    private final double[] tallest;
    private final int[] row = new int[LW];
    private double blink;

    public CityScene() {
        int x = 0;
        while (x < LW) {
            int w = 8 + random.nextInt(10), h = 26 + random.nextInt(46);
            buildings.add(new double[]{x, w, h, random.nextDouble() * 1000});
            x += w + 1 + random.nextInt(2);
        }
        double[] top = buildings.get(0);
        for (double[] b : buildings) if (b[2] > top[2]) top = b;
        tallest = top;
    }

    @Override
    protected void draw(SceneInput in, double dt) {
        double t = in.now();
        fill(0x030814);
        for (int y = 0; y < 80; y++) blendRect(0, y, LW, 1, 0x462878, 0.03 + 0.22 * Math.pow(y / 80.0, 2));
        for (int[] st : stars) blend(st[0], st[1], 0xdce6ff, 0.3 + 0.5 * Math.max(0, Math.sin(t + st[2] / 100.0)));
        double[] groups = grouped(in.bars(), buildings.size());
        for (int i = 0; i < buildings.size(); i++) {
            double[] b = buildings.get(i);
            int bx = (int) b[0], bw = (int) b[1], bh = (int) b[2];
            rect(bx, GROUND - bh, bw, bh, 0x0a1220);
            int rows = (bh - 4) / 3, cols = (bw - 2) / 3, lit = (int) Math.round(groups[i] * rows);
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    boolean flicker = Math.sin(b[3] + r * 7.1 + c * 3.3) > 0.82;
                    int wx = bx + 2 + c * 3, wy = GROUND - 3 - r * 3;
                    if (r < lit && !flicker) rect(wx, wy, 2, 2, r > rows * 0.8 ? 0xffdd88 : 0xffb347);
                    else blendRect(wx, wy, 2, 2, 0xffb347, 0.08);
                }
            }
        }
        if (in.onset() > 0.2) blink = 1;
        blink = Math.max(0, blink - dt * 3);
        blendRect((int) tallest[0] + (int) tallest[1] / 2, GROUND - (int) tallest[2] - 3, 1, 3, 0xff463c,
                0.25 + 0.75 * blink);
        int[] px = pixels();
        for (int y = GROUND; y < LH; y++) {
            int src = GROUND - (y - GROUND) * 2;
            System.arraycopy(px, src * LW, row, 0, LW);
            double alpha = 0.25 * (1 - (y - GROUND) / (double) (LH - GROUND));
            int shift = (int) Math.round(Math.sin(y * 0.8 + t * 3) * 1.2);
            for (int x = 0; x < LW; x++) {
                int from = x - shift;
                if (from >= 0 && from < LW) blend(x, y, row[from], alpha);
            }
        }
    }
}
