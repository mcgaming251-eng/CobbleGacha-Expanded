package com.cobbleserverutils.compat;

import java.util.Arrays;

/**
 * The outline of a model in space: the furthest point found in each of a couple of hundred directions. That is enough to
 * know how wide and tall the model looks from any side without keeping or revisiting its vertices.
 */
public final class ModelHull {
    private static final int SIDES = 192;
    private static final double[][] DIRECTIONS = new double[SIDES][];
    static {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < SIDES; i++) {
            double y = 1 - 2 * (i + .5) / SIDES, r = Math.sqrt(1 - y * y);
            DIRECTIONS[i] = new double[] {Math.cos(golden * i) * r, y, Math.sin(golden * i) * r};
        }
    }

    private final double[] reach = new double[SIDES], points = new double[SIDES * 3];
    private boolean empty = true;

    public ModelHull() { Arrays.fill(reach, Double.NEGATIVE_INFINITY); }

    public boolean empty() { return empty; }

    public void add(double x, double y, double z) {
        if (!Double.isFinite(x + y + z)) return;
        empty = false;
        for (int i = 0; i < SIDES; i++) {
            double[] d = DIRECTIONS[i];
            double along = d[0] * x + d[1] * y + d[2] * z;
            if (along <= reach[i]) continue;
            reach[i] = along;
            points[i * 3] = x;
            points[i * 3 + 1] = y;
            points[i * 3 + 2] = z;
        }
    }

    public void add(ModelHull other) {
        if (!other.empty) for (int i = 0; i < SIDES; i++) add(other.points[i * 3], other.points[i * 3 + 1], other.points[i * 3 + 2]);
    }

    public ModelHull copy() {
        var copy = new ModelHull();
        copy.add(this);
        return copy;
    }

    /** Left, top, right and bottom as seen after turning by yaw and then tipping by pitch, in degrees. */
    public double[] view(double yaw, double pitch) {
        double cy = Math.cos(Math.toRadians(yaw)), sy = Math.sin(Math.toRadians(yaw));
        double cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
        double left = Double.POSITIVE_INFINITY, top = left, right = Double.NEGATIVE_INFINITY, bottom = right;
        for (int i = 0; i < points.length; i += 3) {
            double x = points[i] * cy + points[i + 2] * sy;
            double y = points[i + 1] * cp - (points[i + 2] * cy - points[i] * sy) * sp;
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return new double[] {left, top, right, bottom};
    }
}
