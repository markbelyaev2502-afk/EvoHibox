package dev.evohitbox.evoplus;

import dev.evohitbox.Config;
import dev.evohitbox.render.Colors;
import dev.evohitbox.render.Shape;
import ru.dargen.evoplus.api.render.RenderContext;
import ru.dargen.evoplus.api.render.WidgetRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Вращающаяся 3D-модель хитбокса. */
final class Preview implements WidgetRenderer {
    /** Пары углов: бит 0 = X, бит 1 = Y, бит 2 = Z */
    private static final int[][] EDGES = {
            {0, 1}, {2, 3}, {4, 5}, {6, 7},
            {0, 2}, {1, 3}, {4, 6}, {5, 7},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private final Config.Style style;
    private final boolean hovered;

    Preview(Config.Style style, boolean hovered) {
        this.style = style;
        this.hovered = hovered;
    }

    @Override
    public void render(RenderContext context) {
        Config config = Config.get();
        double angle = (System.currentTimeMillis() % 8000) / 8000.0 * Math.PI * 2;
        double tilt = Math.toRadians(18);
        int quality = Math.max(1, Math.min(4, config.quality));
        // Пропорции игрока: 0.6 x 1.8 x 0.6
        double[] min = {-0.3, -0.9, -0.3};
        double[] max = {0.3, 0.9, 0.3};

        List<double[][]> segments = new ArrayList<>();
        for (double[][] path : Shape.paths(min, max, config.rounding, 6 * quality)) {
            for (int i = 1; i < path.length; i++) {
                double[] from = project(context, path[i - 1], angle, tilt);
                double[] to = project(context, path[i], angle, tilt);
                double shade = Math.atan2(path[i][2], path[i][0]) / (Math.PI * 2) + (path[i][1] + 0.9) / 3.6;
                segments.add(new double[][]{from, to, {shade}});
            }
        }
        // Дальние отрезки первыми, чтобы заливка легла поверх них.
        segments.sort(Comparator.comparingDouble((double[][] s) -> -(s[0][2] + s[1][2])));

        double[][] corners = new double[8][];
        for (int i = 0; i < 8; i++) {
            double[] corner = {(i & 1) == 0 ? min[0] : max[0], (i & 2) == 0 ? min[1] : max[1], (i & 4) == 0 ? min[2] : max[2]};
            corners[i] = project(context, corner, angle, tilt);
        }

        int half = segments.size() / 2;
        for (int i = 0; i < half; i++) segment(context, segments.get(i), quality);
        boolean fill = hovered ? config.hoverFill : style.fill;
        if (fill) {
            int base = hovered ? config.hoverColor : Colors.at(style, null, 0);
            int opacity = hovered ? config.hoverFillOpacity : style.fillOpacity;
            silhouette(context, corners, Colors.alpha(base, opacity / 100.0));
        }
        for (int i = half; i < segments.size(); i++) segment(context, segments.get(i), quality);
    }

    /** Возвращает {x на экране, y на экране, глубина}. */
    private static double[] project(RenderContext context, double[] p, double angle, double tilt) {
        double rx = p[0] * Math.cos(angle) - p[2] * Math.sin(angle);
        double rz = p[0] * Math.sin(angle) + p[2] * Math.cos(angle);
        double ry = p[1] * Math.cos(tilt) - rz * Math.sin(tilt);
        double depth = p[1] * Math.sin(tilt) + rz * Math.cos(tilt);
        double scale = context.getHeight() * 0.43 * (5 / (5 + depth));
        return new double[]{context.getWidth() / 2 + rx * scale, context.getHeight() / 2 - ry * scale, depth};
    }

    /** Заливает силуэт коробки горизонтальными полосками. */
    private static void silhouette(RenderContext context, double[][] points, int color) {
        for (double y = 0; y < context.getHeight(); y += 0.5) {
            double middle = y + 0.25;
            double left = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            for (int[] e : EDGES) {
                double[] a = points[e[0]];
                double[] b = points[e[1]];
                if (a[1] == b[1] || middle < Math.min(a[1], b[1]) || middle > Math.max(a[1], b[1])) continue;
                double x = a[0] + (b[0] - a[0]) * (middle - a[1]) / (b[1] - a[1]);
                left = Math.min(left, x);
                right = Math.max(right, x);
            }
            if (right > left) context.rect(left, y, right - left, 0.5, color);
        }
    }

    private void segment(RenderContext context, double[][] s, int quality) {
        double[] a = s[0];
        double[] b = s[1];
        double width = style.width / 2.5;
        double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
        int color = hovered ? Config.get().hoverColor : Colors.at(style, null, s[2][0]);
        context.push();
        context.translate(a[0], a[1]);
        context.rotate(Math.toDegrees(Math.atan2(b[1] - a[1], b[0] - a[0])));
        if (style.neon) {
            int layers = 2 * quality;
            double opacity = 1 - Math.pow(1 - Math.min(0.9, 0.3 * style.glow), 1.0 / layers);
            for (int layer = layers; layer >= 1; layer--) {
                double halo = width * (1 + 2.5 * layer / layers);
                context.rect(0, -halo / 2, length, halo, Colors.alpha(color, opacity));
            }
            color = Colors.mix(color, color & 0xFF000000 | 0xFFFFFF, 0.35);
        }
        context.rect(0, -(width + 0.6) / 2, length, width + 0.6, Colors.alpha(color, 0.35));
        context.rect(0, -width / 2, length, width, color);
        context.pop();
    }
}
