package dev.evohitbox.render;

import dev.evohitbox.Config;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class Highlight {
    private Highlight() {}

    /** Запись вайт-листа для сущности или null, если её не подсвечиваем. */
    public static Config.Entry entryFor(Entity entity) {
        Config config = Config.get();
        if (!config.enabled || !(entity instanceof Player)) return null;
        return config.find(entity.getScoreboardName());
    }

    public static AABB renderBox(Entity entity, float partialTick) {
        return entity.getBoundingBox().move(entity.getPosition(partialTick).subtract(entity.position()));
    }
}
