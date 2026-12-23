package dev.evohitbox.evoplus;

import dev.evohitbox.Config;
import dev.evohitbox.EvoHitbox;
import org.lwjgl.glfw.GLFW;
import ru.dargen.evoplus.api.addon.Addon;
import ru.dargen.evoplus.api.addon.EvoPlusAddon;
import ru.dargen.evoplus.api.setting.AddonSettings;
import ru.dargen.evoplus.api.setting.SettingCategory;
import ru.dargen.evoplus.api.setting.SettingSection;
import ru.dargen.evoplus.api.setting.type.KeyBind;

public final class HitboxAddon implements EvoPlusAddon {

    @Override
    public void onInitialize(Addon addon) {
        AddonSettings settings = addon.getSettings();
        Config config = Config.get();
        PlayerListWindow list = new PlayerListWindow(addon.getUi());
        EvoHitbox.openMenu = list::open;

        SettingCategory general = settings.category("general", "Подсветка");
        general.custom("preview", "Предпросмотр", ui -> ui.canvas(120, 90, new Preview())).pinnable(true);
        general.toggle("enabled", "Подсветка включена", true)
                .description("Видна при включённых хитбоксах (F3+B)")
                .bind(() -> config.enabled, v -> config.enabled = v);
        general.toggle("self", "Подсвечивать меня", true)
                .description("Свой хитбокс виден от третьего лица (F5)")
                .bind(() -> config.highlightSelf, v -> config.highlightSelf = v);
        general.toggle("all", "Подсвечивать всех игроков", false)
                .description("Выключено: только вы и вайт-лист")
                .bind(() -> config.highlightAll, v -> config.highlightAll = v);
        general.button("players", "Вайт-лист игроков", "Открыть", list::open);
        general.key("look", "Добавить/убрать игрока под прицелом", KeyBind.keyboard(GLFW.GLFW_KEY_H))
                .onPress(list::toggleLookedAt);

        SettingSection color = general.section("color", "Цвет");
        color.enumSelect("mode", "Режим", Config.Mode.STATIC)
                .names(mode -> switch (mode) {
                    case STATIC -> "Один цвет";
                    case GRADIENT -> "Градиент";
                    case RAINBOW -> "Радуга";
                })
                .bind(() -> config.mode, v -> config.mode = v);
        color.color("color1", "Цвет 1", 0xFF00E5FF).alpha(true).bind(() -> config.color1, v -> config.color1 = v);
        color.color("color2", "Цвет 2 (градиент)", 0xFFB000FF).alpha(true).bind(() -> config.color2, v -> config.color2 = v);
        color.toggle("third", "Третий цвет в градиенте", true).bind(() -> config.useThirdColor, v -> config.useThirdColor = v);
        color.color("color3", "Цвет 3 (градиент)", 0xFFFF2D95).alpha(true).bind(() -> config.color3, v -> config.color3 = v);
        color.decimalSlider("speed", "Скорость перелива", 0.35, 0, 2, 0.05, 2).bind(() -> config.speed, v -> config.speed = v);

        SettingSection frame = general.section("frame", "Каркас");
        frame.decimalSlider("width", "Толщина граней", 4, 1, 12, 0.5, 1).bind(() -> config.width, v -> config.width = v);
        frame.toggle("neon", "Неон", false).bind(() -> config.neon, v -> config.neon = v);
        frame.decimalSlider("glow", "Сила свечения", 1, 0.2, 2, 0.1, 1).bind(() -> config.glow, v -> config.glow = v);

        settings.onSave(Config::save);
    }
}
