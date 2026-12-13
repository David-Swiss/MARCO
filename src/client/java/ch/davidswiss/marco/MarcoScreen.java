package ch.davidswiss.marco;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MarcoScreen extends Screen {
    private static final int GREEN = 0xFF62FF75;
    private static final int PANEL = 0xF0141A20;
    private static final int ROW = 0xFF202830;
    private static final Map<String, Boolean> MODULES = new LinkedHashMap<>();

    static {
        MODULES.put("Schematic helper", false);
        MODULES.put("Farm tracker", false);
        MODULES.put("Economy tracker", false);
        MODULES.put("Inventory helper", false);
        MODULES.put("Waypoints", false);
        MODULES.put("Resource overlay", false);
    }

    public MarcoScreen() {
        super(Component.literal("MARCO Client"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics, mouseX, mouseY, delta);

        int left = this.width / 2 - 150;
        int top = this.height / 2 - 112;
        int right = left + 300;
        int bottom = top + 224;

        graphics.fill(left, top, right, bottom, PANEL);
        graphics.fill(left, top, right, top + 3, GREEN);
        graphics.drawString(this.font, "MARCO CLIENT", left + 14, top + 13, GREEN);
        graphics.drawString(this.font, "0.1.0  |  FABRIC 26.3", left + 14, top + 29, 0xFF9AA7B3);
        graphics.fill(left + 12, top + 47, right - 12, top + 48, 0xFF39434D);

        int y = top + 59;
        for (Map.Entry<String, Boolean> entry : MODULES.entrySet()) {
            graphics.fill(left + 12, y - 4, right - 12, y + 17, ROW);
            graphics.drawString(this.font, entry.getKey(), left + 20, y + 2, 0xFFE8EDF2);
            String state = entry.getValue() ? "ON" : "OFF";
            int color = entry.getValue() ? GREEN : 0xFF89939D;
            graphics.drawString(this.font, "[" + state + "]", right - 48, y + 2, color);
            y += 25;
        }

        graphics.drawString(this.font, "Click a module to toggle it", left + 14, bottom - 20, 0xFF9AA7B3);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = this.width / 2 - 150;
            int top = this.height / 2 - 112;
            int y = top + 55;
            for (String name : MODULES.keySet()) {
                if (mouseX >= left + 12 && mouseX <= left + 288
                        && mouseY >= y && mouseY <= y + 21) {
                    MODULES.put(name, !MODULES.get(name));
                    return true;
                }
                y += 25;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
