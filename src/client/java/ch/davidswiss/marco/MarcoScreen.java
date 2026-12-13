package ch.davidswiss.marco;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MarcoScreen extends Screen {
    private static final int ACCENT = 0xFF70F58A;
    private static final int ACCENT_SOFT = 0x55305A3A;
    private static final int PANEL = 0xF0101218;
    private static final int SIDEBAR = 0xF0141720;
    private static final int CARD = 0xFF1B202A;
    private static final int CARD_ACTIVE = 0xFF1D3025;
    private static final int MUTED = 0xFF929BA9;
    private static final int TEXT = 0xFFF0F2F6;
    private static final int LINE = 0xFF303744;

    private enum Page { NAVIGATION, VISUALS, UTILITIES }

    private final Page page;
    private int scrollOffset;
    private int left;
    private int top;
    private int contentLeft;

    public MarcoScreen() { this(Page.NAVIGATION, 0); }

    private MarcoScreen(Page page, int scrollOffset) {
        super(Component.literal("BagelClient"));
        this.page = page;
        this.scrollOffset = scrollOffset;
    }

    @Override
    protected void init() {
        left = this.width / 2 - 260;
        top = this.height / 2 - 190;
        contentLeft = left + 132;
        int col2 = contentLeft + 178;

        addToggle(contentLeft, top + 51, toggle("BAGELCLIENT", MarcoState.clientEnabled), () -> {
            MarcoState.clientEnabled = !MarcoState.clientEnabled;
            if (!MarcoState.clientEnabled) {
                if (SchematicBuilder.isRunning()) SchematicBuilder.stop();
                PathfindingAssist.autoWalk = false;
                PathfindingAssist.clearAutomationTarget();
                EntityEsp.clearHighlights();
            }
            MarcoConfig.save();
        });
        addToggle(col2, top + 51, toggle("AUTO UPDATE", MarcoState.autoUpdateEnabled), () -> {
            MarcoState.autoUpdateEnabled = !MarcoState.autoUpdateEnabled;
            if (MarcoState.autoUpdateEnabled) MarcoUpdater.checkForUpdates();
            MarcoConfig.save();
        });

        addNavButton(left + 10, top + 88, "Navigation", Page.NAVIGATION);
        addNavButton(left + 10, top + 114, "Visuals", Page.VISUALS);
        addNavButton(left + 10, top + 140, "Utilities", Page.UTILITIES);

        int rowCount = pageRowCount();
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScrollOffset()));
        for (int row = 0; row < rowCount; row++) {
            int y = top + 112 + row * 34 - scrollOffset;
            if (y < top + 110 || y + 20 > top + 350) continue;
            int x = (row % 2 == 0) ? contentLeft : col2;
            addPageRow(row, x, y);
        }
    }

    private void addNavButton(int x, int y, String label, Page target) {
        boolean selected = page == target;
        this.addRenderableWidget(Button.builder(Component.literal((selected ? "› " : "") + label),
                b -> Minecraft.getInstance().gui.setScreen(new MarcoScreen(target, 0)))
                .bounds(x, y, 96, 20).build());
    }

    private void addPageRow(int row, int x, int y) {
        switch (page) {
            case NAVIGATION -> {
                switch (row) {
                    case 0 -> addToggle(x, y, toggle("Pathfinding", PathfindingAssist.enabled), () -> {
                        PathfindingAssist.enabled = !PathfindingAssist.enabled;
                        if (!PathfindingAssist.enabled) PathfindingAssist.clearAutomationTarget();
                        MarcoConfig.save();
                    });
                    case 1 -> addToggle(x, y, toggle("Auto-walk", PathfindingAssist.autoWalk), () -> {
                        PathfindingAssist.autoWalk = !PathfindingAssist.autoWalk;
                        if (!PathfindingAssist.autoWalk) PathfindingAssist.clearAutomationTarget();
                        MarcoConfig.save();
                    });
                    case 2 -> addAction(x, y, "Set waypoint", b -> {
                        Minecraft client = Minecraft.getInstance();
                        if (client.player != null) {
                            MarcoState.waypoint = client.player.blockPosition();
                            MarcoConfig.save();
                        }
                    });
                    case 3 -> addAction(x, y, "Clear waypoint", b -> {
                        MarcoState.waypoint = null;
                        MarcoConfig.save();
                    });
                    case 4 -> addAction(x, y, "Navigate to waypoint", b -> {
                        if (MarcoState.waypoint != null && MarcoState.clientEnabled)
                            PathfindingAssist.setAutomationTarget(MarcoState.waypoint);
                    });
                    case 5 -> addAction(x, y, "Load schematic", b -> MarcoState.loadFirstSchematic());
                    case 6 -> addAction(x, y, "Start building", b -> SchematicBuilder.start(Minecraft.getInstance()));
                    case 7 -> addAction(x, y, "Pause building", b -> SchematicBuilder.stop());
                }
            }
            case VISUALS -> {
                switch (row) {
                    case 0 -> addToggle(x, y, toggle("Coordinates HUD", MarcoState.coordinatesHudEnabled), () -> {
                        MarcoState.coordinatesHudEnabled = !MarcoState.coordinatesHudEnabled;
                        MarcoConfig.save();
                    });
                    case 1 -> addToggle(x, y, toggle("Player ESP", EntityEsp.playersEnabled), () -> {
                        EntityEsp.playersEnabled = !EntityEsp.playersEnabled;
                        MarcoConfig.save();
                    });
                    case 2 -> addToggle(x, y, toggle("Mob ESP", EntityEsp.mobsEnabled), () -> {
                        EntityEsp.mobsEnabled = !EntityEsp.mobsEnabled;
                        MarcoConfig.save();
                    });
                    case 3 -> addToggle(x, y, toggle("Visible block ESP", BlockEsp.enabled), () -> {
                        BlockEsp.enabled = !BlockEsp.enabled;
                        if (!BlockEsp.enabled) BlockEsp.clear();
                        MarcoConfig.save();
                    });
                }
            }
            case UTILITIES -> {
                switch (row) {
                    case 0 -> addToggle(x, y, toggle("Smart tools", SmartToolManager.enabled), () -> {
                        SmartToolManager.enabled = !SmartToolManager.enabled;
                        MarcoConfig.save();
                    });
                    case 1 -> addToggle(x, y, toggle("Sale preview", SellPlanner.previewEnabled), () -> {
                        SellPlanner.previewEnabled = !SellPlanner.previewEnabled;
                        SellPlanner.refresh(Minecraft.getInstance());
                    });
                    case 2 -> addAction(x, y, "Check for updates", b -> MarcoUpdater.checkForUpdates());
                }
            }
        }
    }

    private int pageRowCount() {
        return switch (page) {
            case NAVIGATION -> 8;
            case VISUALS -> 4;
            case UTILITIES -> 3;
        };
    }

    private void addToggle(int x, int y, Component label, Runnable action) {
        this.addRenderableWidget(Button.builder(label, b -> {
            action.run();
            refreshScreen();
        }).bounds(x, y, 170, 20).build());
    }

    private void addAction(int x, int y, String label, java.util.function.Consumer<Button> action) {
        this.addRenderableWidget(Button.builder(Component.literal(label), action::accept)
                .bounds(x, y, 170, 20).build());
    }

    private void refreshScreen() {
        Minecraft.getInstance().gui.setScreen(new MarcoScreen(page, scrollOffset));
    }

    private static Component toggle(String name, boolean enabled) {
        return Component.literal(name + "  " + (enabled ? "ON" : "OFF"));
    }

    private int maxScrollOffset() {
        // Rows start at top+112, are spaced 34px apart, and must fit above top+350.
        return Math.max(0, pageRowCount() * 34 - 252);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        // Accept the wheel anywhere over the main panel, not just directly over a button.
        if (mouseX >= left + 116 && mouseX <= left + 520
                && mouseY >= top + 80 && mouseY <= top + 360) {
            int maxScroll = maxScrollOffset();
            if (verticalAmount != 0.0 && maxScroll > 0) {
                int delta = (int) Math.round(verticalAmount * 34.0);
                if (delta == 0) delta = verticalAmount > 0 ? 1 : -1;
                int next = Math.max(0, Math.min(maxScroll, scrollOffset - delta));
                if (next != scrollOffset) {
                    scrollOffset = next;
                    Minecraft.getInstance().gui.setScreen(new MarcoScreen(page, scrollOffset));
                }
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int right = left + 520, bottom = top + 374;
        graphics.fill(left + 4, top + 4, right + 4, bottom + 4, 0x88000000);
        graphics.fill(left, top, right, bottom, PANEL);
        graphics.fill(left, top, left + 116, bottom, SIDEBAR);
        graphics.fill(left, top, right, top + 3, ACCENT);
        graphics.fill(left + 116, top + 16, left + 117, bottom - 16, LINE);
        drawCard(graphics, contentLeft, top + 47, 170, 25, MarcoState.clientEnabled);
        drawCard(graphics, contentLeft + 178, top + 47, 170, 25, MarcoState.autoUpdateEnabled);

        for (int row = 0; row < pageRowCount(); row++) {
            int y = top + 110 + row * 34 - scrollOffset;
            if (y >= top + 108 && y + 24 <= top + 352) {
                int x = (row % 2 == 0) ? contentLeft : contentLeft + 178;
                drawCard(graphics, x, y, 170, 24, isRowActive(row));
            }
        }
    }

    private boolean isRowActive(int row) {
        return switch (page) {
            case NAVIGATION -> row == 0 ? PathfindingAssist.enabled : row == 1 && PathfindingAssist.autoWalk;
            case VISUALS -> row == 0 ? MarcoState.coordinatesHudEnabled : row == 1 ? EntityEsp.playersEnabled
                    : row == 2 ? EntityEsp.mobsEnabled : BlockEsp.enabled;
            case UTILITIES -> row == 0 ? SmartToolManager.enabled : row == 1 && SellPlanner.previewEnabled;
        };
    }

    private void drawCard(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean active) {
        graphics.fill(x, y, x + w, y + h, active ? CARD_ACTIVE : CARD);
        graphics.fill(x, y, x + 2, y + h, active ? ACCENT : LINE);
        if (active) graphics.fill(x + 2, y, x + w, y + 1, ACCENT_SOFT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, "BAGELCLIENT", left + 17, top + 18, ACCENT, true);
        graphics.text(this.font, "CLIENT", left + 17, top + 33, MUTED, false);
        graphics.text(this.font, "MODULES", left + 17, top + 70, TEXT, true);
        graphics.text(this.font, "v1.4  Fabric", left + 17, top + 343, MUTED, false);

        graphics.text(this.font, "BAGELCLIENT CONTROL", contentLeft, top + 20, TEXT, true);
        graphics.text(this.font, "Master switches", contentLeft, top + 37, MUTED, false);
        graphics.text(this.font, page.name(), contentLeft, top + 87, ACCENT, true);
        graphics.text(this.font, "Clean view  /  client-side modules", contentLeft, top + 357, MUTED, false);
        if (page == Page.UTILITIES) {
            graphics.text(this.font, MarcoUpdater.status(), contentLeft, top + 334, MUTED, false);
            if (SellPlanner.previewEnabled)
                graphics.text(this.font, SellPlanner.status(), contentLeft + 178, top + 334, MUTED, false);
        }
        if (page == Page.NAVIGATION) {
            graphics.text(this.font, SchematicBuilder.status(), contentLeft + 178, top + 357, MUTED, false);
        }
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
}
