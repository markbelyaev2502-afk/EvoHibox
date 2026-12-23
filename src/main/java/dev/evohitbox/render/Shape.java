package dev.evohitbox.render;

import java.util.ArrayList;
import java.util.List;

/** Каркас коробки со скруглёнными углами в виде ломаных из точек {x, y, z}. */
public final class Shape {
    private static final int ARC = 8;

    private Shape() {}

    /** rounding от 0 до 100, segments: на сколько частей делить прямое ребро. */
    public static List<double[][]> paths(double[] min, double[] max, int rounding, int segments) {
        double side = Math.min(max[0] - min[0], Math.min(max[1] - min[1], max[2] - min[2]));
        double radius = side * 0.25 * Math.max(0, Math.min(100, rounding)) / 100;
        List<double[][]> paths = new ArrayList<>();
        for (int corner = 0; corner < 8; corner++) {
            double[] at = new double[3];
            double[] in = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                boolean high = (corner & 1 << axis) != 0;
                at[axis] = high ? max[axis] : min[axis];
                in[axis] = high ? -radius : radius;
            }
            for (int axis = 0; axis < 3; axis++) {
                // Прямая часть ребра: один раз, от нижнего угла.
                if ((corner & 1 << axis) == 0) {
                    double[] from = shift(at, axis, radius);
                    double[] to = shift(at, axis, max[axis] - min[axis] - radius);
                    double[][] line = new double[segments + 1][3];
                    for (int i = 0; i <= segments; i++) {
                        for (int k = 0; k < 3; k++) line[i][k] = from[k] + (to[k] - from[k]) * i / segments;
                    }
                    paths.add(line);
                }
                // Дуга между двумя рёбрами этого угла.
                if (radius > 0) {
                    int next = (axis + 1) % 3;
                    double[] a = shift(at, axis, in[axis]);
                    double[] b = shift(at, next, in[next]);
                    double[][] arc = new double[ARC + 1][3];
                    for (int i = 0; i <= ARC; i++) {
                        double t = (double) i / ARC;
                        for (int k = 0; k < 3; k++) {
                            arc[i][k] = (1 - t) * (1 - t) * a[k] + 2 * t * (1 - t) * at[k] + t * t * b[k];
                        }
                    }
                    paths.add(arc);
                }
            }
        }
        return paths;
    }

    private static double[] shift(double[] point, int axis, double by) {
        double[] result = point.clone();
        result[axis] += by;
        return result;
    }
}
