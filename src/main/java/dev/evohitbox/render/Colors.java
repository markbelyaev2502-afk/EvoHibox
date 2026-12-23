package dev.evohitbox.render;

import dev.evohitbox.Config;

public final class Colors {
    private Colors() {}

    /** Цвет точки каркаса. t задаёт место на переливе, берётся по модулю 1. */
    public static int at(Config.Style config, Config.Entry entry, double t) {
        Config.Mode mode = entry != null && entry.mode != null ? entry.mode : config.mode;
        double time = System.currentTimeMillis() / 1000.0 * config.speed;
        double phase = t - time;
        phase -= Math.floor(phase);
        return switch (mode) {
            case STATIC -> entry != null && entry.mode != null ? entry.color : config.color1;
            case RAINBOW -> hue(phase);
            case GRADIENT -> {
                int[] stops = config.useThirdColor
                        ? new int[]{config.color1, config.color2, config.color3}
                        : new int[]{config.color1, config.color2};
                double position = phase * stops.length;
                int index = (int) position % stops.length;
                yield mix(stops[index], stops[(index + 1) % stops.length], position - Math.floor(position));
            }
        };
    }

    public static int mix(int a, int b, double k) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 0xFF;
            int to = b >>> shift & 0xFF;
            result |= (int) Math.round(from + (to - from) * k) << shift;
        }
        return result;
    }

    public static int alpha(int argb, double factor) {
        int alpha = (int) Math.max(0, Math.min(255, (argb >>> 24) * factor));
        return argb & 0xFFFFFF | alpha << 24;
    }

    private static int hue(double h) {
        return 0xFF000000 | channel(h + 1.0 / 3) << 16 | channel(h) << 8 | channel(h - 1.0 / 3);
    }

    private static int channel(double h) {
        h -= Math.floor(h);
        double v = Math.max(0, Math.min(1, Math.abs(h * 6 - 3) - 1));
        return (int) Math.round(v * 255);
    }
}
