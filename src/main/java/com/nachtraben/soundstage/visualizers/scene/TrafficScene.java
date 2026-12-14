package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

abstract class TrafficScene extends PixelScene {

    static final double F = 100;
    static final double Q = 22.3;
    static final double CX = LW / 2.0;

    protected final DriveTraffic traffic;
    protected final int horizon;
    protected double bend;
    private final List<Item> items = new ArrayList<>();

    private record Item(double depth, Runnable draw) {
    }

    TrafficScene(DriveTraffic.Rules rules, double[][] colours, int horizon) {
        this.traffic = new DriveTraffic(rules, random, colours);
        this.horizon = horizon;
    }

    protected final double bendAt(double p) {
        double f = 1 - Math.min(1, Math.max(0, p));
        return bend * f * f;
    }

    protected final double[] proj(double x, double d, double up) {
        double p = Q / d - 0.04, sc = F / d;
        return new double[]{CX + (x - traffic.camX) * sc + bendAt(p), horizon + p * (LH - horizon) - up * sc, sc, p};
    }

    protected final void later(double depth, Runnable draw) {
        items.add(new Item(depth, draw));
    }

    protected final void drawItems() {
        items.sort(Comparator.comparingDouble(Item::depth).reversed());
        for (Item item : items) item.draw.run();
        items.clear();
    }

    protected final double headLight(double x, double d, double reach) {
        double ahead = d - DriveTraffic.CAR_D;
        if (ahead <= 1 || ahead >= reach) return 0;
        double half = 4 + ahead * 0.11, dx = Math.abs(x - traffic.laneX);
        return dx < half ? (1 - ahead / reach) * (1 - (dx / half) * (dx / half)) : 0;
    }

    protected static int pack(double r, double g, double b) {
        return (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    protected static int pack(double[] c) {
        return pack(c[0], c[1], c[2]);
    }

    protected static int scale(double[] c, double k) {
        return pack(c[0] * k, c[1] * k, c[2] * k);
    }

    private static int clamp(double v) {
        return (int) Math.max(0, Math.min(255, v));
    }

    protected final void box(double x, double y, double w, double h, int rgb) {
        rect((int) Math.round(x), (int) Math.round(y), Math.max(1, (int) Math.round(w)), Math.max(1, (int) Math.round(h)), rgb);
    }

    protected final void glowDot(double x, double y, double r, int rgb, double alpha) {
        if (r > 0 && alpha > 0) glow(x, y, r, rgb, alpha);
    }

    protected final void span(double cx, double top, double bottom, double halfW, int rgb) {
        int y0 = (int) Math.round(top), y1 = (int) Math.round(bottom);
        for (int y = y0; y < y1; y++) {
            double w = halfW * (y - top + 1) / (bottom - top);
            rect((int) Math.round(cx - w), y, Math.max(1, (int) Math.round(w * 2)), 1, rgb);
        }
    }

    protected final void ellipse(double x, double y, double rx, double ry, int rgb) {
        for (int yy = (int) Math.floor(-ry); yy <= Math.ceil(ry); yy++) {
            double q = (yy + 0.5) / ry, w = rx * Math.sqrt(Math.max(0, 1 - q * q));
            if (w >= 0.5) rect((int) Math.round(x - w), (int) Math.round(y + yy), (int) Math.round(w * 2), 1, rgb);
        }
    }

    protected final void line(double x0, double y0, double x1, double y1, int rgb, double alpha) {
        double dx = x1 - x0, dy = y1 - y0;
        int n = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
        if (n == 0) {
            blend((int) Math.round(x0), (int) Math.round(y0), rgb, alpha);
            return;
        }
        for (int i = 0; i <= n; i++) blend((int) Math.round(x0 + dx * i / n), (int) Math.round(y0 + dy * i / n), rgb, alpha);
    }
}
