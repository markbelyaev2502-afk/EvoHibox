package dev.evohitbox;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.evohitbox.render.Highlight;
import net.minecraft.client.Minecraft;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EvoHitbox implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("EvoHitbox");

    /** Ставится аддоном EvoPlus. Здесь нет классов его API. */
    public static Runnable openMenu;
    private static boolean menuRequested;

    @Override
    public void onInitializeClient() {
        Config.get();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            for (String root : new String[]{"evohitbox", "ehb"}) {
                dispatcher.register(ClientCommands.literal(root)
                        .executes(context -> {
                            menuRequested = true;
                            return 1;
                        })
                        .then(ClientCommands.literal("check").executes(context -> {
                            var level = Minecraft.getInstance().level;
                            if (level == null) return 0;
                            for (var player : level.players()) {
                                reply(context.getSource(), player.getScoreboardName()
                                        + " / " + player.getName().getString()
                                        + (Highlight.lookFor(player) != null ? " : подсвечен" : " : нет"));
                            }
                            return 1;
                        }))
                        .then(ClientCommands.literal("add")
                                .then(ClientCommands.argument("nick", StringArgumentType.word()).executes(context -> {
                                    String nick = StringArgumentType.getString(context, "nick");
                                    return reply(context.getSource(), Config.get().add(nick)
                                            ? "Добавлен: " + nick : "Уже в списке или неверный ник: " + nick);
                                })))
                        .then(ClientCommands.literal("remove")
                                .then(ClientCommands.argument("nick", StringArgumentType.word()).executes(context -> {
                                    String nick = StringArgumentType.getString(context, "nick");
                                    return reply(context.getSource(), Config.get().remove(nick)
                                            ? "Удалён: " + nick : "Нет в списке: " + nick);
                                })))
                        .then(ClientCommands.literal("list").executes(context -> reply(context.getSource(),
                                "Вайт-лист: " + String.join(", ",
                                        Config.get().players.values().stream().map(e -> e.name).toList())))));
            }
        });
        // Окно открываем на следующем тике, когда чат уже закрылся.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Highlight.tick();
            if (menuRequested) {
                menuRequested = false;
                if (openMenu != null) openMenu.run();
            }
        });
    }

    private static int reply(FabricClientCommandSource source, String text) {
        source.sendFeedback(Component.literal("§b[EvoHitbox]§r " + text));
        return 1;
    }
}
