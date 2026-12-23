package dev.evohitbox;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Настройки и вайт-лист: config/evohitbox.json */
public final class Config {
    public enum Mode { STATIC, GRADIENT, RAINBOW }

    public static final class Entry {
        public String name;
        /** null: общий стиль из настроек */
        public Mode mode;
        public int color = 0xFF00E5FF;
    }

    /** Оформление одной группы игроков. */
    public static final class Style {
        public Mode mode = Mode.STATIC;
        public int color1 = 0xFF00E5FF;
        public int color2 = 0xFFB000FF;
        public int color3 = 0xFFFF2D95;
        public boolean useThirdColor = true;
        public double speed = 0.35;
        public double width = 4.0;
        public boolean neon = false;
        public double glow = 1.0;
        public boolean fill = false;
        /** Непрозрачность заливки, проценты. */
        public int fillOpacity = 25;
    }

    public boolean enabled = true;
    public boolean highlightSelf = true;
    /** 1: как раньше, 4: в четыре раза плавнее. */
    public int quality = 4;
    /** Скругление углов каркаса, проценты. */
    public int rounding = 60;
    public Style friends = new Style();
    /** Обычные игроки: выключено значит ванильный хитбокс. */
    public boolean changeOthers = false;
    public Style others = defaultOthers();
    public boolean hover = true;
    public int hoverColor = 0xFFFF3B3B;
    public boolean hoverFill = true;
    public int hoverFillOpacity = 30;
    public int hoverDistance = 16;
    public Map<String, Entry> players = new LinkedHashMap<>();

    private static Style defaultOthers() {
        Style style = new Style();
        style.color1 = 0xFFFFFFFF;
        style.width = 2.5;
        return style;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("evohitbox.json");
    }

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Config load() {
        Path path = file();
        if (!Files.exists(path)) return new Config();
        try {
            JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            Config config = GSON.fromJson(json, Config.class);
            // Настройки версии 1.0 лежали в корне файла: переносим их в стиль вайт-листа.
            if (!json.has("friends")) {
                config.friends = GSON.fromJson(json, Style.class);
                if (json.has("highlightAll") && json.get("highlightAll").getAsBoolean()) {
                    config.changeOthers = true;
                    config.others = GSON.fromJson(json, Style.class);
                }
            }
            if (config.players == null) config.players = new LinkedHashMap<>();
            if (config.friends == null) config.friends = new Style();
            if (config.others == null) config.others = defaultOthers();
            if (config.friends.mode == null) config.friends.mode = Mode.STATIC;
            if (config.others.mode == null) config.others.mode = Mode.STATIC;
            return config;
        } catch (IOException | RuntimeException error) {
            EvoHitbox.LOGGER.warn("Не удалось прочитать {}, сохраняю копию .broken", path, error);
            try {
                Files.copy(path, path.resolveSibling("evohitbox.json.broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copyError) {
                EvoHitbox.LOGGER.warn("Копия не создана", copyError);
            }
            return new Config();
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(get()));
        } catch (IOException error) {
            EvoHitbox.LOGGER.warn("Не удалось сохранить настройки", error);
        }
    }

    public static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{1,16}");
    }

    public Entry find(String name) {
        return players.get(name.toLowerCase(Locale.ROOT));
    }

    public boolean add(String name) {
        if (!validName(name) || find(name) != null) return false;
        Entry entry = new Entry();
        entry.name = name;
        players.put(name.toLowerCase(Locale.ROOT), entry);
        save();
        return true;
    }

    public boolean remove(String name) {
        boolean removed = players.remove(name.toLowerCase(Locale.ROOT)) != null;
        if (removed) save();
        return removed;
    }
}
