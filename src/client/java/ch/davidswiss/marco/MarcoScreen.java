package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MarcoScreen extends Screen {
    private static final int ACCENT = 0xFFFF527F;
    private static final int ACCENT_SOFT = 0x553F1D2B;
    private static final int PANEL = 0xF0101218;
    private static final int SIDEBAR = 0xF0141720;
    private static final int CARD = 0xFF1B202A;
    private static final int CARD_ACTIVE = 0xFF2A1C27;
    private static final int MUTED = 0xFF929BA9;
    private static final int TEXT = 0xFFF0F2F6;
    private static final int LINE = 0xFF303744;

    private int left;
    private int top;
    private int contentLeft;

    public MarcoScreen() { super(Component.literal("MARCO")); }

    @Override
    protected void init() {
        left = this.width / 2 - 260;
        top = this.height / 2 - 190;
        contentLeft = left + 132;
        int col2 = contentLeft + 184;

        addToggle(contentLeft, top + 51, Component.literal("MARCO CLIENT   " + (MarcoState.clientEnabled ? "ON" : "OFF")), () -> {
            MarcoState.clientEnabled = !MarcoState.clientEnabled;
            if (!MarcoState.clientEnabled) {
                if (SchematicBuilder.isRunning()) SchematicBuilder.stop();
                PathfindingAssist.autoWalk = false;
                PathfindingAssist.clearAutomationTarget();
                EntityEsp.clearHighlights();
            }
            MarcoConfig.save();
        }, MarcoState.clientEnabled);
        addToggle(col2, top + 51, Component.literal("AUTO UPDATE   " + (MarcoState.autoUpdateEnabled ? "ON" : "OFF")), () -> {
            MarcoState.autoUpdateEnabled = !MarcoState.autoUpdateEnabled;
            if (MarcoState.autoUpdateEnabled) MarcoUpdater.checkForUpdates();
            MarcoConfig.save();
        }, MarcoState.autoUpdateEnabled);

        addToggle(contentLeft, top + 88, coordinatesLabel(), () -> {
            MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled;
            MarcoConfig.save();
        }, MarcoState.coordinatesHudEnabled);
        addToggle(col2, top + 88, toolManagerLabel(), () -> {
            SmartToolManager.enabled = !SmartToolManager.enabled;
            MarcoConfig.save();
        }, SmartToolManager.enabled);
        addToggle(contentLeft, top + 145, pathfindingLabel(), () -> {
            PathfindingAssist.enabled = !PathfindingAssist.enabled;
            if (!PathfindingAssist.enabled) PathfindingAssist.clearAutomationTarget();
            MarcoConfig.save();
        }, PathfindingAssist.enabled);
        addToggle(col2, top + 145, autoWalkLabel(), () -> {
            PathfindingAssist.autoWalk = !PathfindingAssist.autoWalk;
            if (!PathfindingAssist.autoWalk) PathfindingAssist.clearAutomationTarget();
            MarcoConfig.save();
        }, PathfindingAssist.autoWalk);
        addToggle(contentLeft, top + 202, playerEspLabel(), () -> {
            EntityEsp.playersEnabled = !EntityEsp.playersEnabled;
            MarcoConfig.save();
        }, EntityEsp.playersEnabled);
        addToggle(col2, top + 202, mobEspLabel(), () -> {
            EntityEsp.mobsEnabled = !EntityEsp.mobsEnabled;
            MarcoConfig.save();
        }, EntityEsp.mobsEnabled);

        addAction(contentLeft, top + 244, 174, "Navigate to waypoint", b -> {
            if (MarcoState.waypoint != null && MarcoState.clientEnabled) {
                PathfindingAssist.setAutomationTarget(MarcoState.waypoint);
            }
        });
        addAction(col2, top + 244, 174, "Check for updates", b -> {
            if (MarcoState.autoUpdateEnabled) MarcoUpdater.checkForUpdates();
        });
        addAction(contentLeft, top + 275, 174, "Set waypoint", b -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null) {
                MarcoState.waypoint = client.player.blockPosition();
                MarcoConfig.save();
            }
        });
        addAction(col2, top + 275, 174, "Clear waypoint", b -> {
            MarcoState.waypoint = null;
            MarcoConfig.save();
        });
        addAction(contentLeft, top + 306, 174, "Load schematic", b -> MarcoState.loadFirstSchematic());
        addAction(col2, top + 306, 174, "Start building", b -> SchematicBuilder.start(Minecraft.getInstance()));
        addAction(contentLeft, top + 337, 174, "Pause building", b -> SchematicBuilder.stop());
        addToggle(col2, top + 337, salePreviewLabel(), () -> {
            SellPlanner.previewEnabled = !SellPlanner.previewEnabled;
            SellPlanner.refresh(Minecraft.getInstance());
        }, SellPlanner.previewEnabled);
    }

    private void addToggle(int x, int y, Component label, Runnable action, boolean active) {
        this.addRenderableWidget(Button.builder(label, b -> {
            action.run();
            refreshScreen();
        }).bounds(x, y, 174, 25).build());
    }

    private void addAction(int x, int y, int width, String label, java.util.function.Consumer<Button> action) {
        this.addRenderableWidget(Button.builder(Component.literal(label), action::accept)
                .bounds(x, y, width, 25).build());
    }

    private void refreshScreen() {
        Minecraft.getInstance().gui.setScreen(new MarcoScreen());
    }

    private static Component toggle(String name, boolean enabled) {
        return Component.literal(name + "   " + (enabled ? "ON" : "OFF"));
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
        int right = left + 520, bottom = top + 374;
        graphics.fill(left + 4, top + 4, right + 4, bottom + 4, 0x88000000);
        graphics.fill(left, top, right, bottom, PANEL);
        graphics.fill(left, top, left + 116, bottom, SIDEBAR);
        graphics.fill(left, top, right, top + 3, ACCENT);
        graphics.fill(left + 116, top + 16, left + 117, bottom - 16, LINE);
        drawCard(graphics, contentLeft, top + 45, 174, 31, MarcoState.clientEnabled);
        drawCard(graphics, contentLeft + 184, top + 45, 174, 31, MarcoState.autoUpdateEnabled);

        drawCard(graphics, contentLeft, top + 80, 174, 43, MarcoState.coordinatesHudEnabled);
        drawCard(graphics, contentLeft + 184, top + 80, 174, 43, SmartToolManager.enabled);
        drawCard(graphics, contentLeft, top + 137, 174, 43, PathfindingAssist.enabled);
        drawCard(graphics, contentLeft + 184, top + 137, 174, 43, PathfindingAssist.autoWalk);
        drawCard(graphics, contentLeft, top + 194, 174, 43, EntityEsp.playersEnabled);
        drawCard(graphics, contentLeft + 184, top + 194, 174, 43, EntityEsp.mobsEnabled);
    }

    private void drawCard(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean active) {
        graphics.fill(x, y, x + w, y + h, active ? CARD_ACTIVE : CARD);
        graphics.fill(x, y, x + 2, y + h, active ? ACCENT : LINE);
        if (active) graphics.fill(x + 2, y, x + w, y + 1, ACCENT_SOFT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, "MARCO", left + 17, top + 18, ACCENT, true);
        graphics.text(this.font, "CLIENT", left + 17, top + 33, MUTED, false);
        graphics.text(this.font, "MODULES", left + 17, top + 70, TEXT, true);
        graphics.text(this.font, "Navigation", left + 17, top + 91, MUTED, false);
        graphics.text(this.font, "Visuals", left + 17, top + 109, MUTED, false);
        graphics.text(this.font, "Utilities", left + 17, top + 127, MUTED, false);
        graphics.text(this.font, "CLIENT", left + 17, top + 286, MUTED, true);
        graphics.text(this.font, "Configs", left + 17, top + 306, TEXT, false);
        graphics.text(this.font, "v1.1  •  Fabric", left + 17, top + 343, MUTED, false);

        graphics.text(this.font, "MARCO CONTROL", contentLeft, top + 20, TEXT, true);
        graphics.text(this.font, "Master switch and update preference", contentLeft, top + 39, MUTED, false);
        graphics.text(this.font, "MODULES", contentLeft, top + 80, ACCENT, true);
        graphics.text(this.font, "Click a module to toggle it", contentLeft, top + 369, MUTED, false);
        graphics.text(this.font, SchematicBuilder.status(), contentLeft + 185, top + 369, MUTED, false);
        graphics.text(this.font, "UPDATER  " + (MarcoState.autoUpdateEnabled ? "ON" : "OFF"), contentLeft, top + 258, ACCENT, true);
        graphics.text(this.font, MarcoUpdater.status(), contentLeft, top + 271, MUTED, false);
        if (SellPlanner.previewEnabled) {
            graphics.text(this.font, SellPlanner.status(), contentLeft, top + 274, MUTED, false);
        }
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
}
