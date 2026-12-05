package com.siczenext.streamstat;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class StatHudRenderer {
    private static final int PANEL_PADDING = 4;
    private static final int LINE_HEIGHT = 12;
    private static final int SAME_CORNER_GAP = 3;

    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        if (!cfg.enabled) return;

        Font font = client.font;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        float scale = Math.max(6, Math.min(36, cfg.textSize)) / 9.0f;

        // Keep separate stack offsets for each corner so counters never overlap
        // when multiple entries use the same corner.
        Map<String, Integer> usedSpaceByCorner = new HashMap<>();

        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            String label = (entry.label == null || entry.label.isBlank()) ? "Stat" : entry.label;
            Component text = Component.literal(label + " : " + entry.count);

            int panelWidth = font.width(text) + PANEL_PADDING * 2;
            int panelHeight = LINE_HEIGHT + PANEL_PADDING * 2;
            int scaledWidth = (int) Math.ceil(panelWidth * scale);
            int scaledHeight = (int) Math.ceil(panelHeight * scale);

            String anchor = normalizeAnchor(entry.anchor);
            boolean right = anchor.endsWith("RIGHT");
            boolean bottom = anchor.startsWith("BOTTOM");
            int margin = Math.max(0, Math.min(64, entry.margin));
            int stackOffset = usedSpaceByCorner.getOrDefault(anchor, 0);

            int x = right ? screenWidth - margin - scaledWidth : margin;
            int y = bottom
                    ? screenHeight - margin - scaledHeight - stackOffset
                    : margin + stackOffset;

            // Clamp to the actual logical GUI viewport even if the window is small.
            x = Math.max(0, Math.min(x, Math.max(0, screenWidth - scaledWidth)));
            y = Math.max(0, Math.min(y, Math.max(0, screenHeight - scaledHeight)));

            graphics.pose().pushMatrix();
            graphics.pose().translate((float) x, (float) y);
            graphics.pose().scale(scale, scale);

            if (cfg.solidBackground) {
                graphics.fill(0, 0, panelWidth, panelHeight, cfg.backgroundColor | 0xFF000000);
            }

            graphics.text(font, text, PANEL_PADDING, PANEL_PADDING,
                    cfg.textColor | 0xFF000000, true);

            graphics.pose().popMatrix();

            usedSpaceByCorner.put(anchor, stackOffset + scaledHeight + SAME_CORNER_GAP);
        }
    }

    private static String normalizeAnchor(String anchor) {
        if (anchor == null) return "TOP_LEFT";
        return switch (anchor.toUpperCase()) {
            case "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT" -> anchor.toUpperCase();
            default -> "TOP_LEFT";
        };
    }
}
