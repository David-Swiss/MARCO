package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Client-only outlines for entities already tracked by the local world.
 * This does not query the server or reveal entities outside client tracking.
 */
public final class EntityEsp {
    private EntityEsp() {}

    public static boolean playersEnabled = false;
    public static boolean mobsEnabled = false;

    private static final Set<Entity> highlighted =
            Collections.newSetFromMap(new IdentityHashMap<>());

    public static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            clearHighlights();
            return;
        }

        Set<Entity> current = Collections.newSetFromMap(new IdentityHashMap<>());
        if (playersEnabled || mobsEnabled) {
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity == client.player || !entity.isAlive()) continue;
                boolean wanted = (playersEnabled && entity instanceof Player)
                        || (mobsEnabled && entity instanceof Mob);
                if (wanted) {
                    entity.setGlowingTag(true);
                    current.add(entity);
                }
            }
        }

        for (Entity previous : highlighted) {
            if (!current.contains(previous)) previous.setGlowingTag(false);
        }
        highlighted.clear();
        highlighted.addAll(current);
    }

    public static void clearHighlights() {
        for (Entity entity : highlighted) entity.setGlowingTag(false);
        highlighted.clear();
    }
}
