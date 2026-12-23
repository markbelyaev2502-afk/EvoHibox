package dev.evohitbox.evoplus;

import dev.evohitbox.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ru.dargen.evoplus.api.EvoPlusApi;
import ru.dargen.evoplus.api.data.Notification;
import ru.dargen.evoplus.api.ui.ButtonStyle;
import ru.dargen.evoplus.api.ui.TextStyle;
import ru.dargen.evoplus.api.ui.Ui;
import ru.dargen.evoplus.api.ui.UiContainer;
import ru.dargen.evoplus.api.ui.UiInput;
import ru.dargen.evoplus.api.ui.UiWindow;

import java.time.Duration;
import java.util.List;

/** Окно вайт-листа на элементах EvoPlus. */
final class PlayerListWindow {
    private static final String[] STYLES = {"Общий", "Свой цвет", "Градиент", "Радуга"};
    private static final int[] PALETTE = {
            0xFFFF3B3B, 0xFFFF9F1C, 0xFFFFE600, 0xFF39FF14, 0xFF00E5FF,
            0xFF2F6BFF, 0xFFB000FF, 0xFFFF2D95, 0xFFFFFFFF
    };

    private final Ui ui;
    private UiWindow window;
    private UiContainer rows;

    PlayerListWindow(Ui ui) {
        this.ui = ui;
    }

    void open() {
        window = ui.window("EvoHitbox: вайт-лист", 340, 260, true, true);
        UiInput input = ui.input("", "Ник игрока").maxLength(16).fillWidth();
        input.onSubmit(value -> {
            if (Config.get().add(value.trim())) {
                input.value("");
                refresh();
            } else {
                notify("Уже в списке или неверный ник");
            }
        });
        rows = ui.column().spacing(4).fillWidth();
        window.getContent().add(ui.text("Введите ник и нажмите Enter", TextStyle.SECONDARY), input, rows);
        window.getFooter().add(
                ui.button("Готово", ButtonStyle.PRIMARY, window::close));
        refresh();
        window.open();
    }

    private void refresh() {
        rows.clear();
        Config config = Config.get();
        for (Config.Entry entry : List.copyOf(config.players.values())) {
            int selected = entry.mode == null ? 0 : entry.mode.ordinal() + 1;
            UiContainer row = ui.row().spacing(6).add(
                    ui.head(entry.name, 14),
                    ui.text(entry.name),
                    ui.select(List.of(0, 1, 2, 3), selected, i -> STYLES[i]).onChange(i -> {
                        entry.mode = i == 0 ? null : Config.Mode.values()[i - 1];
                        Config.save();
                        refresh();
                    }),
                    ui.button("Убрать", ButtonStyle.DANGER, () -> {
                        config.remove(entry.name);
                        refresh();
                    }));
            rows.add(row);
            if (entry.mode == Config.Mode.STATIC) {
                UiContainer palette = ui.row().spacing(3);
                for (int color : PALETTE) {
                    UiContainer swatch = ui.stack(14, 14).background(color);
                    if (entry.color == color) swatch.outline(0xFFFFFFFF);
                    swatch.onClick(() -> {
                        entry.color = color;
                        Config.save();
                        refresh();
                    });
                    palette.add(swatch);
                }
                rows.add(palette);
            }
        }

        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        rows.add(ui.sectionHeader("Игроки рядом"));
        client.level.players().stream()
                .filter(p -> p != client.player)
                .map(Player::getScoreboardName)
                .filter(n -> Config.validName(n) && config.find(n) == null)
                .limit(20)
                .forEach(name -> rows.add(ui.row().spacing(6).add(
                        ui.head(name, 14),
                        ui.text(name),
                        ui.button("Добавить", ButtonStyle.SUCCESS, () -> {
                            config.add(name);
                            refresh();
                        }))));
    }

    void toggleLookedAt() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        Vec3 from = client.player.getEyePosition();
        Vec3 to = from.add(client.player.getViewVector(1f).scale(48));
        Player target = null;
        double best = Double.MAX_VALUE;
        for (Player player : client.level.players()) {
            if (player == client.player || player.isInvisible()) continue;
            Vec3 hit = player.getBoundingBox().clip(from, to).orElse(null);
            if (hit != null && from.distanceToSqr(hit) < best) {
                best = from.distanceToSqr(hit);
                target = player;
            }
        }
        if (target == null) {
            notify("Под прицелом нет игрока");
            return;
        }
        String name = target.getScoreboardName();
        if (Config.get().remove(name)) notify("Убран: " + name);
        else if (Config.get().add(name)) notify("Добавлен: " + name);
    }

    private static void notify(String message) {
        EvoPlusApi.showNotification(Notification.builder()
                .title("EvoHitbox")
                .message(message)
                .duration(Duration.ofSeconds(3))
                .build());
    }
}
