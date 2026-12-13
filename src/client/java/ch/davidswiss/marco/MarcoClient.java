package ch.davidswiss.marco;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class MarcoClient implements ClientModInitializer {
    private static KeyMapping openMenu;

    @Override
    public void onInitializeClient() {
        MarcoConfig.load();
        if (MarcoState.autoUpdateEnabled) MarcoUpdater.checkForUpdates();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("marco", "main")
        );
        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.marco.open_menu",
                InputConstants.KEY_RCONTROL,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            MarcoConfig.tickHotReload();
            while (openMenu.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new MarcoScreen());
                } else if (client.gui.screen() instanceof MarcoScreen) {
                    client.gui.setScreen(null);
                }
            }
            if (!MarcoState.clientEnabled) {
                if (SchematicBuilder.isRunning()) SchematicBuilder.stop();
                PathfindingAssist.autoWalk = false;
                PathfindingAssist.clearAutomationTarget();
                EntityEsp.clearHighlights();
                return;
            }
            SchematicBuilder.tick(client);
            SmartToolManager.tick(client);
            EntityEsp.tick(client);
            BlockEsp.tick(client);
            PathfindingAssist.tick(client);
            SellPlanner.refresh(client);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("marco", "status_hud"),
                MarcoClient::extractHud
        );
    }

    private static void extractHud(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!MarcoState.clientEnabled || client.player == null || client.gui.hud.isHidden()) {
            return;
        }

        var player = client.player;
        if (MarcoState.coordinatesHudEnabled) {
            String coordinates = String.format(java.util.Locale.ROOT, "XYZ  %.1f  %.1f  %.1f",
                    player.getX(), player.getY(), player.getZ());
            graphics.text(client.font, coordinates, 8, 8, 0xFF70F58A, true);
        }

        var waypoint = MarcoState.coordinatesHudEnabled ? MarcoState.waypoint : null;
        if (waypoint != null) {
            double dx = player.getX() - (waypoint.getX() + 0.5);
            double dy = player.getY() - (waypoint.getY() + 0.5);
            double dz = player.getZ() - (waypoint.getZ() + 0.5);
            double blocks = Math.sqrt(dx * dx + dy * dy + dz * dz);
            String marker = String.format(java.util.Locale.ROOT, "WAYPOINT  %d %d %d  |  %.1f m",
                    waypoint.getX(), waypoint.getY(), waypoint.getZ(), blocks);
            graphics.text(client.font, marker, 8, 22, 0xFFFFFFFF, true);
            graphics.text(client.font, PathfindingAssist.status(), 8, 36, 0xFF62FF75, true);
        }
        int hudY = waypoint == null ? 22 : 50;
        if (BlockEsp.enabled) {
            graphics.text(client.font, "BLOCK ESP (visible only)", 8, hudY, 0xFF70F58A, true);
            int markerY = hudY + 12;
            for (String marker : BlockEsp.visibleMarkers()) {
                graphics.text(client.font, marker, 8, markerY, 0xFFFFFFFF, true);
                markerY += 11;
            }
            hudY = markerY + 2;
        }
        if (SellPlanner.previewEnabled) {
            graphics.text(client.font, SellPlanner.status(), 8, hudY, 0xFFFFFFFF, true);
        }
    }
}
