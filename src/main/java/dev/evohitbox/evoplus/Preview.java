package dev.evohitbox.evoplus;

import dev.evohitbox.Config;
import dev.evohitbox.render.Colors;
import ru.dargen.evoplus.api.render.RenderContext;
import ru.dargen.evoplus.api.render.WidgetRenderer;

import java.util.Arrays;
import java.util.Comparator;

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
        double[][] points = new double[8][];
        for (int i = 0; i < 8; i++) {
            // Пропорции игрока: 0.6 x 1.8 x 0.6
            double x = (i & 1) == 0 ? -0.3 : 0.3;
            double y = (i & 2) == 0 ? -0.9 : 0.9;
            double z = (i & 4) == 0 ? -0.3 : 0.3;
            double rx = x * Math.cos(angle) - z * Math.sin(angle);
            double rz = x * Math.sin(angle) + z * Math.cos(angle);
            double ry = y * Math.cos(tilt) - rz * Math.sin(tilt);
            double depth = y * Math.sin(tilt) + rz * Math.cos(tilt);
            double scale = context.getHeight() * 0.43 * (5 / (5 + depth));
            points[i] = new double[]{context.getWidth() / 2 + rx * scale, context.getHeight() / 2 - ry * scale, depth};
        }

        int[][] sorted = EDGES.clone();
        // Дальние рёбра первыми, чтобы заливка легла поверх них.
        Arrays.sort(sorted, Comparator.comparingDouble((int[] e) -> -(points[e[0]][2] + points[e[1]][2])));
        for (int i = 0; i < 6; i++) edge(context, points, sorted[i]);
        boolean fill = hovered ? config.hoverFill : style.fill;
        if (fill) {
            int base = hovered ? config.hoverColor : Colors.at(style, null, 0);
            int opacity = hovered ? config.hoverFillOpacity : style.fillOpacity;
            silhouette(context, points, Colors.alpha(base, opacity / 100.0));
        }
        for (int i = 6; i < 12; i++) edge(context, points, sorted[i]);
    }

    /** Заливает силуэт коробки горизонтальными полосками. */
    private static void silhouette(RenderContext context, double[][] points, int color) {
        for (int y = 0; y < context.getHeight(); y++) {
            double middle = y + 0.5;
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
            if (right > left) context.rect(left, y, right - left, 1, color);
        }
    }

    private void edge(RenderContext context, double[][] points, int[] e) {
        double[] a = points[e[0]];
        double[] b = points[e[1]];
        double width = style.width / 2.5;
        double step = Math.hypot(b[0] - a[0], b[1] - a[1]) / 6;
        context.push();
        context.translate(a[0], a[1]);
        context.rotate(Math.toDegrees(Math.atan2(b[1] - a[1], b[0] - a[0])));
        for (int i = 0; i < 6; i++) {
            int color = hovered
                    ? Config.get().hoverColor
                    : Colors.at(style, null, (e[0] + (e[1] - e[0]) * i / 6.0) / 8);
            if (style.neon) {
                double halo = width * 3;
                context.rect(i * step, -halo / 2, step, halo, Colors.alpha(color, 0.25 * style.glow));
                color = Colors.mix(color, color & 0xFF000000 | 0xFFFFFF, 0.35);
            }
            context.rect(i * step, -width / 2, step, width, color);
        }
        context.pop();
    }
}
