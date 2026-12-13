package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MarcoScreen extends Screen {
    private static final int GREEN = 0xFF62FF75;
    private static final int PANEL = 0xF0141A20;
    private static final int MUTED = 0xFF9AA7B3;

    public MarcoScreen() {
        super(Component.literal("MARCO Client"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        int top = this.height / 2 - 198;

        this.addRenderableWidget(Button.builder(coordinatesLabel(), button -> {
            MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled;
            MarcoConfig.save();
            button.setMessage(coordinatesLabel());
        }).bounds(left + 12, top + 48, 276, 20).build());

        this.addRenderableWidget(Button.builder(toolManagerLabel(), button -> {
            SmartToolManager.enabled = !SmartToolManager.enabled;
            MarcoConfig.save();
            button.setMessage(toolManagerLabel());
        }).bounds(left + 12, top + 72, 276, 20).build());

        this.addRenderableWidget(Button.builder(pathfindingLabel(), button -> {
            PathfindingAssist.enabled = !PathfindingAssist.enabled;
            MarcoConfig.save();
            button.setMessage(pathfindingLabel());
        }).bounds(left + 12, top + 96, 276, 20).build());

        this.addRenderableWidget(Button.builder(autoWalkLabel(), button -> {
            PathfindingAssist.autoWalk = !PathfindingAssist.autoWalk;
            if (!PathfindingAssist.autoWalk) PathfindingAssist.clearAutomationTarget();
            MarcoConfig.save();
            button.setMessage(autoWalkLabel());
        }).bounds(left + 12, top + 120, 276, 20).build());

        this.addRenderableWidget(Button.builder(playerEspLabel(), button -> {
            EntityEsp.playersEnabled = !EntityEsp.playersEnabled;
            MarcoConfig.save();
            button.setMessage(playerEspLabel());
        }).bounds(left + 12, top + 144, 276, 20).build());

        this.addRenderableWidget(Button.builder(mobEspLabel(), button -> {
            EntityEsp.mobsEnabled = !EntityEsp.mobsEnabled;
            MarcoConfig.save();
            button.setMessage(mobEspLabel());
        }).bounds(left + 12, top + 168, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Set waypoint at my position"), button -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                MarcoState.waypoint = client.player.blockPosition();
                MarcoConfig.save();
            }
        }).bounds(left + 12, top + 192, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Clear waypoint"), button -> {
            MarcoState.waypoint = null;
            MarcoConfig.save();
        }).bounds(left + 12, top + 216, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Load first .litematic from /schematics"), button -> {
            MarcoState.loadFirstSchematic();
        }).bounds(left + 12, top + 240, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("START BUILDING HERE"), button -> {
            SchematicBuilder.start(Minecraft.getInstance());
        }).bounds(left + 12, top + 264, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("PAUSE BUILD"), button -> {
            SchematicBuilder.stop();
        }).bounds(left + 12, top + 288, 276, 20).build());

        this.addRenderableWidget(Button.builder(salePreviewLabel(), button -> {
            SellPlanner.previewEnabled = !SellPlanner.previewEnabled;
            SellPlanner.refresh(Minecraft.getInstance());
            button.setMessage(salePreviewLabel());
        }).bounds(left + 12, top + 312, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
                .bounds(left + 12, top + 336, 276, 20).build());
    }

    private static Component salePreviewLabel() {
        return Component.literal("Inventory sale preview: " + (SellPlanner.previewEnabled ? "ON" : "OFF"));
    }

    private static Component toolManagerLabel() {
        return Component.literal("Smart Tool Manager: " + (SmartToolManager.enabled ? "ON" : "OFF"));
    }

    private static Component pathfindingLabel() {
        return Component.literal("Waypoint Pathfinding: " + (PathfindingAssist.enabled ? "ON" : "OFF"));
    }

    private static Component autoWalkLabel() {
        return Component.literal("Auto-walk: " + (PathfindingAssist.autoWalk ? "ON" : "OFF"));
    }

    private static Component playerEspLabel() {
        return Component.literal("Player ESP: " + (EntityEsp.playersEnabled ? "ON" : "OFF"));
    }

    private static Component mobEspLabel() {
        return Component.literal("Mob ESP: " + (EntityEsp.mobsEnabled ? "ON" : "OFF"));
    }

    private static Component coordinatesLabel() {
        return Component.literal("Coordinates HUD: " + (MarcoState.coordinatesHudEnabled ? "ON" : "OFF"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 150;
        int top = this.height / 2 - 186;
        graphics.fill(left, top, left + 300, top + 374, PANEL);
        graphics.fill(left, top, left + 300, top + 3, GREEN);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 138;
        int top = this.height / 2 - 186;
        graphics.text(this.font, "MARCO CLIENT", left, top, GREEN, true);
        graphics.text(this.font, "Fabric 26.3  |  Right Shift", left, top + 16, MUTED, false);
        graphics.fill(left, top + 32, left + 276, top + 33, 0xFF39434D);
        graphics.text(this.font, SchematicBuilder.status(), left, top + 366, MUTED, false);
        if (SellPlanner.previewEnabled) {
            graphics.text(this.font, SellPlanner.status(), left, top + 350, 0xFFFFFFFF, false);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
