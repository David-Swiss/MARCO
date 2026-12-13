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
        int top = this.height / 2 - 169;

        this.addRenderableWidget(Button.builder(coordinatesLabel(), button -> {
            MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled;
            button.setMessage(coordinatesLabel());
        }).bounds(left + 12, top + 58, 276, 20).build());

        this.addRenderableWidget(Button.builder(toolManagerLabel(), button -> {
            SmartToolManager.enabled = !SmartToolManager.enabled;
            button.setMessage(toolManagerLabel());
        }).bounds(left + 12, top + 84, 276, 20).build());

        this.addRenderableWidget(Button.builder(playerEspLabel(), button -> {
            EntityEsp.playersEnabled = !EntityEsp.playersEnabled;
            button.setMessage(playerEspLabel());
        }).bounds(left + 12, top + 110, 276, 20).build());

        this.addRenderableWidget(Button.builder(mobEspLabel(), button -> {
            EntityEsp.mobsEnabled = !EntityEsp.mobsEnabled;
            button.setMessage(mobEspLabel());
        }).bounds(left + 12, top + 136, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Set waypoint at my position"), button -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) MarcoState.waypoint = client.player.blockPosition();
        }).bounds(left + 12, top + 110, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Clear waypoint"), button -> {
            MarcoState.waypoint = null;
        }).bounds(left + 12, top + 188, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Load first .litematic from /schematics"), button -> {
            MarcoState.loadFirstSchematic();
        }).bounds(left + 12, top + 214, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("START BUILDING HERE"), button -> {
            SchematicBuilder.start(Minecraft.getInstance());
        }).bounds(left + 12, top + 292, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("PAUSE BUILD"), button -> {
            SchematicBuilder.stop();
        }).bounds(left + 12, top + 266, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
                .bounds(left + 12, top + 292, 276, 20).build());
    }

    private static Component toolManagerLabel() {
        return Component.literal("Smart Tool Manager: " + (SmartToolManager.enabled ? "ON" : "OFF"));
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
        int top = this.height / 2 - 143;
        graphics.fill(left, top, left + 300, top + 322, PANEL);
        graphics.fill(left, top, left + 300, top + 3, GREEN);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 138;
        int top = this.height / 2 - 155;
        graphics.text(this.font, "MARCO CLIENT", left, top, GREEN, true);
        graphics.text(this.font, "Fabric 26.3  |  Right Shift", left, top + 18, MUTED, false);
        graphics.fill(left, top + 36, left + 276, top + 37, 0xFF39434D);

        if (MarcoState.schematicSummary != null) {
            var summary = MarcoState.schematicSummary;
            graphics.text(this.font, summary.name() + " | " + summary.blocks() + " blocks", left, top + 202, GREEN, false);
        }
        graphics.text(this.font, SchematicBuilder.status(), left, top + 218, MUTED, false);
        graphics.text(this.font, "Placed: " + SchematicBuilder.placed() + " / " + SchematicBuilder.total(),
                left, top + 230, MUTED, false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
