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

        SettingCategory main = settings.category("main", "Главное");
        main.toggle("enabled", "Включить аддон", true)
                .description("Всё видно только при включённых хитбоксах (F3+B)")
                .bind(() -> config.enabled, v -> config.enabled = v);
        main.button("players", "Вайт-лист игроков", "Открыть", list::open);
        main.key("look", "Добавить/убрать игрока под прицелом", KeyBind.keyboard(GLFW.GLFW_KEY_H))
                .onPress(list::toggleLookedAt);
        main.toggle("self", "Подсвечивать меня", true)
                .description("Стилем вайт-листа; смотрите от третьего лица (F5)")
                .bind(() -> config.highlightSelf, v -> config.highlightSelf = v);

        main.intSlider("quality", "Качество отрисовки", 4, 1, 4)
                .description("Плавность перелива и неона. Если падает FPS, уменьшите")
                .bind(() -> config.quality, v -> config.quality = v);

        main.intSlider("rounding", "Скругление углов, %", 60, 0, 100, 10)
                .bind(() -> config.rounding, v -> config.rounding = v);

        SettingCategory friends = settings.category("friends", "Вайт-лист");
        preview(friends, config.friends, false);
        style(friends, config.friends);

        SettingCategory others = settings.category("others", "Обычные игроки");
        preview(others, config.others, false);
        others.toggle("change", "Менять обычные хитбоксы", false)
                .description("Все игроки не из вайт-листа. Выключено: как в игре")
                .bind(() -> config.changeOthers, v -> config.changeOthers = v);
        style(others, config.others);

        SettingCategory hover = settings.category("hover", "Наведение");
        preview(hover, config.others, true);
        hover.toggle("enabled", "Менять цвет при наведении", true)
                .description("Когда прицел смотрит на хитбокс игрока")
                .bind(() -> config.hover, v -> config.hover = v);
        hover.color("color", "Цвет при наведении", 0xFFFF3B3B).alpha(true)
                .bind(() -> config.hoverColor, v -> config.hoverColor = v);
        hover.toggle("fill", "Заливка при наведении", true)
                .bind(() -> config.hoverFill, v -> config.hoverFill = v);
        hover.intSlider("fill-opacity", "Непрозрачность заливки, %", 30, 5, 80, 5)
                .bind(() -> config.hoverFillOpacity, v -> config.hoverFillOpacity = v);
        hover.intSlider("distance", "Дальность, блоков", 16, 3, 48)
                .bind(() -> config.hoverDistance, v -> config.hoverDistance = v);

        settings.onSave(Config::save);
    }

    private static void preview(SettingCategory category, Config.Style style, boolean hovered) {
        category.custom("preview", "Предпросмотр", ui -> ui.canvas(130, 110, new Preview(style, hovered)))
                .pinnable(true);
    }

    private static void style(SettingCategory category, Config.Style style) {
        SettingSection color = category.section("color", "Цвет");
        color.enumSelect("mode", "Режим", Config.Mode.STATIC)
                .names(mode -> switch (mode) {
                    case STATIC -> "Один цвет";
                    case GRADIENT -> "Градиент";
                    case RAINBOW -> "Радуга";
                })
                .bind(() -> style.mode, v -> style.mode = v);
        color.color("color1", "Основной цвет", style.color1).alpha(true)
                .visible(() -> style.mode != Config.Mode.RAINBOW)
                .bind(() -> style.color1, v -> style.color1 = v);
        color.color("color2", "Второй цвет", style.color2).alpha(true)
                .visible(() -> style.mode == Config.Mode.GRADIENT)
                .bind(() -> style.color2, v -> style.color2 = v);
        color.toggle("third", "Добавить третий цвет", true)
                .visible(() -> style.mode == Config.Mode.GRADIENT)
                .bind(() -> style.useThirdColor, v -> style.useThirdColor = v);
        color.color("color3", "Третий цвет", style.color3).alpha(true)
                .visible(() -> style.mode == Config.Mode.GRADIENT && style.useThirdColor)
                .bind(() -> style.color3, v -> style.color3 = v);
        color.decimalSlider("speed", "Скорость перелива", 0.35, 0, 2, 0.05, 2)
                .visible(() -> style.mode != Config.Mode.STATIC)
                .bind(() -> style.speed, v -> style.speed = v);

        SettingSection frame = category.section("frame", "Грани");
        frame.decimalSlider("width", "Толщина", style.width, 1, 12, 0.5, 1)
                .bind(() -> style.width, v -> style.width = v);
        frame.toggle("neon", "Неон", false).bind(() -> style.neon, v -> style.neon = v);
        frame.decimalSlider("glow", "Сила свечения", 1, 0.2, 2, 0.1, 1)
                .visible(() -> style.neon)
                .bind(() -> style.glow, v -> style.glow = v);

        SettingSection fill = category.section("fill", "Заливка");
        fill.toggle("enabled", "Полупрозрачная заливка", false).bind(() -> style.fill, v -> style.fill = v);
        fill.intSlider("opacity", "Непрозрачность, %", 25, 5, 80, 5)
                .bind(() -> style.fillOpacity, v -> style.fillOpacity = v);
    }
}
