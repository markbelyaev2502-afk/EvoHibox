package dev.evohitbox.render;

import dev.evohitbox.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class Highlight {
    /** Общий стиль для тех, кого нет в вайт-листе. */
    private static final Config.Entry COMMON = new Config.Entry();

    private Highlight() {}

    /** Запись вайт-листа для сущности или null, если её не подсвечиваем. */
    public static Config.Entry entryFor(Entity entity) {
        Config config = Config.get();
        if (!config.enabled || !(entity instanceof Player)) return null;
        Config.Entry entry = config.find(entity.getScoreboardName());
        if (entry == null) entry = config.find(entity.getName().getString());
        if (entry != null) return entry;
        boolean self = entity == Minecraft.getInstance().player;
        return config.highlightAll || self && config.highlightSelf ? COMMON : null;
    }

    public static AABB renderBox(Entity entity, float partialTick) {
        return entity.getBoundingBox().move(entity.getPosition(partialTick).subtract(entity.position()));
    }
}
