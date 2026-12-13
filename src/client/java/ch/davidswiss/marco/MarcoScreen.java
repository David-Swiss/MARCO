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
        int top = this.height / 2 - 82;

        this.addRenderableWidget(Button.builder(coordinatesLabel(), button -> {
            MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled;
            button.setMessage(coordinatesLabel());
        }).bounds(left + 12, top + 52, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Set waypoint at my position"), button -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                MarcoState.waypoint = client.player.blockPosition();
            }
        }).bounds(left + 12, top + 78, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Clear waypoint"), button -> {
            MarcoState.waypoint = null;
        }).bounds(left + 12, top + 104, 276, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
                .bounds(left + 12, top + 134, 276, 20).build());
    }

    private static Component coordinatesLabel() {
        return Component.literal("Coordinates HUD: " + (MarcoState.coordinatesHudEnabled ? "ON" : "OFF"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 150;
        int top = this.height / 2 - 82;
        graphics.fill(left, top, left + 300, top + 168, PANEL);
        graphics.fill(left, top, left + 300, top + 3, GREEN);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 138;
        int top = this.height / 2 - 68;
        graphics.text(this.font, "MARCO CLIENT", left, top, GREEN, true);
        graphics.text(this.font, "Fabric 26.3  |  Right Shift", left, top + 18, MUTED, false);
        graphics.fill(left, top + 36, left + 276, top + 37, 0xFF39434D);
        graphics.text(this.font, "WORKING: coordinates + waypoint tools", left, top + 120, MUTED, false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
