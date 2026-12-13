package ch.davidswiss.marco;

import net.minecraft.core.BlockPos;

public final class MarcoState {
    private MarcoState() {}

    public static boolean clientEnabled = true;
    public static boolean autoUpdateEnabled = false;
    public static boolean coordinatesHudEnabled = true;
    public static BlockPos waypoint = null;
    public static SchematicFile.Summary schematicSummary = null;
    public static String schematicStatus = "No schematic loaded";

    public static void loadFirstSchematic() {
        var folder = net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
        try {
            java.nio.file.Files.createDirectories(folder);
            try (var files = java.nio.file.Files.list(folder)) {
                var file = files.filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".litematic"))
                        .sorted().findFirst();
                if (file.isEmpty()) {
                    schematicStatus = "Put a .litematic file in " + folder;
                    schematicSummary = null;
                    SchematicBuilder.setBlueprint(null);
                    return;
                }
                var blueprint = SchematicFile.readBlueprint(file.get());
                schematicSummary = blueprint.summary();
                SchematicBuilder.setBlueprint(blueprint);
                schematicStatus = "Loaded: " + file.get().getFileName();
            }
        } catch (Exception exception) {
            schematicSummary = null;
            schematicStatus = "Load error: " + exception.getMessage();
            SchematicBuilder.setBlueprint(null);
        }
    }
}
