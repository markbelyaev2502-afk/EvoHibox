package dev.evohitbox.render;

import dev.evohitbox.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class BoxRenderer {
    /** До этого расстояния в блоках толщина равна заданной в настройках. */
    private static final double FULL_WIDTH_DISTANCE = 5;
    private BoxRenderer() {}

    public static void draw(AABB source, Highlight.Look look) {
        Config config = Config.get();
        Config.Style style = look.style();
        // Чуть больше ванильного, чтобы линии не мерцали друг в друге.
        AABB box = source.inflate(0.003);

        boolean fill = look.hovered() ? config.hoverFill : style.fill;
        if (fill) {
            int base = look.hovered() ? config.hoverColor : Colors.at(style, look.entry(), 0);
            int opacity = look.hovered() ? config.hoverFillOpacity : style.fillOpacity;
            GizmoStyle paint = GizmoStyle.fill(Colors.alpha(base, opacity / 100.0));
            for (double[][] quad : Shape.surface(
                    new double[]{box.minX, box.minY, box.minZ},
                    new double[]{box.maxX, box.maxY, box.maxZ},
                    config.rounding)) {
                Gizmos.rect(vector(quad[0]), vector(quad[1]), vector(quad[2]), vector(quad[3]), paint);
            }
        }

        // Вдали разницы не видно, а линии стоят FPS.
        var player = Minecraft.getInstance().player;
        boolean far = player != null && player.getEyePosition().distanceToSqr(box.getCenter()) > 24 * 24;
        int quality = far ? 1 : Math.max(1, Math.min(4, config.quality));
        // Одноцветной грани дробление не нужно.
        boolean flat = look.hovered()
                || (look.entry() != null && look.entry().mode != null ? look.entry().mode : style.mode) == Config.Mode.STATIC;
        int segments = flat ? 1 : 8 * quality;

        // Толщина линий задана в пикселях экрана, поэтому вдали уменьшаем её вместе с коробкой.
        double distance = player == null ? 0 : Math.sqrt(player.getEyePosition().distanceToSqr(box.getCenter()));
        float scale = (float) Math.min(1.0, FULL_WIDTH_DISTANCE / Math.max(distance, 0.001));
        float width = Math.max(1f, (float) style.width * scale);
        List<double[][]> paths = Shape.paths(
                new double[]{box.minX, box.minY, box.minZ},
                new double[]{box.maxX, box.maxY, box.maxZ},
                config.rounding, segments);
        // Каждый следующий слой чуть ближе к глазу: слои не спорят за глубину и не мерцают.
        Vec3 eye = player == null || box.contains(player.getEyePosition()) ? null : player.getEyePosition();
        int layer = 0;
        if (style.neon) {
            int layers = 2 * quality;
            double total = Math.min(0.9, 0.45 * style.glow);
            double opacity = 1 - Math.pow(1 - total, 1.0 / layers);
            for (int i = layers; i >= 1; i--) {
                pass(paths, box, look, eye, layer++, width * (1 + 2.5f * i / layers), opacity, 0);
            }
        }
        double whiten = style.neon ? 0.35 : 0;
        // Полупрозрачная кайма смягчает зубчатый край линии.
        pass(paths, box, look, eye, layer++, width + 1.5f * scale, 0.35, whiten);
        pass(paths, box, look, eye, layer, width, 1.0, whiten);
    }

    private static Vec3 vector(double[] p) {
        return new Vec3(p[0], p[1], p[2]);
    }

    private static void pass(List<double[][]> paths, AABB box, Highlight.Look look, Vec3 eye, int layer,
                             float width, double opacity, double whiten) {
        double pull = 0.0004 * (layer + 1);
        for (double[][] path : paths) {
            for (int i = 1; i < path.length; i++) {
                Vec3 from = new Vec3(path[i - 1][0], path[i - 1][1], path[i - 1][2]);
                Vec3 to = new Vec3(path[i][0], path[i][1], path[i][2]);
                int color = look.hovered()
                        ? Config.get().hoverColor
                        : Colors.at(look.style(), look.entry(), position(box, from.lerp(to, 0.5)));
                if (whiten > 0) color = Colors.mix(color, color & 0xFF000000 | 0xFFFFFF, whiten);
                if (eye != null) {
                    from = from.lerp(eye, pull);
                    to = to.lerp(eye, pull);
                }
                Gizmos.line(from, to, Colors.alpha(color, opacity), width);
            }
        }
    }

    /** Перелив идёт вокруг коробки и снизу вверх. */
    private static double position(AABB box, Vec3 point) {
        double dx = point.x - (box.minX + box.maxX) / 2;
        double dz = point.z - (box.minZ + box.maxZ) / 2;
        double around = Math.atan2(dz, dx) / (Math.PI * 2);
        return around + (point.y - box.minY) / (box.maxY - box.minY) * 0.5;
    }
}
