package dev.evohitbox.render;

import dev.evohitbox.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Highlight {
    /** Как рисовать конкретного игрока. */
    public record Look(Config.Style style, Config.Entry entry, boolean hovered) {}

    private static Player hovered;

    private Highlight() {}

    /** null: оставить ванильный хитбокс. */
    public static Look lookFor(Entity entity) {
        Config config = Config.get();
        if (!config.enabled || !(entity instanceof Player)) return null;
        Config.Entry entry = config.find(entity.getScoreboardName());
        if (entry == null) entry = config.find(entity.getName().getString());
        boolean self = entity == Minecraft.getInstance().player;
        boolean aimed = config.hover && entity == hovered;
        if (entry != null || self && config.highlightSelf) return new Look(config.friends, entry, aimed);
        if (!self && config.changeOthers) return new Look(config.others, null, aimed);
        return aimed ? new Look(config.others, null, true) : null;
    }

    /** Ближайший игрок на линии взгляда или null. */
    public static Player aimedPlayer(double distance) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return null;
        Vec3 from = client.player.getEyePosition();
        Vec3 to = from.add(client.player.getViewVector(1f).scale(distance));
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
        return target;
    }

    public static void tick() {
        Config config = Config.get();
        hovered = config.hover ? aimedPlayer(config.hoverDistance) : null;
    }

    public static AABB renderBox(Entity entity, float partialTick) {
        return entity.getBoundingBox().move(entity.getPosition(partialTick).subtract(entity.position()));
    }
}
