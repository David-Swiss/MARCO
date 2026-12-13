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
    private static final int LINE = 0xFF39434D;

    public MarcoScreen() { super(Component.literal("MARCO")); }

    @Override
    protected void init() {
        int left = this.width / 2 - 180;
        int top = this.height / 2 - 160;
        int right = left + 186;
        int r1 = top + 65, r2 = top + 94, r3 = top + 123;

        this.addRenderableWidget(Button.builder(coordinatesLabel(), b -> {
            MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled; MarcoConfig.save(); b.setMessage(coordinatesLabel());
        }).bounds(left + 12, r1, 168, 22).build());
        this.addRenderableWidget(Button.builder(toolManagerLabel(), b -> {
            SmartToolManager.enabled = !SmartToolManager.enabled; MarcoConfig.save(); b.setMessage(toolManagerLabel());
        }).bounds(right, r1, 168, 22).build());
        this.addRenderableWidget(Button.builder(pathfindingLabel(), b -> {
            PathfindingAssist.enabled = !PathfindingAssist.enabled;
            if (!PathfindingAssist.enabled) PathfindingAssist.clearAutomationTarget();
            MarcoConfig.save(); b.setMessage(pathfindingLabel());
        }).bounds(left + 12, r2, 168, 22).build());
        this.addRenderableWidget(Button.builder(autoWalkLabel(), b -> {
            PathfindingAssist.autoWalk = !PathfindingAssist.autoWalk;
            if (!PathfindingAssist.autoWalk) PathfindingAssist.clearAutomationTarget();
            MarcoConfig.save(); b.setMessage(autoWalkLabel());
        }).bounds(right, r2, 168, 22).build());
        this.addRenderableWidget(Button.builder(playerEspLabel(), b -> {
            EntityEsp.playersEnabled = !EntityEsp.playersEnabled; MarcoConfig.save(); b.setMessage(playerEspLabel());
        }).bounds(left + 12, r3, 168, 22).build());
        this.addRenderableWidget(Button.builder(mobEspLabel(), b -> {
            EntityEsp.mobsEnabled = !EntityEsp.mobsEnabled; MarcoConfig.save(); b.setMessage(mobEspLabel());
        }).bounds(right, r3, 168, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("Set waypoint"), b -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) { MarcoState.waypoint = client.player.blockPosition(); MarcoConfig.save(); }
        }).bounds(left + 12, top + 174, 168, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Clear waypoint"), b -> {
            MarcoState.waypoint = null; MarcoConfig.save();
        }).bounds(right, top + 174, 168, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Load schematic"), b -> MarcoState.loadFirstSchematic())
                .bounds(left + 12, top + 203, 168, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Start building"), b -> SchematicBuilder.start(Minecraft.getInstance()))
                .bounds(right, top + 203, 168, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Pause building"), b -> SchematicBuilder.stop())
                .bounds(left + 12, top + 232, 168, 22).build());
        this.addRenderableWidget(Button.builder(salePreviewLabel(), b -> {
            SellPlanner.previewEnabled = !SellPlanner.previewEnabled;
            SellPlanner.refresh(Minecraft.getInstance()); b.setMessage(salePreviewLabel());
        }).bounds(right, top + 232, 168, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                .bounds(left + 12, top + 267, 342, 22).build());
    }

    private static Component toggle(String name, boolean enabled) {
        return Component.literal(name + "  " + (enabled ? "ON" : "OFF"));
    }
    private static Component coordinatesLabel() { return toggle("Coordinates HUD", MarcoState.coordinatesHudEnabled); }
    private static Component toolManagerLabel() { return toggle("Smart tools", SmartToolManager.enabled); }
    private static Component pathfindingLabel() { return toggle("Pathfinding", PathfindingAssist.enabled); }
    private static Component autoWalkLabel() { return toggle("Auto-walk", PathfindingAssist.autoWalk); }
    private static Component playerEspLabel() { return toggle("Player ESP", EntityEsp.playersEnabled); }
    private static Component mobEspLabel() { return toggle("Mob ESP", EntityEsp.mobsEnabled); }
    private static Component salePreviewLabel() { return toggle("Sale preview", SellPlanner.previewEnabled); }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 180, top = this.height / 2 - 160;
        graphics.fill(left, top, left + 360, top + 310, PANEL);
        graphics.fill(left, top, left + 360, top + 3, GREEN);
        graphics.fill(left + 12, top + 53, left + 348, top + 54, LINE);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 168, top = this.height / 2 - 160;
        graphics.text(this.font, "MARCO", left, top + 12, GREEN, true);
        graphics.text(this.font, "CLIENT CONTROL PANEL", left + 70, top + 13, MUTED, false);
        graphics.text(this.font, "FEATURES", left, top + 43, MUTED, false);
        graphics.text(this.font, "WAYPOINT", left, top + 158, MUTED, false);
        graphics.text(this.font, "SCHEMATIC BUILDER", left, top + 187, MUTED, false);
        graphics.text(this.font, SchematicBuilder.status(), left, top + 295, MUTED, false);
        if (SellPlanner.previewEnabled) graphics.text(this.font, SellPlanner.status(), left + 180, top + 295, 0xFFFFFFFF, false);
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
}