package com.siczenext.streamstat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class StatHudRenderer {
    private static final int PANEL_PADDING = 1;
    private static final int LINE_HEIGHT = 9;
    private static final int COLUMN_GAP = 2;

    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        if (!cfg.enabled || cfg.entries == null || cfg.entries.isEmpty()) return;

        Font font = client.font;
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        ensurePositions(cfg, font);
        int scaledWidth = getScaledPanelWidth(font, cfg);
        int scaledHeight = getScaledPanelHeight(cfg);
        float scale = getTextScale(cfg);

        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            int x = clamp(entry.x, 0, Math.max(0, screenWidth - scaledWidth));
            int y = clamp(entry.y, 0, Math.max(0, screenHeight - scaledHeight));
            renderCounter(graphics, font, cfg, entry, x, y, scale);
        }
    }

    public static void ensurePositions(StreamStatConfig.Data cfg, Font font) {
        if (cfg.entries == null) return;

        int nextDefaultY = 0;
        boolean changed = false;
        int rowHeight = getScaledPanelHeight(cfg) + 2;

        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            if (!entry.positionSet) {
                entry.x = 0;
                entry.y = nextDefaultY;
                entry.positionSet = true;
                changed = true;
            }

            nextDefaultY = Math.max(nextDefaultY, entry.y + rowHeight);
        }

        if (changed) StreamStatConfig.save();
    }

    public static float getTextScale(StreamStatConfig.Data cfg) {
        return Math.max(6, Math.min(36, cfg.textSize)) / 9.0f;
    }

    public static int getPanelWidth(Font font, StreamStatConfig.Data cfg) {
        int labelWidth = 0;
        int countWidth = 0;

        if (cfg.entries != null) {
            for (StreamStatConfig.Entry entry : cfg.entries) {
                if (entry == null) continue;
                labelWidth = Math.max(labelWidth, font.width(Component.literal(getLabel(entry))));
                countWidth = Math.max(countWidth, font.width(Component.literal(String.valueOf(entry.count))));
            }
        }

        int colonWidth = font.width(Component.literal(":"));
        return PANEL_PADDING * 2 + labelWidth + COLUMN_GAP + colonWidth + COLUMN_GAP + countWidth;
    }

    public static int getPanelHeight() {
        return PANEL_PADDING * 2 + LINE_HEIGHT;
    }

    public static int getScaledPanelWidth(Font font, StreamStatConfig.Data cfg) {
        return (int) Math.ceil(getPanelWidth(font, cfg) * getTextScale(cfg));
    }

    public static int getScaledPanelHeight(StreamStatConfig.Data cfg) {
        return (int) Math.ceil(getPanelHeight() * getTextScale(cfg));
    }

    public static void renderCounter(GuiGraphicsExtractor graphics, Font font,
            StreamStatConfig.Data cfg, StreamStatConfig.Entry entry,
            float x, float y, float scale) {
        int labelWidth = 0;
        int countWidth = 0;

        if (cfg.entries != null) {
            for (StreamStatConfig.Entry other : cfg.entries) {
                if (other == null) continue;
                labelWidth = Math.max(labelWidth, font.width(Component.literal(getLabel(other))));
                countWidth = Math.max(countWidth, font.width(Component.literal(String.valueOf(other.count))));
            }
        }

        Component labelText = Component.literal(getLabel(entry));
        Component colonText = Component.literal(":");
        Component countText = Component.literal(String.valueOf(entry.count));

        int countColumnStart = PANEL_PADDING + labelWidth + COLUMN_GAP
                + font.width(colonText) + COLUMN_GAP;
        int countX = countColumnStart + countWidth - font.width(countText);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);

        if (cfg.solidBackground) {
            graphics.fill(0, 0, getPanelWidth(font, cfg), getPanelHeight(),
                    cfg.backgroundColor | 0xFF000000);
        }

        graphics.text(font, labelText, PANEL_PADDING, PANEL_PADDING, cfg.textColor | 0xFF000000, true);
        graphics.text(font, colonText, PANEL_PADDING + labelWidth + COLUMN_GAP,
                PANEL_PADDING, cfg.textColor | 0xFF000000, true);
        graphics.text(font, countText, countX, PANEL_PADDING, cfg.textColor | 0xFF000000, true);

        graphics.pose().popMatrix();
    }

    private static String getLabel(StreamStatConfig.Entry entry) {
        return entry.label == null || entry.label.isBlank() ? "Stat" : entry.label;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
