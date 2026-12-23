package dev.evohitbox.evoplus;

import dev.evohitbox.Config;
import dev.evohitbox.render.Colors;
import ru.dargen.evoplus.api.render.RenderContext;
import ru.dargen.evoplus.api.render.WidgetRenderer;

/** Плоская модель каркаса: показывает цвет, толщину и неон прямо в меню. */
final class Preview implements WidgetRenderer {
    private static final double[][] POINTS = {
            {35, 22}, {70, 22}, {70, 84}, {35, 84},
            {52, 8}, {87, 8}, {87, 70}, {52, 70}
    };
    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0},
            {4, 5}, {5, 6}, {6, 7}, {7, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    @Override
    public void render(RenderContext context) {
        Config config = Config.get();
        double width = config.width / 2.5;
        for (int e = 0; e < EDGES.length; e++) {
            double[] a = POINTS[EDGES[e][0]];
            double[] b = POINTS[EDGES[e][1]];
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            context.push();
            context.translate(a[0], a[1]);
            context.rotate(Math.toDegrees(Math.atan2(dy, dx)));
            double step = Math.hypot(dx, dy) / 8;
            for (int i = 0; i < 8; i++) {
                int color = Colors.at(config, null, (e + i / 8.0) / EDGES.length);
                if (config.neon) {
                    double halo = width * 3;
                    context.rect(i * step, -halo / 2, step, halo, Colors.alpha(color, 0.25 * config.glow));
                    color = Colors.mix(color, color & 0xFF000000 | 0xFFFFFF, 0.35);
                }
                context.rect(i * step, -width / 2, step, width, color);
            }
            context.pop();
        }
    }
}
