package dev.evohitbox.render;

import dev.evohitbox.Config;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BoxRenderer {
    private static final int SEGMENTS = 8;
    /** Пары углов: бит 0 = X, бит 1 = Y, бит 2 = Z */
    private static final int[][] EDGES = {
            {0, 1}, {2, 3}, {4, 5}, {6, 7},
            {0, 2}, {1, 3}, {4, 6}, {5, 7},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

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
            Gizmos.cuboid(source, GizmoStyle.fill(Colors.alpha(base, opacity / 100.0)));
        }

        float width = (float) style.width;
        if (style.neon) {
            pass(box, look, width * 3.5f, 0.14 * style.glow, 0);
            pass(box, look, width * 2.0f, 0.34 * style.glow, 0);
            pass(box, look, width, 1.0, 0.35);
        } else {
            pass(box, look, width, 1.0, 0);
        }
    }

    private static void pass(AABB box, Highlight.Look look, float width, double opacity, double whiten) {
        for (int[] edge : EDGES) {
            Vec3 from = corner(box, edge[0]);
            Vec3 to = corner(box, edge[1]);
            Vec3 previous = from;
            for (int i = 1; i <= SEGMENTS; i++) {
                Vec3 next = from.lerp(to, (double) i / SEGMENTS);
                int color = look.hovered()
                        ? Config.get().hoverColor
                        : Colors.at(look.style(), look.entry(), position(box, previous.lerp(next, 0.5)));
                if (whiten > 0) color = Colors.mix(color, color & 0xFF000000 | 0xFFFFFF, whiten);
                Gizmos.line(previous, next, Colors.alpha(color, opacity), width);
                previous = next;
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

    private static Vec3 corner(AABB box, int bits) {
        return new Vec3(
                (bits & 1) == 0 ? box.minX : box.maxX,
                (bits & 2) == 0 ? box.minY : box.maxY,
                (bits & 4) == 0 ? box.minZ : box.maxZ);
    }
}
