package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persists MARCO client preferences between game launches. */
public final class MarcoConfig {
    private static long lastModified = -1L;
    private static int reloadCheckTicks;

    private MarcoConfig() {}

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("marco.properties");
    }

    public static void load() {
        Path path = file();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
            MarcoState.clientEnabled = bool(p, "clientEnabled", MarcoState.clientEnabled);
            MarcoState.autoUpdateEnabled = bool(p, "autoUpdateEnabled", MarcoState.autoUpdateEnabled);
            MarcoState.coordinatesHudEnabled = bool(p, "coordinatesHud", MarcoState.coordinatesHudEnabled);
            SmartToolManager.enabled = bool(p, "smartTools", SmartToolManager.enabled);
            PathfindingAssist.enabled = bool(p, "pathfinding", PathfindingAssist.enabled);
            PathfindingAssist.autoWalk = bool(p, "autoWalk", PathfindingAssist.autoWalk);
            EntityEsp.playersEnabled = bool(p, "playerEsp", EntityEsp.playersEnabled);
            EntityEsp.mobsEnabled = bool(p, "mobEsp", EntityEsp.mobsEnabled);
            BlockEsp.enabled = bool(p, "blockEsp", BlockEsp.enabled);
            if (p.containsKey("waypoint.x") && p.containsKey("waypoint.y") && p.containsKey("waypoint.z")) {
                MarcoState.waypoint = new BlockPos(
                        Integer.parseInt(p.getProperty("waypoint.x")),
                        Integer.parseInt(p.getProperty("waypoint.y")),
                        Integer.parseInt(p.getProperty("waypoint.z")));
            }
            lastModified = Files.getLastModifiedTime(path).toMillis();
        } catch (Exception exception) {
            System.err.println("[MARCO] Could not load config: " + exception.getMessage());
        }
    }

    /** Reloads external settings edits while Minecraft is running. */
    public static void tickHotReload() {
        if (++reloadCheckTicks < 20) return;
        reloadCheckTicks = 0;
        Path path = file();
        try {
            if (!Files.isRegularFile(path)) return;
            long modified = Files.getLastModifiedTime(path).toMillis();
            if (lastModified >= 0L && modified != lastModified) {
                load();
                System.out.println("[MARCO] Settings hot-reloaded.");
            }
        } catch (Exception exception) {
            System.err.println("[MARCO] Could not check config: " + exception.getMessage());
        }
    }

    public static void save() {
        Path path = file();
        Properties p = new Properties();
        p.setProperty("clientEnabled", Boolean.toString(MarcoState.clientEnabled));
        p.setProperty("autoUpdateEnabled", Boolean.toString(MarcoState.autoUpdateEnabled));
        p.setProperty("coordinatesHud", Boolean.toString(MarcoState.coordinatesHudEnabled));
        p.setProperty("smartTools", Boolean.toString(SmartToolManager.enabled));
        p.setProperty("pathfinding", Boolean.toString(PathfindingAssist.enabled));
        p.setProperty("autoWalk", Boolean.toString(PathfindingAssist.autoWalk));
        p.setProperty("playerEsp", Boolean.toString(EntityEsp.playersEnabled));
        p.setProperty("mobEsp", Boolean.toString(EntityEsp.mobsEnabled));
        p.setProperty("blockEsp", Boolean.toString(BlockEsp.enabled));
        BlockPos waypoint = MarcoState.waypoint;
        if (waypoint != null) {
            p.setProperty("waypoint.x", Integer.toString(waypoint.getX()));
            p.setProperty("waypoint.y", Integer.toString(waypoint.getY()));
            p.setProperty("waypoint.z", Integer.toString(waypoint.getZ()));
        } else {
            p.remove("waypoint.x");
            p.remove("waypoint.y");
            p.remove("waypoint.z");
        }
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                p.store(out, "MARCO client settings");
            }
            lastModified = Files.getLastModifiedTime(path).toMillis();
        } catch (Exception exception) {
            System.err.println("[MARCO] Could not save config: " + exception.getMessage());
        }
    }

    private static boolean bool(Properties p, String key, boolean fallback) {
        String value = p.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
