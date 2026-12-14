package com.nachtraben.soundstage.visualizers.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class DriveTraffic {

    static final double MPH = 5280 / 3600.0;
    static final double CAR_D = 25;
    static final double FAR = 450;

    static final class Vehicle {
        double at, v, x, up, passX, dv, seed;
        double[] colour;
    }

    static final class Figure {
        double at, x;
        boolean deer;
    }

    abstract static class Rules {
        double home, startMph, speedW, accelMin, accelMax, pullOut, returnAt, passSpeed, slowGone;
        double figureNear, figureFar, figureSlowNear, figureSpeed, figureGone, signal, change, changeRef;

        abstract double cruise(double t);

        abstract Vehicle slow(double carAt, Random r, double[] colour);

        abstract Vehicle oncoming(double travelled, Random r, double[] colour);

        abstract Figure figure(double carAt, Random r);

        abstract double dodgeX(Figure f);

        abstract double slowEvery(Random r);

        abstract double oncomingEvery(Random r);

        abstract double figureEvery(Random r);

        abstract double firstFigure(Random r);
    }

    static final Rules ROAD = new Rules() {
        {
            home = 18; startMph = 47; speedW = 0.55; accelMin = -7; accelMax = 4; pullOut = 120; returnAt = -35;
            passSpeed = 50 * MPH; slowGone = -150; figureNear = -40; figureFar = 230; figureSlowNear = -20;
            figureSpeed = 35 * MPH; figureGone = -60; signal = 0.7; change = 2.2; changeRef = 12;
        }

        double cruise(double t) {
            return (47.5 + 1.8 * Math.sin(t * 0.031) + 0.7 * Math.sin(t * 0.083 + 1)) * MPH;
        }

        Vehicle slow(double carAt, Random r, double[] colour) {
            Vehicle c = new Vehicle();
            c.at = carAt + 330; c.v = (38 + r.nextDouble() * 4) * MPH; c.x = 18; c.passX = 6; c.colour = colour;
            return c;
        }

        Vehicle oncoming(double travelled, Random r, double[] colour) {
            Vehicle c = new Vehicle();
            c.at = travelled + FAR + 420; c.v = (44 + r.nextDouble() * 10) * MPH; c.x = r.nextDouble() < 0.7 ? -6 : -18;
            c.colour = colour;
            return c;
        }

        Figure figure(double carAt, Random r) {
            Figure f = new Figure();
            f.at = carAt + 280; f.x = 22.5; f.deer = r.nextDouble() < 0.6;
            return f;
        }

        double dodgeX(Figure f) { return 6; }

        double slowEvery(Random r) { return 12 + r.nextDouble() * 22; }

        double oncomingEvery(Random r) { return 4 + r.nextDouble() * 9; }

        double figureEvery(Random r) { return 25 + r.nextDouble() * 25; }

        double firstFigure(Random r) { return 22 + r.nextDouble() * 12; }
    };

    static final Rules SPACE = new Rules() {
        {
            home = 0; startMph = 150; speedW = 0.8; accelMin = -40; accelMax = 30; pullOut = 260; returnAt = -60;
            passSpeed = 165 * MPH; slowGone = -200; figureNear = -50; figureFar = 380; figureSlowNear = -30;
            figureSpeed = 125 * MPH; figureGone = -80; signal = 0.15; change = 1.6; changeRef = 14;
        }

        double cruise(double t) {
            return (150 + 10 * Math.sin(t * 0.04) + 4 * Math.sin(t * 0.11 + 1)) * MPH;
        }

        Vehicle slow(double carAt, Random r, double[] colour) {
            Vehicle c = new Vehicle();
            c.at = carAt + 420; c.v = (95 + r.nextDouble() * 15) * MPH; c.up = 2; c.passX = r.nextDouble() < 0.5 ? -14 : 14;
            c.colour = colour; c.seed = r.nextDouble();
            return c;
        }

        Vehicle oncoming(double travelled, Random r, double[] colour) {
            Vehicle c = new Vehicle();
            c.at = travelled + FAR + 600; c.v = (140 + r.nextDouble() * 40) * MPH;
            c.x = (r.nextDouble() < 0.5 ? -1 : 1) * (36 + r.nextDouble() * 14); c.up = -6 + r.nextDouble() * 22;
            c.colour = colour; c.seed = r.nextDouble();
            return c;
        }

        Figure figure(double carAt, Random r) {
            Figure f = new Figure();
            f.at = carAt + 420; f.x = (r.nextDouble() < 0.5 ? -1 : 1) * (3 + r.nextDouble() * 4); f.deer = r.nextDouble() < 0.7;
            return f;
        }

        double dodgeX(Figure f) { return f.x > 0 ? -14 : 14; }

        double slowEvery(Random r) { return 8 + r.nextDouble() * 14; }

        double oncomingEvery(Random r) { return 2.5 + r.nextDouble() * 5; }

        double figureEvery(Random r) { return 14 + r.nextDouble() * 16; }

        double firstFigure(Random r) { return 12 + r.nextDouble() * 8; }
    };

    private final Rules rules;
    private final Random random;
    private final double[][] colours;

    double travelled, v, a, laneX, camX, camV, laneTarget, signalAt, blinkUntil;
    int blinkSide;
    private double[] lane;
    private double laneStart, laneT = 1;
    private double pendingTo, pendingAt = Double.NaN;
    Vehicle slow;
    final List<Vehicle> oncoming = new ArrayList<>();
    Figure figure;
    private double nextSlow = Double.NaN, nextOncoming, nextFigure;

    DriveTraffic(Rules rules, Random random, double[][] colours) {
        this.rules = rules;
        this.random = random;
        this.colours = colours;
        v = rules.startMph * MPH;
        laneX = camX = laneTarget = rules.home;
        lane = new double[]{rules.home, 0, 0, 0, 0, 0};
    }

    double[] pick() {
        return colours[random.nextInt(colours.length)];
    }

    double[] laneState(double t) {
        double u = Math.max(0, Math.min(laneT, t - laneStart));
        double[] c = lane;
        double x = c[0] + u * (c[1] + u * (c[2] + u * (c[3] + u * (c[4] + u * c[5]))));
        double vel = c[1] + u * (2 * c[2] + u * (3 * c[3] + u * (4 * c[4] + u * 5 * c[5])));
        double acc = t - laneStart >= laneT ? 0 : 2 * c[2] + u * (6 * c[3] + u * (12 * c[4] + u * 20 * c[5]));
        return new double[]{x, vel, acc};
    }

    private static double[] quintic(double x0, double v0, double a0, double x1, double T) {
        double h = x1 - x0, T2 = T * T, T3 = T2 * T;
        return new double[]{x0, v0, a0 / 2, (20 * h - 12 * v0 * T - 3 * a0 * T2) / (2 * T3),
                (-30 * h + 16 * v0 * T + 3 * a0 * T2) / (2 * T3 * T), (12 * h - 6 * v0 * T - a0 * T2) / (2 * T3 * T2)};
    }

    void step(double t, double dt) {
        if (Double.isNaN(nextSlow)) {
            nextSlow = t + 4 + random.nextDouble() * 5;
            nextOncoming = t + 2 + random.nextDouble() * 4;
            nextFigure = t + rules.firstFigure(random);
        }
        double carAt = travelled + CAR_D;
        if (slow == null && t > nextSlow) slow = rules.slow(carAt, random, pick());
        if (t > nextOncoming) {
            oncoming.add(rules.oncoming(travelled, random, pick()));
            nextOncoming = t + rules.oncomingEvery(random);
        }
        if (figure == null && t > nextFigure) figure = rules.figure(carAt, random);
        double slowGap = slow != null ? slow.at - carAt : Double.POSITIVE_INFINITY;
        double figGap = figure != null ? figure.at - carAt : Double.POSITIVE_INFINITY;
        boolean passing = slowGap > rules.returnAt && slowGap < rules.pullOut;
        boolean dodging = figGap > rules.figureNear && figGap < rules.figureFar;
        double want = passing ? slow.passX : dodging ? rules.dodgeX(figure) : rules.home;
        if (want != laneTarget) {
            laneTarget = want;
            if (!Double.isNaN(pendingAt) && Math.abs(laneState(laneStart + laneT)[0] - want) < 0.01) {
                pendingAt = Double.NaN;
                blinkUntil = t;
            } else {
                pendingTo = want;
                pendingAt = t + rules.signal;
                blinkSide = want < laneX ? -1 : 1;
                signalAt = t;
                blinkUntil = Double.POSITIVE_INFINITY;
            }
        }
        if (!Double.isNaN(pendingAt) && t >= pendingAt) {
            double[] st = laneState(t);
            double T = rules.change * Math.max(0.45, Math.sqrt(Math.abs(pendingTo - st[0]) / rules.changeRef));
            lane = quintic(st[0], st[1], st[2], pendingTo, T);
            laneStart = t;
            laneT = T;
            blinkUntil = t + T * 0.8;
            pendingAt = Double.NaN;
        }
        double vt = rules.cruise(t);
        if (figGap > rules.figureSlowNear && figGap < rules.figureFar) vt = Math.min(vt, rules.figureSpeed);
        if (passing && Math.abs(laneX - slow.passX) < 6) vt = Math.max(vt, rules.passSpeed);
        if (slow != null && slowGap > 0 && slowGap < 60 && Math.abs(laneX - slow.x) < 6) vt = Math.min(vt, slow.v);
        double w = rules.speedW;
        a += (w * w * (vt - v) - 2 * w * a) * dt;
        a = Math.max(rules.accelMin, Math.min(rules.accelMax, a));
        v += a * dt;
        travelled += v * dt;
        laneX = laneState(t)[0];
        double cw = 2.2;
        camV += (cw * cw * (laneX - camX) - 2 * cw * camV) * dt;
        camX += camV * dt;
        if (slow != null) {
            slow.at += slow.v * dt;
            if (slow.at - (travelled + CAR_D) < rules.slowGone) {
                slow = null;
                nextSlow = t + rules.slowEvery(random);
            }
        }
        for (Vehicle o : oncoming) o.at -= o.v * dt;
        oncoming.removeIf(o -> o.at - travelled <= 3);
        if (figure != null && figure.at - (travelled + CAR_D) < rules.figureGone) {
            figure = null;
            nextFigure = t + rules.figureEvery(random);
        }
    }

    boolean blinking(double t) {
        return t < blinkUntil && ((t - signalAt) * 3) % 2 < 1;
    }

    static double hash(int a, int b) {
        int h = (a * 374761393) ^ (b * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffffffffL) / 4294967296.0;
    }
}
