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
    private static final int COLUMN_GAP = 4;

    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        if (!cfg.enabled || cfg.entries == null || cfg.entries.isEmpty()) return;

        Font font = client.font;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        float scale = Math.max(6, Math.min(36, cfg.textSize)) / 9.0f;

        // Measure each corner first. Every counter in that corner then shares
        // the same label column, number column, and panel width.
        Map<String, ColumnWidths> columnsByCorner = new HashMap<>();
        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            String anchor = normalizeAnchor(entry.anchor);
            String label = getLabel(entry);
            String count = String.valueOf(entry.count);
            ColumnWidths columns = columnsByCorner.computeIfAbsent(anchor, ignored -> new ColumnWidths());

            columns.labelWidth = Math.max(columns.labelWidth, font.width(Component.literal(label)));
            columns.countWidth = Math.max(columns.countWidth, font.width(Component.literal(count)));
        }

        // Keep separate stack offsets for each corner so counters never overlap.
        Map<String, Integer> usedSpaceByCorner = new HashMap<>();

        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            String anchor = normalizeAnchor(entry.anchor);
            String label = getLabel(entry);
            String count = String.valueOf(entry.count);
            Component labelText = Component.literal(label);
            Component colonText = Component.literal(":");
            Component countText = Component.literal(count);
            ColumnWidths columns = columnsByCorner.get(anchor);

            int colonWidth = font.width(colonText);
            int countTextWidth = font.width(countText);
            int countColumnStart = PANEL_PADDING + columns.labelWidth + COLUMN_GAP
                    + colonWidth + COLUMN_GAP;
            int panelWidth = countColumnStart + columns.countWidth + PANEL_PADDING;
            int panelHeight = LINE_HEIGHT + PANEL_PADDING * 2;
            int scaledWidth = (int) Math.ceil(panelWidth * scale);
            int scaledHeight = (int) Math.ceil(panelHeight * scale);

            boolean right = anchor.endsWith("RIGHT");
            boolean bottom = anchor.startsWith("BOTTOM");
            int margin = Math.max(0, Math.min(64, entry.margin));
            int stackOffset = usedSpaceByCorner.getOrDefault(anchor, 0);

            int x = right ? screenWidth - margin - scaledWidth : margin;
            int y = bottom
                    ? screenHeight - margin - scaledHeight - stackOffset
                    : margin + stackOffset;

            // Clamp the panel to the logical GUI viewport.
            x = Math.max(0, Math.min(x, Math.max(0, screenWidth - scaledWidth)));
            y = Math.max(0, Math.min(y, Math.max(0, screenHeight - scaledHeight)));

            graphics.pose().pushMatrix();
            graphics.pose().translate((float) x, (float) y);
            graphics.pose().scale(scale, scale);

            if (cfg.solidBackground) {
                graphics.fill(0, 0, panelWidth, panelHeight, cfg.backgroundColor | 0xFF000000);
            }

            graphics.text(font, labelText, PANEL_PADDING, PANEL_PADDING,
                    cfg.textColor | 0xFF000000, true);
            graphics.text(font, colonText, PANEL_PADDING + columns.labelWidth + COLUMN_GAP,
                    PANEL_PADDING, cfg.textColor | 0xFF000000, true);

            // Right-align the count inside its shared column, so digit lengths
            // do not make neighboring counters look uneven.
            int countX = countColumnStart + columns.countWidth - countTextWidth;
            graphics.text(font, countText, countX, PANEL_PADDING,
                    cfg.textColor | 0xFF000000, true);

            graphics.pose().popMatrix();

            usedSpaceByCorner.put(anchor, stackOffset + scaledHeight + SAME_CORNER_GAP);
        }
    }

    private static String getLabel(StreamStatConfig.Entry entry) {
        return entry.label == null || entry.label.isBlank() ? "Stat" : entry.label;
    }

    private static String normalizeAnchor(String anchor) {
        if (anchor == null) return "TOP_LEFT";
        return switch (anchor.toUpperCase()) {
            case "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT" -> anchor.toUpperCase();
            default -> "TOP_LEFT";
        };
    }

    private static final class ColumnWidths {
        private int labelWidth;
        private int countWidth;
    }
}
