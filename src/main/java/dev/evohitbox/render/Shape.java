package dev.evohitbox.render;

import java.util.ArrayList;
import java.util.List;

/** Каркас коробки со скруглёнными углами в виде ломаных из точек {x, y, z}. */
public final class Shape {
    private static final int ARC = 8;

    private Shape() {}

    private static double radius(double[] min, double[] max, int rounding) {
        double side = Math.min(max[0] - min[0], Math.min(max[1] - min[1], max[2] - min[2]));
        return side * 0.25 * Math.max(0, Math.min(100, rounding)) / 100;
    }

    /** Поверхность той же формы, что и каркас: четырёхугольники из 4 точек, лицом наружу. */
    public static List<double[][]> surface(double[] min, double[] max, int rounding) {
        double radius = radius(min, max, rounding);
        double[] center = {(min[0] + max[0]) / 2, (min[1] + max[1]) / 2, (min[2] + max[2]) / 2};
        List<double[][]> quads = new ArrayList<>();
        // 6 граней со скруглёнными углами, веером от середины.
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            for (double level : new double[]{min[axis], max[axis]}) {
                double[][] corners = new double[4][];
                for (int i = 0; i < 4; i++) {
                    double[] point = new double[3];
                    point[axis] = level;
                    point[u] = i == 1 || i == 2 ? max[u] : min[u];
                    point[v] = i >= 2 ? max[v] : min[v];
                    corners[i] = point;
                }
                List<double[]> outline = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    double[] at = corners[i];
                    if (radius == 0) {
                        outline.add(at);
                        continue;
                    }
                    double[] a = towards(at, corners[(i + 3) % 4], radius);
                    double[] b = towards(at, corners[(i + 1) % 4], radius);
                    for (int step = 0; step <= ARC; step++) {
                        double t = (double) step / ARC;
                        double[] p = new double[3];
                        for (int k = 0; k < 3; k++) {
                            p[k] = (1 - t) * (1 - t) * a[k] + 2 * t * (1 - t) * at[k] + t * t * b[k];
                        }
                        outline.add(p);
                    }
                }
                double[] middle = center.clone();
                middle[axis] = level;
                for (int i = 0; i < outline.size(); i++) {
                    double[] next = outline.get((i + 1) % outline.size());
                    quads.add(outward(center, middle, outline.get(i), next, next));
                }
            }
        }
        if (radius == 0) return quads;
        // 8 выпуклых уголков между тремя гранями.
        for (int corner = 0; corner < 8; corner++) {
            double[] at = new double[3];
            double[][] ends = new double[3][];
            for (int axis = 0; axis < 3; axis++) at[axis] = (corner & 1 << axis) != 0 ? max[axis] : min[axis];
            for (int axis = 0; axis < 3; axis++) {
                ends[axis] = shift(at, axis, (corner & 1 << axis) != 0 ? -radius : radius);
            }
            for (int i = 0; i < ARC; i++) {
                for (int j = 0; j < ARC - i; j++) {
                    double[] a = patch(at, ends, i, j);
                    double[] b = patch(at, ends, i + 1, j);
                    double[] c = patch(at, ends, i, j + 1);
                    quads.add(outward(center, a, b, c, c));
                    if (i + j < ARC - 1) {
                        double[] d = patch(at, ends, i + 1, j + 1);
                        quads.add(outward(center, b, d, c, c));
                    }
                }
            }
        }
        return quads;
    }

    private static double[] towards(double[] from, double[] to, double distance) {
        double length = Math.abs(to[0] - from[0]) + Math.abs(to[1] - from[1]) + Math.abs(to[2] - from[2]);
        double[] result = new double[3];
        for (int k = 0; k < 3; k++) result[k] = from[k] + (to[k] - from[k]) / length * distance;
        return result;
    }

    /** Точка треугольника Безье: его края совпадают с дугами каркаса. */
    private static double[] patch(double[] at, double[][] ends, int i, int j) {
        double u = (double) i / ARC;
        double v = (double) j / ARC;
        double w = 1 - u - v;
        double[] result = new double[3];
        for (int k = 0; k < 3; k++) {
            result[k] = u * u * ends[0][k] + v * v * ends[1][k] + w * w * ends[2][k]
                    + 2 * (u * v + u * w + v * w) * at[k];
        }
        return result;
    }

    private static double[][] outward(double[] center, double[] a, double[] b, double[] c, double[] d) {
        double[] p = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
        double[] q = {c[0] - a[0], c[1] - a[1], c[2] - a[2]};
        double dot = (p[1] * q[2] - p[2] * q[1]) * (a[0] + b[0] + c[0] - 3 * center[0])
                + (p[2] * q[0] - p[0] * q[2]) * (a[1] + b[1] + c[1] - 3 * center[1])
                + (p[0] * q[1] - p[1] * q[0]) * (a[2] + b[2] + c[2] - 3 * center[2]);
        return dot >= 0 ? new double[][]{a, b, c, d} : new double[][]{d, c, b, a};
    }

    /** rounding от 0 до 100, segments: на сколько частей делить прямое ребро. */
    public static List<double[][]> paths(double[] min, double[] max, int rounding, int segments) {
        double radius = radius(min, max, rounding);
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
